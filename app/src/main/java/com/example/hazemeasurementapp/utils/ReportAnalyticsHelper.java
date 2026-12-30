package com.example.hazemeasurementapp.utils;

import com.example.hazemeasurementapp.R;
import com.example.hazemeasurementapp.models.DoeCategoryGuide;
import com.example.hazemeasurementapp.models.HazeMeasurement;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Utility class for Reports & Recommendations:
 * - Chronological & location sorting of HazeMeasurement records
 * - Summary statistics & trend calculation
 * - Malaysian DOE official recommendations & action checklists
 * - Scientifically accurate environmental sensor context labels (Light & Barometer)
 */
public final class ReportAnalyticsHelper {

    private ReportAnalyticsHelper() {
        // Utility class
    }

    /**
     * Safely returns a non-negative API reading (defaults to 0 if null or negative).
     */
    public static int safeApi(HazeMeasurement measurement) {
        if (measurement == null || measurement.getApiReading() == null) {
            return 0;
        }
        return Math.max(0, measurement.getApiReading());
    }

    /**
     * Formats "Location, State" cleanly without null values.
     */
    public static String formatFullLocation(HazeMeasurement measurement) {
        if (measurement == null) {
            return "Unknown Location";
        }
        String city = measurement.getLocationName() != null
                ? measurement.getLocationName().trim() : "";
        String state = measurement.getState() != null
                ? measurement.getState().trim() : "";

        if (city.isEmpty() && state.isEmpty()) {
            return "Unknown Location";
        } else if (state.isEmpty()) {
            return city;
        } else if (city.isEmpty()) {
            return state;
        }
        return city + ", " + state;
    }

    /**
     * Formats "Date • Time" cleanly without null values.
     */
    public static String formatDateTime(HazeMeasurement measurement) {
        if (measurement == null) {
            return "Date unavailable";
        }
        String date = measurement.getDate() != null ? measurement.getDate().trim() : "";
        String time = measurement.getTime() != null ? measurement.getTime().trim() : "";

        if (!date.isEmpty() && !time.isEmpty()) {
            return date + " • " + time;
        } else if (!date.isEmpty()) {
            return date;
        } else if (!time.isEmpty()) {
            return time;
        } else if (measurement.getCreatedAt() != null && measurement.getCreatedAt() > 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy • h:mm a", Locale.US);
            return sdf.format(new Date(measurement.getCreatedAt()));
        }
        return "Date unavailable";
    }

