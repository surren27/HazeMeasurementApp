package com.example.hazemeasurementapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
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

public class MainActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_REQUEST = 100;

    private View cardMeasurement;
    private View cardHistory;
    private View cardReports;

    private TextView tvLocation;
    private TextView tvApiValue;
    private TextView tvApiStatus;
    private TextView tvLastUpdated;
    private TextView tvPressureValue;
    private TextView tvApiSummary;
    private TextView tvGpsStatus;

    private MaterialButton btnChooseLocation;

    private DatabaseReference measurementsReference;
    private ValueEventListener measurementsListener;
    private DataSnapshot latestSnapshot;

    private LocationManager locationManager;
    private LocationListener locationListener;

    // BAROMETER SENSOR
    private SensorManager sensorManager;
    private Sensor pressureSensor;
    private SensorEventListener pressureSensorListener;
    private Float currentPressureHpa;

    private boolean locationUpdatesActive = false;
    private boolean manualLocationSelected = false;

    private String currentGpsLocationName;
    private String currentGpsState;

    private String selectedLocationName;
    private String selectedState;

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
        initializeBarometer();
        setupWindowInsets();
        setupModuleNavigation();
        setupLocationSelection();

        displayNoMeasurement(
                "Detecting your location. Please wait."
        );

        loadLatestMeasurement();
        startGpsUpdates();
    }

    private void initializeViews() {

        cardMeasurement = findViewById(R.id.cardMeasurement);
        cardHistory = findViewById(R.id.cardHistory);
        cardReports = findViewById(R.id.cardReports);

        tvLocation = findViewById(R.id.tvLocation);
        tvApiValue = findViewById(R.id.tvApiValue);
        tvApiStatus = findViewById(R.id.tvApiStatus);
        tvLastUpdated = findViewById(R.id.tvLastUpdated);
        tvPressureValue = findViewById(R.id.tvPressureValue);
        tvApiSummary = findViewById(R.id.tvApiSummary);
        tvGpsStatus = findViewById(R.id.tvGpsStatus);

        btnChooseLocation =
                findViewById(R.id.btnChooseLocation);
    }

    private void setupWindowInsets() {

        View mainScrollView =
                findViewById(R.id.mainScrollView);

        int initialLeft = mainScrollView.getPaddingLeft();
        int initialTop = mainScrollView.getPaddingTop();
        int initialRight = mainScrollView.getPaddingRight();
        int initialBottom = mainScrollView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(
                mainScrollView, (view, windowInsets) -> {

                    Insets systemBars = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            initialLeft + systemBars.left,
                            initialTop + systemBars.top,
                            initialRight + systemBars.right,
                            initialBottom + systemBars.bottom
                    );

                    return windowInsets;
                }
        );

        ViewCompat.requestApplyInsets(mainScrollView);
    }

    // MODULE NAVIGATION

    private void setupModuleNavigation() {

        cardMeasurement.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    RecordHazeActivity.class
            );
            startActivity(intent);
        });

        cardHistory.setOnClickListener(v ->
                startActivity(new Intent(
                        MainActivity.this,
                        HazeHistoryActivity.class
                )));

        cardReports.setOnClickListener(v ->
                startActivity(new Intent(
                        MainActivity.this,
                        HazeReportActivity.class
                )));
    }

    // LOCATION SELECTION

    private void setupLocationSelection() {

        btnChooseLocation.setOnClickListener(
                v -> showLocationDialog()
        );
    }

    private void showLocationDialog() {

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);

        int padding = (int) (16 * getResources()
                .getDisplayMetrics().density);

        container.setPadding(
                padding, padding, padding, padding
        );

        EditText searchInput = new EditText(this);
        searchInput.setHint("Search city or state");
        searchInput.setSingleLine(true);

        ListView locationList = new ListView(this);

        ArrayList<String> allLocations = new ArrayList<>();

        for (String[] location : locations) {

            allLocations.add(
                    location[0] + ", " + location[1]
            );
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_list_item_1,
                        new ArrayList<>(allLocations)
                );

        locationList.setAdapter(adapter);

        container.addView(
                searchInput,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                )
        );

        container.addView(
                locationList,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        (int) (350 * getResources()
                                .getDisplayMetrics().density)
                )
        );

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Select Location")
                .setView(container)
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Use Current GPS", null)
                .create();

        searchInput.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s, int start,
                            int count, int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s, int start,
                            int before, int count) {

                        adapter.getFilter().filter(s);
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                    }
                }
        );

        locationList.setOnItemClickListener(
                (parent, view, position, id) -> {

                    String selected =
                            adapter.getItem(position);

                    if (selected != null) {

                        String[] parts = selected.split(", ", 2);

                        if (parts.length == 2) {

                            selectManualLocation(
                                    parts[0],
                                    parts[1]
                            );

                            dialog.dismiss();
                        }
                    }
                }
        );

        dialog.setOnShowListener(d -> {

            dialog.getButton(
                    AlertDialog.BUTTON_NEUTRAL
            ).setOnClickListener(v -> {

                dialog.dismiss();
                useCurrentGpsLocation();
            });
        });

        dialog.show();
    }

    private void selectManualLocation(
            String locationName,
            String state) {

        manualLocationSelected = true;

        selectedLocationName = locationName;
        selectedState = state;

        tvLocation.setText(
                locationName + ", " + state
        );

        tvGpsStatus.setText("Manual");

        refreshDashboardForLocation();

        Toast.makeText(
                this,
                "Location selected: " +
                        locationName + ", " + state,
                Toast.LENGTH_SHORT
        ).show();
    }

    private void useCurrentGpsLocation() {

        manualLocationSelected = false;

        if (currentGpsLocationName != null &&
                currentGpsState != null) {

            selectedLocationName = currentGpsLocationName;
            selectedState = currentGpsState;

            tvLocation.setText(
                    selectedLocationName + ", " + selectedState
            );

            tvGpsStatus.setText("Active");

            refreshDashboardForLocation();

        } else {

            tvGpsStatus.setText("Searching...");
            tvLocation.setText("Detecting current location");

            startGpsUpdates();
        }
    }

    // FIREBASE READ AND LOCATION FILTERING

    private void loadLatestMeasurement() {

        measurementsReference = FirebaseHelper.getInstance()
                .getAllMeasurements();

        measurementsListener = new ValueEventListener() {

            @Override
            public void onDataChange(DataSnapshot snapshot) {

                latestSnapshot = snapshot;

                refreshDashboardForLocation();
            }

            @Override
            public void onCancelled(DatabaseError error) {

                tvApiValue.setText("--");
                tvApiStatus.setText("Unable to load data");

                tvLastUpdated.setText(
                        "Please check your Firebase connection."
                );

                tvApiSummary.setText(
                        "Unable to retrieve air quality information."
                );
            }
        };

        measurementsReference.addValueEventListener(
                measurementsListener
        );
    }

    private void refreshDashboardForLocation() {

        if (latestSnapshot == null) {
            return;
        }

        if (selectedLocationName == null ||
                selectedState == null) {

            displayNoMeasurement(
                    "Waiting for a valid location."
            );

            return;
        }

        HazeMeasurement latestMeasurement = null;
        long latestTimestamp = Long.MIN_VALUE;

        for (DataSnapshot child :
                latestSnapshot.getChildren()) {

            HazeMeasurement measurement =
                    child.getValue(HazeMeasurement.class);

            if (measurement == null) {
                continue;
            }

            if (!matchesSelectedLocation(measurement)) {
                continue;
            }

            Long createdAt = measurement.getCreatedAt();

            long timestamp = createdAt != null
                    ? createdAt : 0L;

            if (latestMeasurement == null ||
                    timestamp > latestTimestamp) {

                latestMeasurement = measurement;
                latestTimestamp = timestamp;
            }
        }

        if (latestMeasurement == null) {

            displayNoMeasurement(
                    "No measurement available for " +
                            selectedLocationName + ", " +
                            selectedState + "."
            );

            return;
        }

        displayMeasurement(latestMeasurement);
    }

    private boolean matchesSelectedLocation(
            HazeMeasurement measurement) {

        String recordLocation =
                measurement.getLocationName();

        String recordState =
                measurement.getState();

        if (recordLocation == null ||
                recordLocation.trim().isEmpty()) {
            return false;
        }

        String normalizedLocation =
                normalize(recordLocation);

        String normalizedSelectedLocation =
                normalize(selectedLocationName);

        String normalizedState =
                recordState == null
                        ? ""
                        : normalize(recordState);

        String normalizedSelectedState =
                normalize(selectedState);

        String[] locationParts =
                recordLocation.split(",", 2);

        String recordCity =
                normalize(locationParts[0]);

        boolean cityMatches =
                recordCity.equals(normalizedSelectedLocation);

        boolean stateMatches =
                normalizedState.equals(normalizedSelectedState);

        if (normalizedState.isEmpty() &&
                locationParts.length > 1) {

            stateMatches = normalize(locationParts[1])
                    .equals(normalizedSelectedState);
        }

        return cityMatches && stateMatches;
    }

    private String normalize(String value) {

        return value == null
                ? ""
                : value.trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    // DISPLAY FIREBASE MEASUREMENT

    private void displayMeasurement(
            HazeMeasurement measurement) {

        Integer apiReading = measurement.getApiReading();

        if (apiReading == null || apiReading < 0) {

            tvApiValue.setText("--");
            tvApiStatus.setText("Invalid API reading");

            tvApiSummary.setText(
                    "The selected location has an invalid API reading."
            );

        } else {

            String hazeStatus =
                    ApiClassifier.getHazeStatus(apiReading);

            String recommendation =
                    ApiClassifier.getRecommendation(apiReading);

            tvApiValue.setText(
                    String.valueOf(apiReading)
            );

            tvApiStatus.setText(hazeStatus);

            int statusColor = ContextCompat.getColor(
                    this,
                    ApiClassifier.getStatusColor(apiReading)
            );

            tvApiStatus.setTextColor(statusColor);

            tvApiSummary.setText(recommendation);
        }

        displayTimestamp(measurement);
        displayPressure(measurement);
    }

    private void displayTimestamp(
            HazeMeasurement measurement) {

        String date = measurement.getDate();
        String time = measurement.getTime();

        if (date != null && !date.trim().isEmpty()) {

            String timestamp = "Last updated: " + date;

            if (time != null && !time.trim().isEmpty()) {
                timestamp += " • " + time;
            }

            tvLastUpdated.setText(timestamp);

        } else if (measurement.getCreatedAt() != null) {

            SimpleDateFormat formatter =
                    new SimpleDateFormat(
                            "dd MMM yyyy, hh:mm a",
                            Locale.getDefault()
                    );

            String formattedDate = formatter.format(
                    new Date(measurement.getCreatedAt())
            );

            tvLastUpdated.setText(
                    "Last updated: " + formattedDate
            );

        } else {

            tvLastUpdated.setText(
                    "Measurement time unavailable"
            );
        }
    }

    private void displayPressure(
            HazeMeasurement measurement) {

        // Prefer the live barometer reading when the sensor is available.
        if (currentPressureHpa != null) {
            updatePressureDisplay(currentPressureHpa);
            return;
        }

        // Use the saved Firebase pressure as a fallback on unsupported devices.
        Double savedPressure =
                measurement.getAtmosphericPressureHpa();

        if (savedPressure != null) {
            updatePressureDisplay(savedPressure.floatValue());
        } else {
            tvPressureValue.setText("--");
        }
    }

    // BAROMETER SENSOR

    private void initializeBarometer() {

        sensorManager = (SensorManager)
                getSystemService(SENSOR_SERVICE);

        if (sensorManager == null) {
            tvPressureValue.setText("Unavailable");
            return;
        }

        pressureSensor = sensorManager.getDefaultSensor(
                Sensor.TYPE_PRESSURE
        );

        if (pressureSensor == null) {
            // Keep the Firebase pressure fallback if no physical/virtual
            // pressure sensor is provided by the device.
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
            public void onAccuracyChanged(
                    Sensor sensor, int accuracy) {
                // No additional action is required for pressure accuracy changes.
            }
        };
    }

    private void startBarometerUpdates() {

        if (sensorManager != null
                && pressureSensor != null
                && pressureSensorListener != null) {

            sensorManager.registerListener(
                    pressureSensorListener,
                    pressureSensor,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
        }
    }

    private void stopBarometerUpdates() {

        if (sensorManager != null && pressureSensorListener != null) {
            sensorManager.unregisterListener(pressureSensorListener);
        }
    }

    private void updatePressureDisplay(float pressureHpa) {

        tvPressureValue.setText(
                String.format(
                        Locale.getDefault(),
                        "%.1f",
                        pressureHpa
                )
        );
    }

    private void displayNoMeasurement(String message) {

        tvApiValue.setText("--");
        tvApiStatus.setText("No measurement available");

        tvApiStatus.setTextColor(
                ContextCompat.getColor(
                        this,
                        ApiClassifier.getStatusColor(0)
                )
        );

        tvLastUpdated.setText("No matching Firebase record");

        tvPressureValue.setText("--");

        tvApiSummary.setText(message);
    }

    // GPS LOCATION SENSOR

    private void startGpsUpdates() {

        locationManager = (LocationManager)
                getSystemService(LOCATION_SERVICE);

        if (locationManager == null) {

            tvGpsStatus.setText("Unavailable");
            return;
        }

        if (!hasLocationPermission()) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_REQUEST
            );

            tvGpsStatus.setText("Permission required");
            return;
        }

        requestGpsLocation();
    }

    private boolean hasLocationPermission() {

        return ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
                ||
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestGpsLocation() {

        if (locationManager == null ||
                !hasLocationPermission()) {
            return;
        }

        if (!locationManager.isProviderEnabled(
                LocationManager.GPS_PROVIDER)) {

            tvGpsStatus.setText("GPS disabled");
            return;
        }

        locationListener = location ->
                displayGpsLocation(location);

        try {

            Location lastLocation =
                    locationManager.getLastKnownLocation(
                            LocationManager.GPS_PROVIDER
                    );

            if (lastLocation != null) {
                displayGpsLocation(lastLocation);
            } else {
                tvGpsStatus.setText("Searching...");
            }

            if (!locationUpdatesActive) {

                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        1000,
                        0,
                        locationListener
                );

                locationUpdatesActive = true;
            }

        } catch (SecurityException e) {

            tvGpsStatus.setText("Permission denied");
        }
    }

    private void displayGpsLocation(Location location) {

        double latitude = location.getLatitude();
        double longitude = location.getLongitude();

        String coordinates = String.format(
                Locale.getDefault(),
                "%.5f, %.5f",
                latitude,
                longitude
        );

        new Thread(() -> {

            String locationName = null;
            String stateName = null;

            try {

                Geocoder geocoder = new Geocoder(
                        MainActivity.this,
                        Locale.getDefault()
                );

                List<Address> addresses =
                        geocoder.getFromLocation(
                                latitude,
                                longitude,
                                1
                        );

                if (addresses != null &&
                        !addresses.isEmpty()) {

                    Address address = addresses.get(0);

                    locationName = address.getLocality();

                    if (locationName == null ||
                            locationName.isEmpty()) {

                        locationName =
                                address.getSubAdminArea();
                    }

                    stateName = address.getAdminArea();
                }

            } catch (IOException | IllegalArgumentException e) {

                // Reverse geocoding is unavailable.
            }

            String finalLocationName = locationName;
            String finalStateName = stateName;

            runOnUiThread(() -> {

                if (finalLocationName != null &&
                        !finalLocationName.isEmpty() &&
                        finalStateName != null &&
                        !finalStateName.isEmpty()) {

                    currentGpsLocationName =
                            finalLocationName;

                    currentGpsState = finalStateName;

                    if (!manualLocationSelected) {

                        selectedLocationName =
                                currentGpsLocationName;

                        selectedState = currentGpsState;

                        tvLocation.setText(
                                selectedLocationName +
                                        ", " + selectedState
                        );

                        tvGpsStatus.setText("Active");

                        refreshDashboardForLocation();
                    }

                } else if (!manualLocationSelected) {

                    tvLocation.setText(coordinates);
                    tvGpsStatus.setText("Active");

                    displayNoMeasurement(
                            "GPS coordinates detected, but " +
                                    "the location name could not be identified."
                    );
                }
            });

        }).start();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == LOCATION_PERMISSION_REQUEST) {

            if (hasLocationPermission()) {

                requestGpsLocation();

            } else {

                tvGpsStatus.setText("Permission denied");

                tvLocation.setText(
                        "Location unavailable"
                );
            }
        }
    }

    // GENERAL

    private void showModuleMessage(String moduleName) {

        Toast.makeText(
                this,
                moduleName + " module is not integrated yet.",
                Toast.LENGTH_SHORT
        ).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        startBarometerUpdates();
    }

    @Override
    protected void onPause() {
        stopBarometerUpdates();
        super.onPause();
    }

    @Override
    protected void onDestroy() {

        if (locationManager != null &&
                locationListener != null &&
                locationUpdatesActive) {

            locationManager.removeUpdates(
                    locationListener
            );

            locationUpdatesActive = false;
        }

        if (measurementsReference != null &&
                measurementsListener != null) {

            measurementsReference.removeEventListener(
                    measurementsListener
            );
        }

        super.onDestroy();
    }
}
