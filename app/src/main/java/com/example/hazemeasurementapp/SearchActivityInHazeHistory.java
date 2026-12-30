package com.example.hazemeasurementapp;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hazemeasurementapp.database.FirebaseAuthHelper;
import com.example.hazemeasurementapp.database.FirebaseHelper;
import com.example.hazemeasurementapp.models.HazeMeasurement;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class SearchActivityInHazeHistory extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_CODE = 100;

    private View btnSearchBack;
    private View btnNearMe;
    private View btnPickDate;
    private EditText etSearchQuery;
    private TextView tvSearchStatus;
    private RecyclerView rvSearchResults;

    private HazeHistoryAdapter adapter;
    private final List<HazeMeasurement> allRecords = new ArrayList<>();
    private final List<HazeMeasurement> searchResults = new ArrayList<>();
    private ValueEventListener measurementsListener;

    private LocationManager locationManager;
    private LocationListener locationListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.search_page_in_haze_history);

        setupWindowInsets();
        initializeViews();
        setupRecyclerView();
        setupListeners();

        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        // Search is a sub-screen of History, so History remains selected.
        // Tapping History in the bottom bar returns to the main History screen.
        BottomNavigationHelper.setup(
                this,
                BottomNavigationHelper.Screen.HISTORY,
                this::returnToHistory
        );

        signInAndLoadRecords();
    }

    private void initializeViews() {
        btnSearchBack = findViewById(R.id.btnSearchBack);
        btnNearMe = findViewById(R.id.btnNearMe);
        btnPickDate = findViewById(R.id.btnPickDate);
        etSearchQuery = findViewById(R.id.etSearchQuery);
        tvSearchStatus = findViewById(R.id.tvSearchStatus);
        rvSearchResults = findViewById(R.id.rvSearchResults);
    }

    private void setupWindowInsets() {
        View root = findViewById(R.id.searchRoot);
        if (root == null) return;

        int initialLeft = root.getPaddingLeft();
        int initialTop = root.getPaddingTop();
        int initialRight = root.getPaddingRight();
        int initialBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout()
            );

            view.setPadding(
                    initialLeft + insets.left,
                    initialTop + insets.top,
                    initialRight + insets.right,
                    initialBottom + insets.bottom
            );

            return windowInsets;
        });

        ViewCompat.requestApplyInsets(root);
    }

    private void setupRecyclerView() {
        rvSearchResults.setLayoutManager(new LinearLayoutManager(this));

        adapter = new HazeHistoryAdapter(searchResults, item -> {
            Intent intent = new Intent(
                    SearchActivityInHazeHistory.this,
                    MeasurementDetailsActivity.class
            );
            intent.putExtra(
                    MeasurementDetailsActivity.EXTRA_RECORD_ID,
                    item.getRecordID()
            );
            startActivity(intent);
        });

        rvSearchResults.setAdapter(adapter);
    }

    private void setupListeners() {
        btnSearchBack.setOnClickListener(v -> returnToHistory());
        btnNearMe.setOnClickListener(v -> requestGpsSearch());
        btnPickDate.setOnClickListener(v -> showDatePicker());

        etSearchQuery.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // No action required before the search text changes.
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterRecords(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Filtering is handled in onTextChanged().
            }
        });
    }

    private void returnToHistory() {
        if (!isFinishing()) {
            finish();
            overridePendingTransition(0, 0);
        }
    }

    private void signInAndLoadRecords() {
        FirebaseAuthHelper.ensureSignedIn(new FirebaseAuthHelper.AuthCallback() {
            @Override
            public void onSuccess() {
                loadRecordsFromFirebase();
            }

            @Override
            public void onFailure(Exception exception) {
                tvSearchStatus.setText("Unable to connect to Firebase.");
                Toast.makeText(
                        SearchActivityInHazeHistory.this,
                        "Firebase sign-in failed: " + exception.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void loadRecordsFromFirebase() {
        if (measurementsListener != null) {
            FirebaseHelper.getInstance().getAllMeasurements()
                    .removeEventListener(measurementsListener);
        }

        measurementsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allRecords.clear();

                for (DataSnapshot child : snapshot.getChildren()) {
                    HazeMeasurement item = child.getValue(HazeMeasurement.class);
                    if (item != null) {
                        if (item.getRecordID() == null || item.getRecordID().trim().isEmpty()) {
                            item.setRecordID(child.getKey());
                        }
                        allRecords.add(item);
                    }
                }

                Collections.sort(allRecords, (first, second) -> Long.compare(
                        second.getCreatedAt() != null ? second.getCreatedAt() : 0L,
                        first.getCreatedAt() != null ? first.getCreatedAt() : 0L
                ));

                filterRecords(etSearchQuery.getText().toString());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                tvSearchStatus.setText("Unable to load records.");
                Toast.makeText(
                        SearchActivityInHazeHistory.this,
                        "Failed to load records: " + error.getMessage(),
                        Toast.LENGTH_SHORT
                ).show();
            }
        };

        FirebaseHelper.getInstance().getAllMeasurements()
                .addValueEventListener(measurementsListener);
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    String selectedDate = String.format(
                            Locale.getDefault(),
                            "%02d/%02d/%04d",
                            selectedDay,
                            selectedMonth + 1,
                            selectedYear
                    );
                    etSearchQuery.setText(selectedDate);
                    etSearchQuery.setSelection(selectedDate.length());
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        dialog.show();
    }

    private void filterRecords(String rawQuery) {
        String query = rawQuery == null
                ? ""
                : rawQuery.trim().toLowerCase(Locale.ROOT);

        searchResults.clear();

        for (HazeMeasurement item : allRecords) {
            String location = item.getLocationName() == null ? "" : item.getLocationName();
            String state = item.getState() == null ? "" : item.getState();
            String fullLocation = (location + ", " + state).toLowerCase(Locale.ROOT);
            String date = item.getDate() == null ? "" : item.getDate().toLowerCase(Locale.ROOT);

            if (query.isEmpty()
                    || fullLocation.contains(query)
                    || location.toLowerCase(Locale.ROOT).contains(query)
                    || state.toLowerCase(Locale.ROOT).contains(query)
                    || date.contains(query)) {
                searchResults.add(item);
            }
        }

        adapter.notifyDataSetChanged();

        int count = searchResults.size();
        if (count == 0) {
            tvSearchStatus.setText("Showing 0 records · No match found");
        } else if (count == 1) {
            tvSearchStatus.setText("Showing 1 record");
        } else {
            tvSearchStatus.setText("Showing " + count + " records");
        }
    }

    private void requestGpsSearch() {
        boolean fineGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_CODE
            );
            return;
        }

        fetchCurrentLocation();
    }

    private void fetchCurrentLocation() {
        if (locationManager == null) {
            tvSearchStatus.setText("Location service is unavailable.");
            return;
        }

        boolean gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);

        if (!gpsEnabled && !networkEnabled) {
            Toast.makeText(
                    this,
                    "Please enable GPS or Location services.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        try {
            Location lastLocation = null;

            if (gpsEnabled) {
                lastLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (lastLocation == null && networkEnabled) {
                lastLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }

            if (lastLocation != null) {
                resolveLocationName(lastLocation);
                return;
            }

            tvSearchStatus.setText("Getting current GPS location...");
            String provider = gpsEnabled
                    ? LocationManager.GPS_PROVIDER
                    : LocationManager.NETWORK_PROVIDER;

            if (locationListener != null) {
                locationManager.removeUpdates(locationListener);
            }

            locationListener = new LocationListener() {
                @Override
                public void onLocationChanged(@NonNull Location location) {
                    if (locationManager != null) {
                        locationManager.removeUpdates(this);
                    }
                    locationListener = null;
                    resolveLocationName(location);
                }
            };

            locationManager.requestLocationUpdates(provider, 1000L, 0f, locationListener);

        } catch (SecurityException exception) {
            Toast.makeText(this, "Location permission is required.", Toast.LENGTH_SHORT).show();
        }
    }

    private void resolveLocationName(Location location) {
        tvSearchStatus.setText("Detecting nearby area...");

        new Thread(() -> {
            String city = "";
            String state = "";

            if (Geocoder.isPresent()) {
                Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                try {
                    List<Address> addresses = geocoder.getFromLocation(
                            location.getLatitude(),
                            location.getLongitude(),
                            1
                    );

                    if (addresses != null && !addresses.isEmpty()) {
                        Address address = addresses.get(0);
                        if (address.getLocality() != null) city = address.getLocality();
                        if (address.getAdminArea() != null) state = address.getAdminArea();
                    }
                } catch (IOException ignored) {
                    // GPS coordinates remain available even if reverse geocoding fails.
                }
            }

            String resolvedCity = city;
            String resolvedState = state;

            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    applyGpsResult(resolvedCity, resolvedState, location);
                }
            });
        }).start();
    }

    private void applyGpsResult(String city, String state, Location location) {
        String searchTerm = !city.isEmpty() ? city : state;

        if (searchTerm.isEmpty()) {
            tvSearchStatus.setText(String.format(
                    Locale.getDefault(),
                    "GPS detected (%.4f, %.4f), but the area name is unavailable.",
                    location.getLatitude(),
                    location.getLongitude()
            ));
            return;
        }

        etSearchQuery.setText(searchTerm);
        etSearchQuery.setSelection(searchTerm.length());

        if (searchResults.isEmpty() && !state.isEmpty()
                && !state.equalsIgnoreCase(searchTerm)) {
            etSearchQuery.setText(state);
            etSearchQuery.setSelection(state.length());
            Toast.makeText(
                    this,
                    "No records for " + city + "; showing " + state + " instead.",
                    Toast.LENGTH_SHORT
            ).show();
        } else {
            Toast.makeText(this, "GPS location: " + searchTerm, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_CODE) {
            boolean granted = false;
            for (int result : grantResults) {
                if (result == PackageManager.PERMISSION_GRANTED) {
                    granted = true;
                    break;
                }
            }

            if (granted) {
                fetchCurrentLocation();
            } else {
                Toast.makeText(this, "Location permission denied.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (locationManager != null && locationListener != null) {
            locationManager.removeUpdates(locationListener);
            locationListener = null;
        }
    }

    @Override
    protected void onDestroy() {
        if (measurementsListener != null) {
            FirebaseHelper.getInstance().getAllMeasurements()
                    .removeEventListener(measurementsListener);
        }
        if (locationManager != null && locationListener != null) {
            locationManager.removeUpdates(locationListener);
            locationListener = null;
        }
        super.onDestroy();
    }
}