    /**
     * Parses a record's date and time into epoch milliseconds for chronological sorting.
     * Falls back to createdAt if date/time parsing fails.
     */
    public static long extractSortTimestamp(HazeMeasurement measurement) {
        if (measurement == null) {
            return 0L;
        }

        String date = measurement.getDate() != null ? measurement.getDate().trim() : "";
        String time = measurement.getTime() != null ? measurement.getTime().trim() : "";

        if (!date.isEmpty() && !time.isEmpty()) {
            String combined = date + " " + time.toUpperCase(Locale.US);
            String[] patterns = {
                    "dd/MM/yyyy h:mm a",
                    "dd/MM/yyyy hh:mm a",
                    "dd/MM/yyyy HH:mm",
                    "yyyy-MM-dd HH:mm"
            };
            for (String pattern : patterns) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
                    Date parsed = sdf.parse(combined);
                    if (parsed != null) {
                        return parsed.getTime();
                    }
                } catch (ParseException ignored) {
                }
            }
        }

        if (!date.isEmpty()) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
                Date parsed = sdf.parse(date);
                if (parsed != null) {
                    long createdOffset = measurement.getCreatedAt() != null
                            ? (measurement.getCreatedAt() % 86400000L) : 0L;
                    return parsed.getTime() + createdOffset;
                }
            } catch (ParseException ignored) {
            }
        }

        return measurement.getCreatedAt() != null ? measurement.getCreatedAt() : 0L;
    }

    /**
     * Returns a new list sorted chronologically from earliest (oldest) to latest (newest).
     */
    public static List<HazeMeasurement> sortChronologicallyAsc(List<HazeMeasurement> source) {
        List<HazeMeasurement> sorted = new ArrayList<>(source);
        Collections.sort(sorted, (a, b) -> {
            int cmp = Long.compare(extractSortTimestamp(a), extractSortTimestamp(b));
            if (cmp != 0) {
                return cmp;
            }
            long ca = a.getCreatedAt() != null ? a.getCreatedAt() : 0L;
            long cb = b.getCreatedAt() != null ? b.getCreatedAt() : 0L;
            if (ca != cb) {
                return Long.compare(ca, cb);
            }
            String idA = a.getRecordID() != null ? a.getRecordID() : "";
            String idB = b.getRecordID() != null ? b.getRecordID() : "";
            return idA.compareToIgnoreCase(idB);
        });
        return sorted;
    }

    /**
     * Returns a new list sorted from latest (newest) to earliest (oldest).
     */
    public static List<HazeMeasurement> sortChronologicallyDesc(List<HazeMeasurement> source) {
        List<HazeMeasurement> asc = sortChronologicallyAsc(source);
        Collections.reverse(asc);
        return asc;
    }

    /**
     * Returns a new list sorted alphabetically by Location Name, then chronologically.
     */
    public static List<HazeMeasurement> sortByLocation(List<HazeMeasurement> source) {
        List<HazeMeasurement> sorted = new ArrayList<>(source);
        Collections.sort(sorted, (a, b) -> {
            String locA = formatFullLocation(a).toLowerCase(Locale.ROOT);
            String locB = formatFullLocation(b).toLowerCase(Locale.ROOT);
            int cmp = locA.compareTo(locB);
            if (cmp != 0) {
                return cmp;
            }
            return Long.compare(extractSortTimestamp(a), extractSortTimestamp(b));
        });
        return sorted;
    }

    /**
     * Computes a human-readable trend comparing the earliest and latest chronological readings.
     */
    public static String calculateTrendLabel(List<HazeMeasurement> chronologicalAsc) {
        if (chronologicalAsc == null || chronologicalAsc.size() < 2) {
            return "Insufficient Data (Need 2+ records)";
        }
        HazeMeasurement earliest = chronologicalAsc.get(0);
        HazeMeasurement latest = chronologicalAsc.get(chronologicalAsc.size() - 1);

        int startApi = safeApi(earliest);
        int endApi = safeApi(latest);
        int diff = endApi - startApi;

        String route = (earliest.getLocationName() != null ? earliest.getLocationName() : "Start")
                + " (" + startApi + ") → "
                + (latest.getLocationName() != null ? latest.getLocationName() : "Latest")
                + " (" + endApi + ")";

        if (diff <= -5) {
            return "Improving (" + diff + " API) • " + route;
        } else if (diff >= 5) {
            return "Worsening (+" + diff + " API) • " + route;
        } else {
            String signed = (diff >= 0 ? "+" : "") + diff;
            return "Stable (" + signed + " API) • " + route;
        }
    }

    /**
     * Returns readable text color resource for an API status badge
     * (dark text on yellow Moderate badge, white text on all other badges).
     */
    public static int getBadgeTextColorRes(int apiReading) {
        if (apiReading > 50 && apiReading <= 100) {
            return R.color.dark_text;
        }
        return R.color.surface_white;
    }

    /**
     * Formats an optional Double value with unit, returning "N/A" safely when null.
     */
    public static String formatOptionalMetric(Double value, String pattern, String unit) {
        if (value == null) {
            return "N/A";
        }
        return String.format(Locale.US, pattern, value) + (unit.isEmpty() ? "" : " " + unit);
    }

    /**
     * Scientifically accurate interpretation of Ambient Light Sensor (TYPE_LIGHT, lux)
     * as supplementary daylight/visibility context only.
     */
    public static String getAmbientLightContextLabel(float lux) {
        if (lux < 50f) {
            return "Dim / Night Time";
        } else if (lux <= 500f) {
            return "Indoor / Low Daylight";
        } else if (lux <= 5000f) {
            return "Overcast / Diffused Daylight";
        } else {
            return "Bright Outdoor Daylight";
        }
    }

    /**
     * Scientifically accurate interpretation of Barometer (TYPE_PRESSURE, hPa)
     * as supplementary atmospheric weather stability context only.
     */
    public static String getPressureConditionLabel(float pressureHpa) {
        if (pressureHpa < 1005.0f) {
            return "Low Pressure (< 1005 hPa) — Unsettled / breezy air";
        } else if (pressureHpa <= 1020.0f) {
            return "Normal Pressure (1005–1020 hPa) — Typical atmosphere";
        } else {
            return "High Pressure (> 1020 hPa) — Calm / stagnant air";
        }
    }

    /**
     * Official Malaysian DOE short recommendation string matching assessment specification.
     */
    public static String getOfficialDoeGuidance(int apiReading) {
        if (apiReading < 0) {
            return "Invalid API reading";
        } else if (apiReading <= 50) {
            return "Normal outdoor activities";
        } else if (apiReading <= 100) {
            return "Reduce prolonged or strenuous outdoor activities if sensitive";
        } else if (apiReading <= 200) {
            return "Reduce outdoor activities, especially for sensitive groups";
        } else if (apiReading <= 300) {
            return "Avoid strenuous outdoor activities";
        } else {
            return "Minimise outdoor exposure and follow official health advisories";
        }
    }

    /**
     * Practical 4-point health action checklist tailored to the active DOE API category.
     */
    public static String[] getActionChecklist(int apiReading) {
        if (apiReading <= 50) {
            return new String[]{
                    "Respiratory Protection: No face mask needed for outdoor travel or exercise.",
                    "Outdoor Activities: Safe for sports, jogging, school assemblies, and recreation.",
                    "Indoor Air Care: Open windows naturally for fresh cross-ventilation.",
                    "Sensitive Groups: Children, elderly, and asthma patients may continue normal routines."
            };
        } else if (apiReading <= 100) {
            return new String[]{
                    "Respiratory Protection: Keep a well-fitted mask handy if you have sensitive airways.",
                    "Outdoor Activities: General public can continue normal activities; take breaks during long workouts.",
                    "Indoor Air Care: Stay well hydrated (at least 2 litres of water daily).",
                    "Sensitive Groups: Individuals with asthma or heart conditions should limit prolonged outdoor exertion."
            };
        } else if (apiReading <= 200) {
            return new String[]{
                    "Respiratory Protection: Wear an N95 / KN95 respirator mask if spending extended periods outdoors.",
                    "Outdoor Activities: Postpone prolonged outdoor sports and heavy physical labour.",
                    "Indoor Air Care: Keep windows closed during peak haze hours and run an indoor air purifier if available.",
                    "Sensitive Groups: Children, elderly, pregnant women, and respiratory patients should stay indoors."
            };
        } else if (apiReading <= 300) {
            return new String[]{
                    "Respiratory Protection: Wear a properly sealed N95 respirator whenever stepping outside.",
                    "Outdoor Activities: Avoid all strenuous outdoor exercise and move school/community activities indoors.",
                    "Indoor Air Care: Seal doors/windows, use HEPA air filtration, and drink plenty of water.",
                    "Sensitive Groups: Remain indoors strictly and keep prescribed inhalers or medications accessible."
            };
        } else {
            return new String[]{
                    "Respiratory Protection: Strictly wear an N95 respirator for any essential outdoor movement.",
                    "Outdoor Activities: Cancel all outdoor activities and minimise any unnecessary travel.",
                    "Indoor Air Care: Stay in a clean-air room with windows shut and HEPA filtration running continuously.",
                    "Official Advisories: Monitor Malaysian DOE APIMS & Ministry of Health (MOH) emergency notices; seek medical care immediately if breathless."
            };
        }
    }

    /**
     * Returns all 5 official Malaysian DOE API category guide items for RecommendationGuideAdapter.
     */
    public static List<DoeCategoryGuide> getAllDoeCategories() {
        List<DoeCategoryGuide> list = new ArrayList<>();
        list.add(new DoeCategoryGuide(
                "API 0 – 50",
                "Good",
                "Normal outdoor activities",
                "Air quality is clean. Safe for outdoor exercise and natural indoor ventilation.",
                0, 50, 25
        ));
        list.add(new DoeCategoryGuide(
                "API 51 – 100",
                "Moderate",
                "Reduce prolonged or strenuous outdoor activities if sensitive",
                "Acceptable air quality; unusually sensitive individuals should pace heavy exertion.",
                51, 100, 75
        ));
        list.add(new DoeCategoryGuide(
                "API 101 – 200",
                "Unhealthy",
                "Reduce outdoor activities, especially for sensitive groups",
                "Wear N95 masks for long outdoor exposure and keep windows closed during peak haze.",
                101, 200, 150
        ));
        list.add(new DoeCategoryGuide(
                "API 201 – 300",
                "Very Unhealthy",
                "Avoid strenuous outdoor activities",
                "Everyone should limit outdoor exposure; vulnerable groups should remain indoors.",
                201, 300, 250
        ));
        list.add(new DoeCategoryGuide(
                "API Above 300",
                "Hazardous",
                "Minimise outdoor exposure and follow official health advisories",
                "Health emergency warning: stay indoors with filtered air and wear N95 if travel is unavoidable.",
                301, Integer.MAX_VALUE, 350
        ));
        return list;
    }
}
