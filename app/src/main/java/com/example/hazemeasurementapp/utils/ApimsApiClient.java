package com.example.hazemeasurementapp.utils;

import com.example.hazemeasurementapp.models.LocationOption;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Reads the public station JSON used by the DOE MyEQMS/APIMS portal.
 * This endpoint is public but is not a formally published developer API.
 */
public final class ApimsApiClient {

    public static final String SOURCE_NAME = "DOE APIMS";
    public static final String STATIONS_URL =
            "https://eqms.doe.gov.my/api3/publicportalapims/mapcaqm";

    private ApimsApiClient() {
    }

    public static List<LocationOption> fetchActiveStations() throws Exception {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(STATIONS_URL);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(20000);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty(
                    "User-Agent", "HazeMeasurementApp/1.0 (educational project)");
            connection.setUseCaches(false);

            int responseCode = connection.getResponseCode();
            if (responseCode < 200 || responseCode >= 300) {
                throw new IOException("DOE APIMS returned HTTP " + responseCode);
            }

            String response = readFully(connection.getInputStream());
            JSONObject root = new JSONObject(response);
            JSONArray data = root.optJSONArray("data");
            if (data == null) {
                throw new IOException("DOE APIMS response did not contain station data.");
            }

            List<LocationOption> stations = new ArrayList<>();
            for (int i = 0; i < data.length(); i++) {
                JSONObject item = data.optJSONObject(i);
                if (item == null) {
                    continue;
                }

                // The portal marks active stations with STATION_STATUS = 1.
                if (item.optInt("STATION_STATUS", 1) != 1) {
                    continue;
                }

                String stationId = clean(item.optString("STATION_ID", ""));
                String rawStationName = clean(item.optString("STATION_LOCATION", ""));
                String rawState = clean(item.optString("STATE_NAME", ""));
                String recordTime = clean(item.optString("RECORD_DT", ""));
                Integer api = parseInteger(item.opt("API"));

                // Do not offer rows without a usable API reading as live API selections.
                if (stationId.isEmpty() || rawStationName.isEmpty()
                        || rawState.isEmpty() || api == null || api < 0 || api > 500) {
                    continue;
                }

                String stationName = firstPart(rawStationName);
                String areaName = normalizeAreaName(stationName, rawState);
                String stateName = normalizeState(rawState);

                Double latitude = parseDouble(item.opt("LATITUDE"));
                Double longitude = parseDouble(item.opt("LONGITUDE"));
                String apiStatus = clean(item.optString("CLASS", ""));
                if (apiStatus.isEmpty() || "null".equalsIgnoreCase(apiStatus)) {
                    apiStatus = ApiClassifier.getHazeStatus(api);
                }

                stations.add(new LocationOption(
                        areaName,
                        stateName,
                        latitude,
                        longitude,
                        stationId,
                        stationName,
                        api,
                        apiStatus,
                        recordTime,
                        true
                ));
            }

            if (stations.isEmpty()) {
                throw new IOException("No active stations with valid API readings were returned.");
            }

            Collections.sort(stations, new Comparator<LocationOption>() {
                @Override
                public int compare(LocationOption first, LocationOption second) {
                    int stateCompare = first.getState().compareToIgnoreCase(second.getState());
                    if (stateCompare != 0) return stateCompare;
                    int areaCompare = first.getLocationName().compareToIgnoreCase(second.getLocationName());
                    if (areaCompare != 0) return areaCompare;
                    return first.getStationName().compareToIgnoreCase(second.getStationName());
                }
            });

            return stations;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String readFully(InputStream inputStream) throws IOException {
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                result.append(line);
            }
        }
        return result.toString();
    }

    private static String clean(String value) {
        if (value == null || "null".equalsIgnoreCase(value.trim())) return "";
        return value.trim();
    }

    private static String firstPart(String stationLocation) {
        int comma = stationLocation.indexOf(',');
        return comma >= 0 ? stationLocation.substring(0, comma).trim() : stationLocation.trim();
    }

    private static Integer parseInteger(Object value) {
        if (value == null || value == JSONObject.NULL) return null;
        try {
            String text = String.valueOf(value).trim();
            if (text.isEmpty() || "-".equals(text) || "N/A".equalsIgnoreCase(text)) return null;
            return (int) Math.round(Double.parseDouble(text));
        } catch (Exception ignored) {
            return null;
        }
    }

    private static Double parseDouble(Object value) {
        if (value == null || value == JSONObject.NULL) return null;
        try {
            String text = String.valueOf(value).trim();
            if (text.isEmpty()) return null;
            return Double.parseDouble(text);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String normalizeState(String state) {
        String value = state.trim();
        String lower = value.toLowerCase(Locale.ROOT);
        if (lower.equals("pulau pinang")) return "Penang";
        if (lower.equals("wp kuala lumpur") || lower.equals("w.p. kuala lumpur")) {
            return "W.P. Kuala Lumpur";
        }
        if (lower.equals("wp putrajaya") || lower.equals("w.p. putrajaya")) {
            return "W.P. Putrajaya";
        }
        if (lower.equals("wp labuan") || lower.equals("w.p. labuan")) {
            return "W.P. Labuan";
        }
        return value;
    }

    /**
     * Keeps the area label compatible with the app's city/state filtering while
     * retaining the full DOE station name separately in stationName.
     */
    private static String normalizeAreaName(String stationName, String state) {
        String station = stationName.toLowerCase(Locale.ROOT);
        String stateLower = state.toLowerCase(Locale.ROOT);

        if (station.contains("kuantan")) return "Kuantan";
        if (station.contains("ipoh")) return "Ipoh";
        if (station.contains("larkin") || station.contains("johor bahru")) return "Johor Bahru";
        if (station.contains("cheras") || station.contains("batu muda")
                || stateLower.contains("kuala lumpur")) return "Kuala Lumpur";
        if (station.contains("georgetown") || station.contains("minden")) return "Georgetown";
        if (station.contains("kota kinabalu")) return "Kota Kinabalu";
        if (station.contains("kota bharu")) return "Kota Bharu";
        if (station.contains("kuala terengganu")) return "Kuala Terengganu";
        if (station.contains("shah alam")) return "Shah Alam";

        return stationName.trim();
    }
}
