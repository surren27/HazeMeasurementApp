package com.example.hazemeasurementapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.hazemeasurementapp.activities.HazeReportActivity;
import com.example.hazemeasurementapp.database.FirebaseHelper;
import com.example.hazemeasurementapp.models.HazeMeasurement;
import com.example.hazemeasurementapp.utils.ApiClassifier;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main dashboard for the Haze Measurement Mobile Application.
 * The dashboard shows the latest API record for the selected location,
 * live barometer information, GPS status and the shared bottom navigation.
 */
public class MainActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_REQUEST = 100;

    public static final String EXTRA_SELECTED_LOCATION_NAME =
            "extra_selected_location_name";

    public static final String EXTRA_SELECTED_LOCATION_STATE =
            "extra_selected_location_state";

    private TextView tvLocation;
    private TextView tvApiCardLocation;
    private TextView tvApiValue;
    private TextView tvApiStatus;
    private TextView tvLastUpdated;
    private TextView tvPressureValue;
    private TextView tvApiSummary;
    private TextView tvGpsStatus;
    private TextView tvGpsStatusCard;

    private MaterialButton btnChooseLocation;
    private MaterialButton btnSavedLocations;
    private MaterialButton btnViewMeasurementDetails;
    private MaterialButton btnShareDashboardSummary;
    private View btnRefreshDashboard;

    private HazeMeasurement currentMeasurement;

    private DatabaseReference measurementsReference;
    private ValueEventListener measurementsListener;
    private DataSnapshot latestSnapshot;

    private LocationManager locationManager;
    private LocationListener locationListener;
    private boolean locationUpdatesActive = false;

    // Member 1: Barometer sensor.
    private SensorManager sensorManager;
    private Sensor pressureSensor;
    private SensorEventListener pressureSensorListener;
    private Float currentPressureHpa;

    private boolean manualLocationSelected = false;
    private String currentGpsLocationName;
    private String currentGpsState;
    private String selectedLocationName;
    private String selectedState;

    private boolean firstResume = true;

    private final ExecutorService geocoderExecutor = Executors.newSingleThreadExecutor();

    private final String[][] locations = {
            {"Kuantan", "Pahang"},
            {"Pekan", "Pahang"},
            {"Temerloh", "Pahang"},
            {"Bentong", "Pahang"},
            {"Mersing", "Johor"},
            {"Johor Bahru", "Johor"},
            {"Batu Pahat", "Johor"},
            {"Kota Bharu", "Kelantan"},
            {"Kuala Terengganu", "Terengganu"},
            {"Shah Alam", "Selangor"},
            {"Petaling Jaya", "Selangor"},
            {"Kuala Lumpur", "W.P. Kuala Lumpur"},
            {"George Town", "Pulau Pinang"},
            {"Ipoh", "Perak"},
            {"Alor Setar", "Kedah"},
            {"Melaka", "Melaka"},
            {"Seremban", "Negeri Sembilan"},
            {"Kuching", "Sarawak"},
            {"Kota Kinabalu", "Sabah"}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeViews();
        setupWindowInsets();
        initializeBarometer();
        BottomNavigationHelper.setup(this, BottomNavigationHelper.Screen.HOME, this::refreshDashboardFromFirebase);
        setupLocationSelection();

        displayNoMeasurement("Detecting your location. Please wait.");
        loadLatestMeasurement();
        startGpsUpdates();

        // Apply a saved location when this dashboard is opened from Saved Locations.
        applySavedLocationIntent(getIntent());
    }

    private void applySavedLocationIntent(Intent intent) {
        if (intent == null) return;

        String locationName = intent.getStringExtra(
                EXTRA_SELECTED_LOCATION_NAME
        );
        String state = intent.getStringExtra(
                EXTRA_SELECTED_LOCATION_STATE
        );

        if (locationName != null && state != null
                && !locationName.trim().isEmpty()
                && !state.trim().isEmpty()) {

            selectManualLocation(locationName, state);

            // Prevent the same selection from being applied again.
            intent.removeExtra(EXTRA_SELECTED_LOCATION_NAME);
            intent.removeExtra(EXTRA_SELECTED_LOCATION_STATE);
        }
    }

    private void initializeViews() {
        tvLocation = findViewById(R.id.tvLocation);
        tvApiCardLocation = findViewById(R.id.tvApiCardLocation);
        tvApiValue = findViewById(R.id.tvApiValue);
        tvApiStatus = findViewById(R.id.tvApiStatus);
        tvLastUpdated = findViewById(R.id.tvLastUpdated);
        tvPressureValue = findViewById(R.id.tvPressureValue);
        tvApiSummary = findViewById(R.id.tvApiSummary);
        tvGpsStatus = findViewById(R.id.tvGpsStatus);
        tvGpsStatusCard = findViewById(R.id.tvGpsStatusCard);

        btnChooseLocation = findViewById(R.id.btnChooseLocation);
        btnSavedLocations = findViewById(R.id.btnSavedLocations);
        btnViewMeasurementDetails = findViewById(R.id.btnViewMeasurementDetails);
        btnShareDashboardSummary = findViewById(R.id.btnShareDashboardSummary);
        btnRefreshDashboard = findViewById(R.id.btnRefreshDashboard);
    }

    private void setupWindowInsets() {
        View root = findViewById(R.id.mainRoot);
        int left = root.getPaddingLeft();
        int top = root.getPaddingTop();
        int right = root.getPaddingRight();
        int bottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(left + systemBars.left,
                    top + systemBars.top,
                    right + systemBars.right,
                    bottom + systemBars.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    private void updateGpsStatus(String status) {
        tvGpsStatus.setText(status);
        tvGpsStatusCard.setText(status);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void refreshDashboardFromFirebase() {
        if (measurementsReference == null) {
            loadLatestMeasurement();
            return;
        }

        tvLastUpdated.setText("Refreshing API information...");
        measurementsReference.get()
                .addOnSuccessListener(snapshot -> {
                    latestSnapshot = snapshot;
                    refreshDashboardForLocation();
                    Toast.makeText(this, "Dashboard refreshed", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(error -> {
                    tvLastUpdated.setText("Unable to refresh. Check your connection.");
                    Toast.makeText(this,
                            "Dashboard refresh failed: " + error.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // -------------------------------------------------------------------------
    // Location selection
    // -------------------------------------------------------------------------

    private void setupLocationSelection() {
        btnChooseLocation.setOnClickListener(v -> showLocationDialog());

        btnSavedLocations.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    SavedLocationsActivity.class
            );
            startActivity(intent);
        });

        btnViewMeasurementDetails.setOnClickListener(v -> showMeasurementDetails());
        btnShareDashboardSummary.setOnClickListener(v -> shareDashboardSummary());

        // Refresh the latest Firebase measurement data when the refresh icon is tapped.
        if (btnRefreshDashboard != null) {
            btnRefreshDashboard.setOnClickListener(v ->
                    refreshDashboardFromFirebase()
            );
        }
    }

    private void showLocationDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);

        int padding = dp(16);
        container.setPadding(padding, padding, padding, padding);

        EditText searchInput = new EditText(this);
        searchInput.setHint("Search city or state");
        searchInput.setSingleLine(true);

        ListView locationList = new ListView(this);
        ArrayList<String> allLocations = new ArrayList<>();
        for (String[] location : locations) {
            allLocations.add(location[0] + ", " + location[1]);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1,
                new ArrayList<>(allLocations));
        locationList.setAdapter(adapter);

        container.addView(searchInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        container.addView(locationList, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(350)));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Select location")
                .setView(container)
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Use current GPS", null)
                .create();

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.getFilter().filter(s);
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        locationList.setOnItemClickListener((parent, view, position, id) -> {
            String selected = adapter.getItem(position);
            if (selected != null) {
                String[] parts = selected.split(", ", 2);
                if (parts.length == 2) {
                    selectManualLocation(parts[0], parts[1]);
                    dialog.dismiss();
                }
            }
        });

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                .setOnClickListener(v -> {
                    dialog.dismiss();
                    useCurrentGpsLocation();
                }));
        dialog.show();
    }

    private void selectManualLocation(String locationName, String state) {
        manualLocationSelected = true;
        selectedLocationName = locationName;
        selectedState = state;

        tvLocation.setText(locationName + ", " + state);
        updateGpsStatus("Manual");
        updateApiCardLocationLabel();
        refreshDashboardForLocation();
    }

    private void useCurrentGpsLocation() {
        manualLocationSelected = false;
        if (currentGpsLocationName != null && currentGpsState != null) {
            selectedLocationName = currentGpsLocationName;
            selectedState = currentGpsState;
            tvLocation.setText(selectedLocationName + ", " + selectedState);
            updateGpsStatus("Active");
            updateApiCardLocationLabel();
            refreshDashboardForLocation();
        } else {
            updateGpsStatus("Searching...");
            tvLocation.setText("Detecting current location");
            startGpsUpdates();
        }
    }

    private void updateApiCardLocationLabel() {
        if (selectedLocationName != null && selectedState != null) {
            tvApiCardLocation.setText("LATEST API READING  ·  "
                    + selectedLocationName.toUpperCase(Locale.ROOT)
                    + ", " + selectedState.toUpperCase(Locale.ROOT));
        } else {
            tvApiCardLocation.setText("LATEST AIR POLLUTION INDEX READING");
        }
    }

    // -------------------------------------------------------------------------
    // Firebase: read and location-specific filtering
    // -------------------------------------------------------------------------

    private void loadLatestMeasurement() {
        measurementsReference = FirebaseHelper.getInstance().getAllMeasurements();
        measurementsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                latestSnapshot = snapshot;
                refreshDashboardForLocation();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                currentMeasurement = null;
                tvApiValue.setText("--");
                tvApiStatus.setText("Unable to load data");
                tvLastUpdated.setText("Please check your Firebase connection.");
                tvApiSummary.setText("Unable to retrieve API information.");
            }
        };
        measurementsReference.addValueEventListener(measurementsListener);
    }

    private void refreshDashboardForLocation() {
        updateApiCardLocationLabel();

        if (latestSnapshot == null) {
            displayNoMeasurement("Connecting to the measurement database...");
            return;
        }

        if (selectedLocationName == null || selectedState == null) {
            displayNoMeasurement("Waiting for a valid location.");
            return;
        }

        HazeMeasurement latestMeasurement = null;
        long latestTimestamp = Long.MIN_VALUE;

        for (DataSnapshot child : latestSnapshot.getChildren()) {
            HazeMeasurement measurement = child.getValue(HazeMeasurement.class);
            if (measurement == null || !matchesSelectedLocation(measurement)) {
                continue;
            }

            Long createdAt = measurement.getCreatedAt();
            long timestamp = createdAt != null ? createdAt : 0L;
            if (latestMeasurement == null || timestamp > latestTimestamp) {
                latestMeasurement = measurement;
                latestTimestamp = timestamp;
            }
        }

        if (latestMeasurement == null) {
            displayNoMeasurement("No API measurement is available for "
                    + selectedLocationName + ", " + selectedState + ".");
            return;
        }

        displayMeasurement(latestMeasurement);
    }

    private boolean matchesSelectedLocation(HazeMeasurement measurement) {
        String recordLocation = measurement.getLocationName();
        String recordState = measurement.getState();
        if (recordLocation == null || recordLocation.trim().isEmpty()) {
            return false;
        }

        String normalizedSelectedLocation = normalize(selectedLocationName);
        String normalizedSelectedState = normalize(selectedState);
        String[] locationParts = recordLocation.split(",", 2);
        String recordCity = normalize(locationParts[0]);
        String normalizedState = normalize(recordState);

        boolean cityMatches = recordCity.equals(normalizedSelectedLocation);
        boolean stateMatches = normalizedState.equals(normalizedSelectedState);
        if (normalizedState.isEmpty() && locationParts.length > 1) {
            stateMatches = normalize(locationParts[1]).equals(normalizedSelectedState);
        }
        return cityMatches && stateMatches;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim()
                .replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    // -------------------------------------------------------------------------
    // Dashboard presentation
    // -------------------------------------------------------------------------

    private void displayMeasurement(HazeMeasurement measurement) {
        currentMeasurement = measurement;
        Integer apiReading = measurement.getApiReading();
        updateApiCardLocationLabel();

        if (apiReading == null || apiReading < 0 || apiReading > 500) {
            tvApiValue.setText("--");
            tvApiStatus.setText("Invalid API reading");
            applyApiStatusStyle(-1);
            tvApiSummary.setText("The selected location has an invalid API reading.");
        } else {
            String hazeStatus = ApiClassifier.getHazeStatus(apiReading);
            String recommendation = ApiClassifier.getRecommendation(apiReading);

            tvApiValue.setText(String.valueOf(apiReading));
            tvApiStatus.setText(hazeStatus);
            applyApiStatusStyle(apiReading);
            tvApiSummary.setText(recommendation);
        }

        displayTimestamp(measurement);
        displayPressure(measurement);
    }

    private void applyApiStatusStyle(int apiReading) {

        int statusColor = ContextCompat.getColor(
                this,
                ApiClassifier.getStatusColor(apiReading)
        );

        tvApiStatus.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(statusColor)
        );

        // Use dark text on the yellow Moderate badge for readability.
        if (apiReading >= 51 && apiReading <= 100) {
            tvApiStatus.setTextColor(
                    ContextCompat.getColor(this, R.color.dark_text)
            );
        } else {
            tvApiStatus.setTextColor(
                    ContextCompat.getColor(this, R.color.surface_white)
            );
        }
    }

    private void displayTimestamp(HazeMeasurement measurement) {
        String date = measurement.getDate();
        String time = measurement.getTime();
        if (date != null && !date.trim().isEmpty()) {
            String timestamp = "Last updated: " + date;
            if (time != null && !time.trim().isEmpty()) {
                timestamp += "  ·  " + time;
            }
            tvLastUpdated.setText(timestamp);
        } else if (measurement.getCreatedAt() != null) {
            SimpleDateFormat formatter = new SimpleDateFormat(
                    "dd MMM yyyy, hh:mm a", Locale.getDefault());
            tvLastUpdated.setText("Last updated: "
                    + formatter.format(new Date(measurement.getCreatedAt())));
        } else {
            tvLastUpdated.setText("Measurement time unavailable");
        }
    }

    private void showMeasurementDetails() {
        if (currentMeasurement == null) {
            Toast.makeText(this,
                    "No measurement details are available for this location.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        HazeMeasurement measurement = currentMeasurement;
        Integer apiReading = measurement.getApiReading();
        String hazeStatus = apiReading != null && apiReading >= 0 && apiReading <= 500
                ? ApiClassifier.getHazeStatus(apiReading)
                : "Unavailable";

        StringBuilder details = new StringBuilder();
        details.append("Location: ")
                .append(valueOrUnavailable(measurement.getLocationName()))
                .append(", ")
                .append(valueOrUnavailable(measurement.getState()))
                .append("\nDate: ")
                .append(valueOrUnavailable(measurement.getDate()))
                .append("\nTime: ")
                .append(valueOrUnavailable(measurement.getTime()))
                .append("\nAPI Reading: ")
                .append(apiReading == null ? "Unavailable" : apiReading)
                .append("\nHaze Status: ")
                .append(hazeStatus);

        appendOptionalDetail(details, "PM2.5", measurement.getPm25(), " µg/m³");
        appendOptionalDetail(details, "PM10", measurement.getPm10(), " µg/m³");
        appendOptionalDetail(details, "Temperature", measurement.getTemperatureC(), " °C");
        appendOptionalDetail(details, "Humidity", measurement.getHumidityPercent(), "%");

        String recommendation = measurement.getRecommendation();
        if (recommendation == null || recommendation.trim().isEmpty()) {
            recommendation = apiReading != null && apiReading >= 0 && apiReading <= 500
                    ? ApiClassifier.getRecommendation(apiReading)
                    : "No recommendation available.";
        }
        details.append("\n\nRecommendation: ").append(recommendation);

        new AlertDialog.Builder(this)
                .setTitle("Measurement Details")
                .setMessage(details.toString())
                .setPositiveButton("Close", null)
                .show();
    }

    private void shareDashboardSummary() {
        if (currentMeasurement == null) {
            Toast.makeText(this,
                    "There is no API measurement to share.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        HazeMeasurement measurement = currentMeasurement;
        Integer apiReading = measurement.getApiReading();
        String hazeStatus = apiReading != null && apiReading >= 0 && apiReading <= 500
                ? ApiClassifier.getHazeStatus(apiReading)
                : "Unavailable";
        String recommendation = measurement.getRecommendation();
        if (recommendation == null || recommendation.trim().isEmpty()) {
            recommendation = apiReading != null && apiReading >= 0 && apiReading <= 500
                    ? ApiClassifier.getRecommendation(apiReading)
                    : "No recommendation available.";
        }

        String summary = "CLEAN AIR – HAZE DASHBOARD\n\n"
                + "Location: " + valueOrUnavailable(measurement.getLocationName())
                + ", " + valueOrUnavailable(measurement.getState()) + "\n"
                + "Date: " + valueOrUnavailable(measurement.getDate()) + "\n"
                + "Time: " + valueOrUnavailable(measurement.getTime()) + "\n"
                + "API Reading: " + (apiReading == null ? "Unavailable" : apiReading) + "\n"
                + "Haze Status: " + hazeStatus + "\n\n"
                + "Recommendation: " + recommendation;

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Clean Air – Haze Information");
        shareIntent.putExtra(Intent.EXTRA_TEXT, summary);

        startActivity(Intent.createChooser(shareIntent, "Share haze information"));
    }

    private String valueOrUnavailable(String value) {
        return value == null || value.trim().isEmpty() ? "Unavailable" : value;
    }

    private void appendOptionalDetail(
            StringBuilder details,
            String label,
            Double value,
            String unit) {
        details.append("\n").append(label).append(": ")
                .append(value == null
                        ? "Not available"
                        : String.format(Locale.getDefault(), "%.1f", value) + unit);
    }

    private void displayPressure(HazeMeasurement measurement) {
        if (currentPressureHpa != null) {
            updatePressureDisplay(currentPressureHpa);
            return;
        }

        Double savedPressure = measurement.getAtmosphericPressureHpa();
        if (savedPressure != null) {
            updatePressureDisplay(savedPressure.floatValue());
        } else {
            tvPressureValue.setText("--");
        }
    }

    private void displayNoMeasurement(String message) {
        currentMeasurement = null;
        tvApiValue.setText("--");
        tvApiStatus.setText("No reading");
        applyApiStatusStyle(-1);
        tvLastUpdated.setText("No matching API record found");
        tvApiSummary.setText(message);
        updateApiCardLocationLabel();

        if (currentPressureHpa != null) {
            updatePressureDisplay(currentPressureHpa);
        } else if (tvPressureValue != null) {
            tvPressureValue.setText("--");
        }
    }

    // -------------------------------------------------------------------------
    // Barometer sensor
    // -------------------------------------------------------------------------

    private void initializeBarometer() {
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager == null) {
            tvPressureValue.setText("Unavailable");
            return;
        }

        pressureSensor = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE);
        if (pressureSensor == null) {
            tvPressureValue.setText("--");
            return;
        }

        pressureSensorListener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent event) {
                if (event.sensor.getType() == Sensor.TYPE_PRESSURE
                        && event.values.length > 0) {
                    currentPressureHpa = event.values[0];
                    updatePressureDisplay(currentPressureHpa);
                }
            }

            @Override
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
                // Pressure accuracy changes do not require a UI update.
            }
        };
    }

    private void startBarometerUpdates() {
        if (sensorManager != null && pressureSensor != null
                && pressureSensorListener != null) {
            sensorManager.registerListener(pressureSensorListener,
                    pressureSensor, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    private void stopBarometerUpdates() {
        if (sensorManager != null && pressureSensorListener != null) {
            sensorManager.unregisterListener(pressureSensorListener);
        }
    }

    private void updatePressureDisplay(float pressureHpa) {
        tvPressureValue.setText(String.format(Locale.getDefault(), "%.1f", pressureHpa));
    }

    // -------------------------------------------------------------------------
    // GPS location sensor
    // -------------------------------------------------------------------------

    private void startGpsUpdates() {
        if (locationManager == null) {
            locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        }
        if (locationManager == null) {
            updateGpsStatus("Unavailable");
            return;
        }

        if (!hasLocationPermission()) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);
            updateGpsStatus("Permission required");
            return;
        }
        requestGpsLocation();
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestGpsLocation() {
        if (locationManager == null || !hasLocationPermission()) {
            return;
        }

        if (locationListener == null) {
            locationListener = new LocationListener() {
                @Override
                public void onLocationChanged(@NonNull Location location) {
                    displayGpsLocation(location);
                }

                @Override
                public void onProviderEnabled(@NonNull String provider) {
                    updateGpsStatus("Searching...");
                }

                @Override
                public void onProviderDisabled(@NonNull String provider) {
                    if (!manualLocationSelected) {
                        updateGpsStatus("GPS disabled");
                    }
                }

                @Override
                public void onStatusChanged(String provider, int status, Bundle extras) {
                    // Retained for LocationListener compatibility.
                }
            };
        }

        boolean fineGranted = ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean updatesRequested = false;

        try {
            if (fineGranted && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER,
                        5000L, 10f, locationListener);
                updatesRequested = true;
            }

            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,
                        5000L, 25f, locationListener);
                updatesRequested = true;
            }

            Location lastLocation = null;
            if (fineGranted && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lastLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (lastLocation == null
                    && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lastLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }

            if (lastLocation != null) {
                displayGpsLocation(lastLocation);
            } else if (!updatesRequested) {
                updateGpsStatus("GPS disabled");
                tvLocation.setText("Choose a location");
            } else {
                updateGpsStatus("Searching...");
            }
            locationUpdatesActive = updatesRequested;
        } catch (SecurityException exception) {
            updateGpsStatus("Permission denied");
        } catch (IllegalArgumentException exception) {
            updateGpsStatus("Location unavailable");
        }
    }

    private void stopGpsUpdates() {
        if (locationManager != null && locationListener != null && locationUpdatesActive) {
            try {
                locationManager.removeUpdates(locationListener);
            } catch (SecurityException ignored) {
                // Permission may have been revoked while the activity was paused.
            }
            locationUpdatesActive = false;
        }
    }

    private void displayGpsLocation(Location location) {
        double latitude = location.getLatitude();
        double longitude = location.getLongitude();

        geocoderExecutor.execute(() -> {
            String locationName = null;
            String stateName = null;
            try {
                Geocoder geocoder = new Geocoder(MainActivity.this, Locale.getDefault());
                List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address address = addresses.get(0);
                    locationName = address.getLocality();
                    if (locationName == null || locationName.trim().isEmpty()) {
                        locationName = address.getSubAdminArea();
                    }
                    stateName = address.getAdminArea();
                }
            } catch (IOException | IllegalArgumentException ignored) {
                // GPS coordinates remain available if reverse geocoding fails.
            }

            String finalLocationName = locationName;
            String finalStateName = stateName;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (finalLocationName != null && !finalLocationName.trim().isEmpty()
                        && finalStateName != null && !finalStateName.trim().isEmpty()) {
                    currentGpsLocationName = finalLocationName;
                    currentGpsState = finalStateName;

                    if (!manualLocationSelected) {
                        selectedLocationName = currentGpsLocationName;
                        selectedState = currentGpsState;
                        tvLocation.setText(selectedLocationName + ", " + selectedState);
                        updateGpsStatus("Active");
                        updateApiCardLocationLabel();
                        refreshDashboardForLocation();
                    }
                } else if (!manualLocationSelected) {
                    tvLocation.setText(String.format(Locale.getDefault(),
                            "%.5f, %.5f", latitude, longitude));
                    updateGpsStatus("Coordinates detected");
                    tvApiCardLocation.setText("API READING FOR DETECTED COORDINATES");
                    displayNoMeasurement("GPS coordinates were detected, but the area name could not be identified.");
                }
            });
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (hasLocationPermission()) {
                requestGpsLocation();
            } else {
                updateGpsStatus("Permission denied");
                tvLocation.setText("Choose a location");
            }
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        applySavedLocationIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        startBarometerUpdates();

        if (!firstResume && !manualLocationSelected && hasLocationPermission()) {
            requestGpsLocation();
        }
        firstResume = false;
    }

    @Override
    protected void onPause() {
        stopBarometerUpdates();
        stopGpsUpdates();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        stopBarometerUpdates();
        stopGpsUpdates();
        if (measurementsReference != null && measurementsListener != null) {
            measurementsReference.removeEventListener(measurementsListener);
        }
        geocoderExecutor.shutdownNow();
        super.onDestroy();
    }
}
