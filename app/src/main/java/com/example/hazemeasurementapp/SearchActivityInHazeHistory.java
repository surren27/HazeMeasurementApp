package com.example.hazemeasurementapp;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Context;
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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
public class SearchActivityInHazeHistory extends AppCompatActivity {
    private static final int locationPermissionCode = 100;

    private View btnSearchBack, btnNearMe, btnPickDate;
    private EditText etSearchQuery;
    private TextView tvSearchStatus;
    private RecyclerView rvSearchResults;

    private HazeHistoryAdapter adapter;
    private final List<HazeHistoryAdapter.HazeItem> allRecords = new ArrayList<>();
    private final List<HazeHistoryAdapter.HazeItem> searchResults = new ArrayList<>();

    private LocationManager locationManager;
    private LocationListener locationListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search_measurement);

        btnSearchBack = findViewById(R.id.btnSearchBack);
        btnNearMe = findViewById(R.id.btnNearMe);
        btnPickDate = findViewById(R.id.btnPickDate);
        etSearchQuery = findViewById(R.id.etSearchQuery);
        tvSearchStatus = findViewById(R.id.tvSearchStatus);
        rvSearchResults = findViewById(R.id.rvSearchResults);

        rvSearchResults.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HazeHistoryAdapter(searchResults, item -> {
            Toast.makeText(
                    this,
                    "Selected: " + item.locationName + " (API " + item.apiReading + ")",
                    Toast.LENGTH_SHORT
            ).show();
        });
        rvSearchResults.setAdapter(adapter);

        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        btnSearchBack.setOnClickListener(v -> finish());
        btnNearMe.setOnClickListener(v -> requestGpsSearch());
        btnPickDate.setOnClickListener(v -> showDatePicker());

        etSearchQuery.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterRecords(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        loadSampleRecords();
    }

    private void loadSampleRecords() {
        allRecords.clear();
        allRecords.add(new HazeHistoryAdapter.HazeItem("H001", "Shah Alam", "Selangor", "26/12/2026", "11:00 AM", 40, "Good", 1));
        allRecords.add(new HazeHistoryAdapter.HazeItem("H002", "Kuantan", "Pahang", "26/12/2026", "11:00 AM", 75, "Moderate", 1));
        allRecords.add(new HazeHistoryAdapter.HazeItem("H003", "Miri", "Sarawak", "24/12/2026", "10:00 AM", 102, "Unhealthy", 3));
        allRecords.add(new HazeHistoryAdapter.HazeItem("H004", "Kota Kinabalu", "Sabah", "21/12/2026", "11:00 AM", 220, "Very Unhealthy", 5));
        allRecords.add(new HazeHistoryAdapter.HazeItem("H005", "Kuala Terengganu", "Terengganu", "12/12/2026", "11:00 AM", 310, "Hazardous", 14));

        filterRecords("");
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    String formattedDate = String.format(
                            Locale.getDefault(),
                            "%02d/%02d/%04d",
                            selectedDay,
                            selectedMonth + 1,
                            selectedYear
                    );
                    etSearchQuery.setText(formattedDate);
                    etSearchQuery.setSelection(formattedDate.length());
                },
                year, month, day
        );
        dialog.show();
    }

    private void filterRecords(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
        searchResults.clear();

        for (HazeHistoryAdapter.HazeItem item : allRecords) {
            String fullLocation = (item.locationName + ", " + item.state).toLowerCase(Locale.ROOT);
            String date = item.date.toLowerCase(Locale.ROOT);

            if (query.isEmpty() || fullLocation.contains(query) || date.contains(query)) {
                searchResults.add(item);
            }
        }

        adapter.notifyDataSetChanged();

        int count = searchResults.size();
        if (count == 0) {
            tvSearchStatus.setText("Showing 0 records (no match found)");
        } else if (count == 1) {
            tvSearchStatus.setText("Showing 1 record");
        } else {
            tvSearchStatus.setText("Showing " + count + " records");
        }
    }

    private void requestGpsSearch() {
        boolean fineGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarseGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    locationPermissionCode
            );
            return;
        }

        fetchCurrentLocation();
    }

    private void fetchCurrentLocation() {
        if (locationManager == null) {
            Toast.makeText(this, "Location service unavailable on this device", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);

        if (!gpsEnabled && !networkEnabled) {
            Toast.makeText(this, "Please turn on GPS/Location in settings", Toast.LENGTH_LONG).show();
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
            } else {
                tvSearchStatus.setText("Getting current GPS location...");
                String provider = gpsEnabled ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;

                locationListener = new LocationListener() {
                    @Override
                    public void onLocationChanged(@NonNull Location location) {
                        locationManager.removeUpdates(this);
                        resolveLocationName(location);
                    }
                };
                locationManager.requestLocationUpdates(provider, 0, 0, locationListener);
            }
        } catch (SecurityException e) {
            Toast.makeText(this, "Location permission is required", Toast.LENGTH_SHORT).show();
        }
    }

    private void resolveLocationName(Location location) {
        tvSearchStatus.setText("Detecting nearby area...");

        // Geocoder uses network I/O, so run off the main UI thread
        new Thread(() -> {
            String city = "";
            String state = "";

            if (Geocoder.isPresent()) {
                Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                try {
                    List<Address> addresses = geocoder.getFromLocation(
                            location.getLatitude(), location.getLongitude(), 1
                    );
                    if (addresses != null && !addresses.isEmpty()) {
                        Address address = addresses.get(0);
                        if (address.getLocality() != null) {
                            city = address.getLocality();
                        }
                        if (address.getAdminArea() != null) {
                            state = address.getAdminArea();
                        }
                    }
                } catch (IOException ignored) {
                }
            }

            String finalCity = city;
            String finalState = state;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    applyGpsResult(finalCity, finalState, location);
                }
            });
        }).start();
    }

    private void applyGpsResult(String city, String state, Location location) {
        String searchTerm = !city.isEmpty() ? city : state;

        if (searchTerm.isEmpty()) {
            tvSearchStatus.setText(String.format(
                    Locale.getDefault(),
                    "GPS detected (%.4f, %.4f) - area name unavailable",
                    location.getLatitude(), location.getLongitude()
            ));
            Toast.makeText(this, "Could not resolve city/state name", Toast.LENGTH_SHORT).show();
            return;
        }

        etSearchQuery.setText(searchTerm);
        etSearchQuery.setSelection(searchTerm.length());

        // Fall back to state if exact city has no records
        if (searchResults.isEmpty() && !state.isEmpty() && !state.equalsIgnoreCase(searchTerm)) {
            etSearchQuery.setText(state);
            etSearchQuery.setSelection(state.length());
            Toast.makeText(this, "GPS: " + city + " (showing " + state + ")", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "GPS location: " + searchTerm, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == locationPermissionCode) {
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
                Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (locationManager != null && locationListener != null) {
            locationManager.removeUpdates(locationListener);
        }
    }
}
