package com.example.hazemeasurementapp;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.hazemeasurementapp.database.FirebaseHelper;
import com.example.hazemeasurementapp.models.HazeMeasurement;
import com.example.hazemeasurementapp.utils.ApiClassifier;
import com.example.hazemeasurementapp.utils.ValidationHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RecordHazeActivity extends AppCompatActivity
        implements SensorEventListener, LocationListener {

    private EditText etApiValue;
    private EditText etPm25;
    private EditText etPm10;
    private EditText etTemperature;
    private EditText etHumidity;

    private TextView tvClassificationBadge;
    private TextView tvSelectedLocation;
    private TextView tvCoordinatesDetail;
    private TextView tvAmbientLightLux;
    private TextView tvLightStatus;
    private TextView tvApiSourceInfo;

    private RadioGroup rgLocationMode;
    private RadioButton rbGpsLocation;
    private RadioButton rbManualLocation;

    private Button btnFetchGps;
    private Button btnPickManual;
    private Button btnMapPreview;
    private Button btnSaveRecord;

    private View headerLayout;

    private SensorManager sensorManager;
    private Sensor lightSensor;
    private float currentLux = 0.0f;
    private boolean lightSensorAvailable = false;
    private boolean hasLightReading = false;

    private LocationManager locationManager;
    private Double currentLat;
    private Double currentLng;
    private String selectedLocationName = "";
    private String selectedState = "";
    private boolean isManualLocation = false;
    private boolean isLiveStationSelected = false;
    private Integer selectedLiveApi = null;
    private String apiDataSource = "Manual / sample entry";
    private String sourceStationId = null;
    private String sourceStationName = null;
    private String sourceTimestamp = null;

    private FirebaseHelper firebaseHelper;
    private final ExecutorService geocoderExecutor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<Intent> locationPickerLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(), result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            Intent data = result.getData();
                            String city = data.getStringExtra(
                                    LocationPickerActivity.EXTRA_LOCATION_NAME);
                            String state = data.getStringExtra(
                                    LocationPickerActivity.EXTRA_STATE_NAME);
                            boolean liveStation = data.getBooleanExtra(
                                    LocationPickerActivity.EXTRA_IS_LIVE_STATION, false);

                            if (city != null && state != null) {
                                Double latitude = data.hasExtra(LocationPickerActivity.EXTRA_LATITUDE)
                                        ? data.getDoubleExtra(LocationPickerActivity.EXTRA_LATITUDE, 0.0) : null;
                                Double longitude = data.hasExtra(LocationPickerActivity.EXTRA_LONGITUDE)
                                        ? data.getDoubleExtra(LocationPickerActivity.EXTRA_LONGITUDE, 0.0) : null;
                                int api = data.getIntExtra(LocationPickerActivity.EXTRA_API_READING, -1);
                                String stationId = data.getStringExtra(
                                        LocationPickerActivity.EXTRA_STATION_ID);
                                String stationName = data.getStringExtra(
                                        LocationPickerActivity.EXTRA_STATION_NAME);
                                String timestamp = data.getStringExtra(
                                        LocationPickerActivity.EXTRA_SOURCE_TIMESTAMP);
                                applySelectedLocation(city, state, liveStation, latitude, longitude,
                                        api, stationId, stationName, timestamp);
                            }
                        } else {
                            // Return to GPS mode if the manual picker was cancelled.
                            rbGpsLocation.setChecked(true);
                        }
                    });

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                        Boolean fineGranted = result.get(
                                Manifest.permission.ACCESS_FINE_LOCATION);
                        Boolean coarseGranted = result.get(
                                Manifest.permission.ACCESS_COARSE_LOCATION);

                        if (Boolean.TRUE.equals(fineGranted)
                                || Boolean.TRUE.equals(coarseGranted)) {
                            fetchGpsLocation();
                        } else {
                            tvSelectedLocation.setText("GPS permission denied");
                            tvCoordinatesDetail.setText(
                                    "Choose Manual Location to continue.");
                            Toast.makeText(this,
                                    "Location permission is required for GPS mode.",
                                    Toast.LENGTH_LONG).show();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_record_haze);

        firebaseHelper = FirebaseHelper.getInstance();

        initViews();
        setupWindowInsets();
        initSensors();
        initLocationManager();
        setupListeners();
        BottomNavigationHelper.setup(this, BottomNavigationHelper.Screen.ADD, this::refreshMeasurementPage);

        // The layout defaults to GPS mode. Start location acquisition explicitly.
        if (rbGpsLocation.isChecked()) {
            fetchGpsLocation();
        }
    }

    private void refreshMeasurementPage() {
        if (rbGpsLocation != null && rbGpsLocation.isChecked()) {
            fetchGpsLocation();
        } else {
            Toast.makeText(this, "Manual location retained. Your form entries are unchanged.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void initViews() {
        headerLayout = findViewById(R.id.headerLayout);

        ImageButton btnBackRecord = findViewById(R.id.btnBackRecord);
        etApiValue = findViewById(R.id.etApiValue);
        etPm25 = findViewById(R.id.etPm25);
        etPm10 = findViewById(R.id.etPm10);
        etTemperature = findViewById(R.id.etTemperature);
        etHumidity = findViewById(R.id.etHumidity);

        tvClassificationBadge = findViewById(R.id.tvClassificationBadge);
        tvSelectedLocation = findViewById(R.id.tvSelectedLocation);
        tvCoordinatesDetail = findViewById(R.id.tvCoordinatesDetail);
        tvAmbientLightLux = findViewById(R.id.tvAmbientLightLux);
        tvLightStatus = findViewById(R.id.tvLightStatus);
        tvApiSourceInfo = findViewById(R.id.tvApiSourceInfo);

        rgLocationMode = findViewById(R.id.rgLocationMode);
        rbGpsLocation = findViewById(R.id.rbGpsLocation);
        rbManualLocation = findViewById(R.id.rbManualLocation);

        btnFetchGps = findViewById(R.id.btnFetchGps);
        btnPickManual = findViewById(R.id.btnPickManual);
        btnMapPreview = findViewById(R.id.btnMapPreview);
        btnSaveRecord = findViewById(R.id.btnSaveRecord);

        btnBackRecord.setOnClickListener(v -> finish());
    }

    private void setupWindowInsets() {
        if (headerLayout == null) {
            return;
        }

        int initialLeft = headerLayout.getPaddingLeft();
        int initialTop = headerLayout.getPaddingTop();
        int initialRight = headerLayout.getPaddingRight();
        int initialBottom = headerLayout.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(headerLayout, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout());

            view.setPadding(
                    initialLeft + systemBars.left,
                    initialTop + systemBars.top,
                    initialRight + systemBars.right,
                    initialBottom);

            return windowInsets;
        });

        ViewCompat.requestApplyInsets(headerLayout);
    }

    private void initSensors() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);

        if (sensorManager != null) {
            lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
        }

        lightSensorAvailable = lightSensor != null;

        if (!lightSensorAvailable) {
            tvAmbientLightLux.setText("Ambient Light: Sensor not available");
            tvLightStatus.setText("N/A");
        } else {
            tvAmbientLightLux.setText("Ambient Light: Waiting for reading...");
            tvLightStatus.setText("READY");
        }
    }

    private void initLocationManager() {
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
    }

    private void setupListeners() {
        etApiValue.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateApiClassificationBadge(s.toString());
                if (selectedLiveApi != null
                        && !String.valueOf(selectedLiveApi).equals(s.toString().trim())) {
                    tvApiSourceInfo.setText("Source: DOE APIMS · The imported API value has been edited manually.");
                } else if (selectedLiveApi != null && sourceStationId != null) {
                    tvApiSourceInfo.setText("Source: DOE APIMS · Station " + sourceStationId
                            + " · Reading time: " + formatSourceTimestamp(sourceTimestamp));
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        rgLocationMode.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbGpsLocation) {
                fetchGpsLocation();
            } else if (checkedId == R.id.rbManualLocation) {
                openLocationPicker();
            }
        });

        btnFetchGps.setOnClickListener(v -> {
            if (!rbGpsLocation.isChecked()) {
                rbGpsLocation.setChecked(true);
            } else {
                fetchGpsLocation();
            }
        });

        btnPickManual.setOnClickListener(v -> {
            if (!rbManualLocation.isChecked()) {
                rbManualLocation.setChecked(true);
            } else {
                openLocationPicker();
            }
        });

        btnMapPreview.setOnClickListener(v -> openMapPreview());
        btnSaveRecord.setOnClickListener(v -> saveHazeRecord());
    }

    private void updateApiClassificationBadge(String input) {
        if (ValidationHelper.isValidApiValue(input)) {
            int apiValue = Integer.parseInt(input.trim());
            String status = ApiClassifier.getHazeStatus(apiValue);
            tvClassificationBadge.setText(status);

            int color = ContextCompat.getColor(
                    this, ApiClassifier.getStatusColor(apiValue));
            tvClassificationBadge.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(color));
        } else {
            tvClassificationBadge.setText("Invalid");
            int color = ContextCompat.getColor(
                    this, ApiClassifier.getStatusColor(-1));
            tvClassificationBadge.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(color));
        }
    }

    private boolean hasLocationPermission() {
        return ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    private void fetchGpsLocation() {
        if (locationManager == null) {
            tvSelectedLocation.setText("Location service unavailable");
            return;
        }

        if (!hasLocationPermission()) {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
            return;
        }

        isManualLocation = false;
        isLiveStationSelected = false;
        if (sourceStationId != null) {
            // Do not leave a different station's API value in the form after switching to device GPS.
            etApiValue.setText("");
        }
        selectedLiveApi = null;
        sourceStationId = null;
        sourceStationName = null;
        sourceTimestamp = null;
        apiDataSource = "User-entered API reading";
        tvApiSourceInfo.setText(
                "Source: Enter an API value from a reliable source. GPS only identifies your location.");
        tvSelectedLocation.setText("GPS Location: Fetching...");
        tvCoordinatesDetail.setText("Waiting for location coordinates...");

        boolean providerAvailable = false;
        boolean fineGranted = ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarseGranted = ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;

        try {
            if (fineGranted
                    && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER, 1000L, 0f, this);
                providerAvailable = true;
            }

            if ((fineGranted || coarseGranted)
                    && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER, 1000L, 0f, this);
                providerAvailable = true;
            }

            Location lastKnown = null;
            if (fineGranted
                    && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lastKnown = locationManager.getLastKnownLocation(
                        LocationManager.GPS_PROVIDER);
            }

            if (lastKnown == null && (fineGranted || coarseGranted)
                    && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lastKnown = locationManager.getLastKnownLocation(
                        LocationManager.NETWORK_PROVIDER);
            }

            if (lastKnown != null) {
                applyGpsLocation(lastKnown);
            } else if (!providerAvailable) {
                tvSelectedLocation.setText("GPS is disabled");
                tvCoordinatesDetail.setText(
                        "Enable location services or choose a manual location.");
            }

        } catch (SecurityException e) {
            tvSelectedLocation.setText("Location permission denied");
            tvCoordinatesDetail.setText("Choose Manual Location to continue.");
        } catch (IllegalArgumentException e) {
            tvSelectedLocation.setText("Unable to access location provider");
            tvCoordinatesDetail.setText("Choose Manual Location to continue.");
        }
    }

    @SuppressLint("SetTextI18n")
    private void applyGpsLocation(Location location) {
        currentLat = location.getLatitude();
        currentLng = location.getLongitude();
        isManualLocation = false;

        tvCoordinatesDetail.setText(
                "Lat: " + String.format(Locale.US, "%.5f", currentLat)
                        + ", Lng: " + String.format(Locale.US, "%.5f", currentLng));

        tvSelectedLocation.setText("GPS Location: Identifying area...");
        performReverseGeocoding(currentLat, currentLng);
    }

    private void performReverseGeocoding(double latitude, double longitude) {
        geocoderExecutor.execute(() -> {
            String city = null;
            String state = null;

            try {
                Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);

                if (addresses != null && !addresses.isEmpty()) {
                    Address address = addresses.get(0);
                    city = address.getLocality();

                    if (city == null || city.trim().isEmpty()) {
                        city = address.getSubAdminArea();
                    }
                    if (city == null || city.trim().isEmpty()) {
                        city = address.getFeatureName();
                    }

                    state = address.getAdminArea();
                }
            } catch (Exception ignored) {
                // Coordinates remain available even when reverse geocoding fails.
            }

            String finalCity = city;
            String finalState = state;

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || isManualLocation) {
                    return;
                }

                selectedLocationName = finalCity != null && !finalCity.trim().isEmpty()
                        ? finalCity : "GPS Location";
                selectedState = finalState != null && !finalState.trim().isEmpty()
                        ? finalState : "Location detected";

                tvSelectedLocation.setText(
                        "GPS Location: " + selectedLocationName + ", " + selectedState);
            });
        });
    }

    private void applySelectedLocation(String city, String state, boolean liveStation,
                                       Double latitude, Double longitude, int apiValue,
                                       String stationId, String stationName, String timestamp) {
        if (locationManager != null) {
            locationManager.removeUpdates(this);
        }

        selectedLocationName = city;
        selectedState = state;
        currentLat = latitude;
        currentLng = longitude;
        isManualLocation = true;
        isLiveStationSelected = liveStation;

        if (liveStation) {
            selectedLiveApi = apiValue >= 0 ? apiValue : null;
            sourceStationId = stationId;
            sourceStationName = stationName;
            sourceTimestamp = timestamp;
            apiDataSource = "DOE APIMS";

            if (selectedLiveApi != null) {
                etApiValue.setText(String.valueOf(selectedLiveApi));
            }
            tvSelectedLocation.setText("DOE APIMS Station: " + stationName
                    + "\nArea: " + selectedLocationName + ", " + selectedState);
            if (currentLat != null && currentLng != null) {
                tvCoordinatesDetail.setText("Station coordinates: "
                        + String.format(Locale.US, "%.5f", currentLat) + ", "
                        + String.format(Locale.US, "%.5f", currentLng));
            } else {
                tvCoordinatesDetail.setText("DOE APIMS monitoring station");
            }
            tvApiSourceInfo.setText("Source: DOE APIMS · Station " + stationId
                    + " · Reading time: " + formatSourceTimestamp(timestamp)
                    + ". PM2.5 and PM10 are separate optional measurements.");
        } else {
            selectedLiveApi = null;
            sourceStationId = null;
            sourceStationName = null;
            sourceTimestamp = null;
            apiDataSource = "Manual / sample entry";
            etApiValue.setText("");
            tvSelectedLocation.setText(
                    "Manual Location: " + selectedLocationName + ", " + selectedState);
            tvCoordinatesDetail.setText(
                    "Manual/sample location • GPS coordinates not assigned");
            tvApiSourceInfo.setText(
                    "Source: Manual / lecturer sample data. Enter the API reading yourself.");
        }
    }

    private String formatSourceTimestamp(String rawTimestamp) {
        if (rawTimestamp == null || rawTimestamp.trim().isEmpty()) {
            return "not supplied";
        }
        try {
            java.text.SimpleDateFormat input = new java.text.SimpleDateFormat(
                    "yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            Date parsed = input.parse(rawTimestamp);
            if (parsed != null) {
                return new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                        .format(parsed) + " (Malaysia time)";
            }
        } catch (Exception ignored) {
        }
        return rawTimestamp.replace('T', ' ');
    }

    private void openLocationPicker() {
        Intent intent = new Intent(this, LocationPickerActivity.class);
        locationPickerLauncher.launch(intent);
    }

    private void openMapPreview() {
        if (selectedLocationName.trim().isEmpty()) {
            Toast.makeText(this, "Please select a location first.", Toast.LENGTH_SHORT).show();
            return;
        }

        String label = Uri.encode(selectedLocationName + ", " + selectedState);
        Uri mapUri;

        if (currentLat != null && currentLng != null) {
            mapUri = Uri.parse("geo:" + currentLat + "," + currentLng
                    + "?q=" + currentLat + "," + currentLng + "(" + label + ")");
        } else {
            mapUri = Uri.parse("geo:0,0?q=" + label);
        }

        Intent mapIntent = new Intent(Intent.ACTION_VIEW, mapUri);

        try {
            if (mapIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(mapIntent);
            } else {
                Intent webMapIntent = new Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://maps.google.com/?q=" + label));
                startActivity(webMapIntent);
            }
        } catch (Exception e) {
            Toast.makeText(this, "No map application is available.", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveHazeRecord() {
        String apiText = etApiValue.getText().toString().trim();
        String pm25Text = etPm25.getText().toString().trim();
        String pm10Text = etPm10.getText().toString().trim();
        String temperatureText = etTemperature.getText().toString().trim();
        String humidityText = etHumidity.getText().toString().trim();

        if (selectedLocationName.trim().isEmpty() || selectedState.trim().isEmpty()) {
            Toast.makeText(this, "Please select or detect a location first.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (!ValidationHelper.isValidApiValue(apiText)) {
            etApiValue.setError("Enter a whole API value from 0 to 500.");
            etApiValue.requestFocus();
            return;
        }

        if (!pm25Text.isEmpty() && !ValidationHelper.isValidDouble(pm25Text, 0, 1000)) {
            etPm25.setError("Enter a valid PM2.5 reading (0–1000), or leave it blank.");
            etPm25.requestFocus();
            return;
        }

        if (!pm10Text.isEmpty() && !ValidationHelper.isValidDouble(pm10Text, 0, 1000)) {
            etPm10.setError("Enter a valid PM10 reading (0–1000), or leave it blank.");
            etPm10.requestFocus();
            return;
        }

        if (!temperatureText.isEmpty() && !ValidationHelper.isValidDouble(temperatureText, -20, 60)) {
            etTemperature.setError("Enter a valid temperature (-20–60 °C), or leave it blank.");
            etTemperature.requestFocus();
            return;
        }

        if (!humidityText.isEmpty() && !ValidationHelper.isValidDouble(humidityText, 0, 100)) {
            etHumidity.setError("Enter valid humidity (0–100%), or leave it blank.");
            etHumidity.requestFocus();
            return;
        }

        int apiValue = Integer.parseInt(apiText);
        Double pm25 = pm25Text.isEmpty() ? null : Double.parseDouble(pm25Text);
        Double pm10 = pm10Text.isEmpty() ? null : Double.parseDouble(pm10Text);
        Double temperature = temperatureText.isEmpty() ? null : Double.parseDouble(temperatureText);
        Double humidity = humidityText.isEmpty() ? null : Double.parseDouble(humidityText);

        String hazeStatus = ApiClassifier.getHazeStatus(apiValue);
        String recommendation = ApiClassifier.getRecommendation(apiValue);

        long now = System.currentTimeMillis();
        String date = new SimpleDateFormat("dd/MM/yyyy", Locale.US)
                .format(new Date(now));

        String time = new SimpleDateFormat("HH:mm:ss", Locale.US)
                .format(new Date(now));

        HazeMeasurement measurement = new HazeMeasurement();
        measurement.setLocationName(selectedLocationName);
        measurement.setState(selectedState);
        measurement.setDate(date);
        measurement.setTime(time);
        measurement.setApiReading(apiValue);
        measurement.setHazeStatus(hazeStatus);
        measurement.setRecommendation(recommendation);
        measurement.setPm25(pm25);
        measurement.setPm10(pm10);
        measurement.setTemperatureC(temperature);
        measurement.setHumidityPercent(humidity);
        measurement.setLatitude(currentLat);
        measurement.setLongitude(currentLng);
        measurement.setAmbientLightLux(lightSensorAvailable && hasLightReading ? (double) currentLux : null);
        String savedApiSource = apiDataSource;
        if (selectedLiveApi != null && apiValue != selectedLiveApi) {
            savedApiSource = "DOE APIMS (API value manually adjusted)";
        }
        measurement.setApiSource(savedApiSource);
        measurement.setStationId(sourceStationId);
        measurement.setStationName(sourceStationName);
        measurement.setSourceTimestamp(sourceTimestamp);

        btnSaveRecord.setEnabled(false);
        btnSaveRecord.setText("Saving to Firebase...");

        firebaseHelper.addMeasurement(measurement)
                .addOnSuccessListener(unused -> {
                    // Sensor logs are supplementary; a log failure does not undo the measurement.
                    if (lightSensorAvailable && hasLightReading) {
                        firebaseHelper.addSensorEvent(
                                "LIGHT",
                                "Ambient light recorded with haze measurement",
                                currentLux);
                    }

                    if (isLiveStationSelected && sourceStationId != null) {
                        firebaseHelper.addSensorEvent(
                                "DOE_APIMS",
                                "Live DOE APIMS monitoring station selected for haze measurement",
                                sourceStationId + " | " + sourceStationName + " | API " + apiValue
                                        + " | " + sourceTimestamp);
                    } else {
                        Object locationValue = isManualLocation
                                ? selectedLocationName + ", " + selectedState
                                : (currentLat != null && currentLng != null
                                ? currentLat + ", " + currentLng
                                : "GPS coordinates unavailable");

                        firebaseHelper.addSensorEvent(
                                "GPS",
                                isManualLocation
                                        ? "Manual/sample location selected for haze measurement"
                                        : "GPS location recorded with haze measurement",
                                locationValue);
                    }

                    Toast.makeText(
                            RecordHazeActivity.this,
                            "Haze measurement saved successfully!",
                            Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnSaveRecord.setEnabled(true);
                    btnSaveRecord.setText("Save Measurement to Firebase");
                    Toast.makeText(
                            RecordHazeActivity.this,
                            "Failed to save measurement: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (sensorManager != null && lightSensor != null) {
            boolean registered = sensorManager.registerListener(
                    this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL);

            if (registered) {
                tvLightStatus.setText("ACTIVE");
            } else {
                tvLightStatus.setText("UNAVAILABLE");
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }

        if (locationManager != null) {
            locationManager.removeUpdates(this);
        }
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_LIGHT && event.values.length > 0) {
            currentLux = event.values[0];
            hasLightReading = true;
            tvAmbientLightLux.setText(
                    "Ambient Light: " + String.format(Locale.US, "%.1f", currentLux)
                            + " Lux");
            tvLightStatus.setText("ACTIVE");
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No accuracy-specific handling is required for this reading.
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        if (locationManager != null) {
            locationManager.removeUpdates(this);
        }
        applyGpsLocation(location);
    }

    @Override
    public void onProviderEnabled(@NonNull String provider) {
        // A fresh location will be requested when GPS mode is selected.
    }

    @Override
    public void onProviderDisabled(@NonNull String provider) {
        if (!isManualLocation) {
            tvSelectedLocation.setText("GPS provider disabled");
            tvCoordinatesDetail.setText(
                    "Enable location services or choose a manual location.");
        }
    }

    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {
        // Deprecated callback retained for LocationListener compatibility.
    }

    @Override
    protected void onDestroy() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        if (locationManager != null) {
            locationManager.removeUpdates(this);
        }
        geocoderExecutor.shutdownNow();
        super.onDestroy();
    }
}
