package com.example.hazemeasurementapp;

import android.content.Intent;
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
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hazemeasurementapp.database.FirebaseAuthHelper;
import com.example.hazemeasurementapp.database.FirebaseHelper;
import com.example.hazemeasurementapp.models.HazeMeasurement;
import com.example.hazemeasurementapp.models.SavedLocation;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SavedLocationsActivity extends AppCompatActivity {

    private RecyclerView rvSavedLocations;
    private TextView tvSavedCount;
    private TextView tvEmptyLocations;

    private MaterialButton btnAddLocation;
    private MaterialButton btnSavedBack;

    private SavedLocationAdapter adapter;

    private final List<SavedLocation> locationList =
            new ArrayList<>();

    private final Map<String, HazeMeasurement> latestMeasurements =
            new HashMap<>();

    private final String[][] availableLocations = {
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

    private FirebaseHelper firebaseHelper;

    private DatabaseReference savedLocationsReference;
    private DatabaseReference measurementsReference;

    private ValueEventListener savedLocationsListener;
    private ValueEventListener measurementsListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saved_locations);

        applyWindowInsets();

        firebaseHelper = FirebaseHelper.getInstance();

        initializeViews();
        setupRecyclerView();
        setupClickListeners();

        BottomNavigationHelper.setup(
                this,
                BottomNavigationHelper.Screen.SAVED,
                null
        );

        authenticateAndLoadLocations();
    }

    private void applyWindowInsets() {

        View root = findViewById(R.id.savedLocationsRoot);

        int left = root.getPaddingLeft();
        int top = root.getPaddingTop();
        int right = root.getPaddingRight();
        int bottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(
                root, (view, windowInsets) -> {

                    Insets insets = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars() |
                                    WindowInsetsCompat.Type.displayCutout()
                    );

                    view.setPadding(
                            left + insets.left,
                            top + insets.top,
                            right + insets.right,
                            bottom + insets.bottom
                    );

                    return windowInsets;
                }
        );

        ViewCompat.requestApplyInsets(root);
    }

    private void initializeViews() {

        rvSavedLocations =
                findViewById(R.id.rvSavedLocations);

        tvSavedCount =
                findViewById(R.id.tvSavedCount);

        tvEmptyLocations =
                findViewById(R.id.tvEmptyLocations);

        btnAddLocation =
                findViewById(R.id.btnAddLocation);

        btnSavedBack =
                findViewById(R.id.btnSavedBack);
    }

    private void setupRecyclerView() {

        rvSavedLocations.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new SavedLocationAdapter(
                locationList,
                latestMeasurements,
                new SavedLocationAdapter.OnLocationActionListener() {

                    @Override
                    public void onEdit(SavedLocation location) {
                        showLocationPicker(location);
                    }

                    @Override
                    public void onDelete(SavedLocation location) {
                        confirmDeleteLocation(location);
                    }

                    @Override
                    public void onViewDashboard(SavedLocation location) {
                        openLocationOnDashboard(location);
                    }
                }
        );

        rvSavedLocations.setAdapter(adapter);
    }

    private void setupClickListeners() {

        btnSavedBack.setOnClickListener(v -> {
            finish();
            overridePendingTransition(0, 0);
        });

        btnAddLocation.setOnClickListener(v ->
                showLocationPicker(null)
        );
    }

    private void authenticateAndLoadLocations() {

        FirebaseAuthHelper.ensureSignedIn(
                new FirebaseAuthHelper.AuthCallback() {

                    @Override
                    public void onSuccess() {
                        attachSavedLocationsListener();
                        attachMeasurementsListener();
                    }

                    @Override
                    public void onFailure(Exception exception) {

                        Toast.makeText(
                                SavedLocationsActivity.this,
                                "Authentication failed: "
                                        + exception.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    // =========================================
    // SAVED LOCATIONS: FIREBASE READ
    // =========================================

    private void attachSavedLocationsListener() {

        savedLocationsReference =
                firebaseHelper.getAllSavedLocations();

        savedLocationsListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                locationList.clear();

                for (DataSnapshot child : snapshot.getChildren()) {

                    SavedLocation location =
                            child.getValue(SavedLocation.class);

                    if (location != null) {

                        if (location.getId() == null) {
                            location.setId(child.getKey());
                        }

                        locationList.add(location);
                    }
                }

                locationList.sort(
                        Comparator.comparing(
                                SavedLocation::getCreatedAt,
                                Comparator.nullsLast(
                                        Comparator.reverseOrder()
                                )
                        )
                );

                adapter.notifyDataSetChanged();
                updateEmptyState();
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                Toast.makeText(
                        SavedLocationsActivity.this,
                        "Unable to load saved locations: "
                                + error.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        };

        savedLocationsReference.addValueEventListener(
                savedLocationsListener
        );
    }

    // =========================================
    // HAZE MEASUREMENTS: FIREBASE READ
    // =========================================

    private void attachMeasurementsListener() {

        measurementsReference =
                firebaseHelper.getAllMeasurements();

        measurementsListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                latestMeasurements.clear();

                for (DataSnapshot child : snapshot.getChildren()) {

                    HazeMeasurement measurement =
                            child.getValue(HazeMeasurement.class);

                    if (measurement == null
                            || measurement.getLocationName() == null
                            || measurement.getApiReading() == null) {
                        continue;
                    }

                    String key = measurementKey(measurement);

                    if (key.isEmpty()) {
                        continue;
                    }

                    HazeMeasurement existing =
                            latestMeasurements.get(key);

                    long newTimestamp =
                            measurement.getCreatedAt() != null
                                    ? measurement.getCreatedAt()
                                    : 0L;

                    long existingTimestamp =
                            existing != null
                                    && existing.getCreatedAt() != null
                                    ? existing.getCreatedAt()
                                    : 0L;

                    if (existing == null ||
                            newTimestamp >= existingTimestamp) {

                        latestMeasurements.put(key, measurement);
                    }
                }

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                Toast.makeText(
                        SavedLocationsActivity.this,
                        "Unable to retrieve API readings: "
                                + error.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        };

        measurementsReference.addValueEventListener(
                measurementsListener
        );
    }

    private String measurementKey(HazeMeasurement measurement) {

        String location = measurement.getLocationName();
        String state = measurement.getState();

        if (location == null) {
            return "";
        }

        String[] parts = location.split(",", 2);

        String city = parts[0].trim();

        if ((state == null || state.trim().isEmpty())
                && parts.length > 1) {

            state = parts[1].trim();
        }

        return locationKey(city, state);
    }

    public static String locationKey(String city, String state) {

        String normalizedCity = normalize(city);
        String normalizedState = normalize(state);

        return normalizedCity + "|" + normalizedState;
    }

    private static String normalize(String value) {

        return value == null
                ? ""
                : value.trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    // =========================================
    // EMPTY STATE
    // =========================================

    private void updateEmptyState() {

        int count = locationList.size();

        tvSavedCount.setText(
                count + (count == 1
                        ? " saved location"
                        : " saved locations")
        );

        if (count == 0) {
            rvSavedLocations.setVisibility(View.GONE);
            tvEmptyLocations.setVisibility(View.VISIBLE);
        } else {
            rvSavedLocations.setVisibility(View.VISIBLE);
            tvEmptyLocations.setVisibility(View.GONE);
        }
    }

    // =========================================
    // LOCATION PICKER
    // =========================================

    private void showLocationPicker(
            SavedLocation existingLocation) {

        boolean editing = existingLocation != null;

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);

        int padding = (int) (16 *
                getResources().getDisplayMetrics().density);

        container.setPadding(
                padding, padding, padding, padding
        );

        EditText searchInput = new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setHint("Search city or state");

        ListView locationListView = new ListView(this);

        ArrayList<String> availableItems = new ArrayList<>();

        for (String[] location : availableLocations) {
            availableItems.add(
                    location[0] + ", " + location[1]
            );
        }

        ArrayAdapter<String> locationAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_list_item_1,
                        new ArrayList<>(availableItems)
                );

        locationListView.setAdapter(locationAdapter);

        container.addView(searchInput);

        container.addView(
                locationListView,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        (int) (350 *
                                getResources().getDisplayMetrics().density)
                )
        );

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(editing
                        ? "Change Saved Location"
                        : "Select Location")
                .setView(container)
                .setNegativeButton("Cancel", null)
                .create();

        searchInput.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count) {

                locationAdapter.getFilter().filter(s);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        locationListView.setOnItemClickListener(
                (parent, view, position, id) -> {

                    String selected =
                            locationAdapter.getItem(position);

                    if (selected == null) return;

                    String[] parts = selected.split(", ", 2);

                    if (parts.length != 2) return;

                    String city = parts[0].trim();
                    String state = parts[1].trim();

                    String excludedId = editing
                            ? existingLocation.getId()
                            : null;

                    if (isDuplicateLocation(
                            city, state, excludedId)) {

                        Toast.makeText(
                                this,
                                "This location is already saved.",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    if (editing) {

                        updateLocation(
                                existingLocation,
                                city,
                                state,
                                dialog
                        );

                    } else {

                        addLocation(city, state, dialog);
                    }
                }
        );

        dialog.show();
    }

    private boolean isDuplicateLocation(
            String city,
            String state,
            String excludedId) {

        for (SavedLocation location : locationList) {

            if (excludedId != null
                    && excludedId.equals(location.getId())) {
                continue;
            }

            String existingCity =
                    location.getLocationName() == null
                            ? ""
                            : location.getLocationName();

            String existingState =
                    location.getState() == null
                            ? ""
                            : location.getState();

            if (city.equalsIgnoreCase(existingCity)
                    && state.equalsIgnoreCase(existingState)) {
                return true;
            }
        }

        return false;
    }

    // =========================================
    // CREATE
    // =========================================

    private void addLocation(
            String city,
            String state,
            AlertDialog dialog) {

        SavedLocation location =
                new SavedLocation(city, state);

        firebaseHelper.addSavedLocation(location)
                .addOnSuccessListener(unused -> {

                    dialog.dismiss();

                    Toast.makeText(
                            this,
                            "Location saved successfully.",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .addOnFailureListener(error ->

                        Toast.makeText(
                                this,
                                "Unable to save location: "
                                        + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    // =========================================
    // UPDATE
    // =========================================

    private void updateLocation(
            SavedLocation existing,
            String city,
            String state,
            AlertDialog dialog) {

        SavedLocation updated =
                new SavedLocation(city, state);

        updated.setCreatedAt(existing.getCreatedAt());

        firebaseHelper.updateSavedLocation(
                        existing.getId(),
                        updated
                )
                .addOnSuccessListener(unused -> {

                    dialog.dismiss();

                    Toast.makeText(
                            this,
                            "Location updated successfully.",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .addOnFailureListener(error ->

                        Toast.makeText(
                                this,
                                "Unable to update location: "
                                        + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    // =========================================
    // DELETE
    // =========================================

    private void confirmDeleteLocation(
            SavedLocation location) {

        new AlertDialog.Builder(this)
                .setTitle("Delete Location")
                .setMessage(
                        "Are you sure you want to remove "
                                + location.getLocationName()
                                + ", " + location.getState() + "?"
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {

                    firebaseHelper.deleteSavedLocation(
                                    location.getId()
                            )
                            .addOnSuccessListener(unused ->

                                    Toast.makeText(
                                            this,
                                            "Location deleted successfully.",
                                            Toast.LENGTH_SHORT
                                    ).show()
                            )
                            .addOnFailureListener(error ->

                                    Toast.makeText(
                                            this,
                                            "Delete failed: "
                                                    + error.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show()
                            );
                })
                .show();
    }

    // =========================================
    // OPEN DASHBOARD FOR SELECTED LOCATION
    // =========================================

    private void openLocationOnDashboard(
            SavedLocation location) {

        Intent intent = new Intent(
                SavedLocationsActivity.this,
                MainActivity.class
        );

        intent.putExtra(
                MainActivity.EXTRA_SELECTED_LOCATION_NAME,
                location.getLocationName()
        );

        intent.putExtra(
                MainActivity.EXTRA_SELECTED_LOCATION_STATE,
                location.getState()
        );

        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP |
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        startActivity(intent);
        finish();
        overridePendingTransition(0, 0);
    }

    @Override
    protected void onDestroy() {

        if (savedLocationsReference != null
                && savedLocationsListener != null) {

            savedLocationsReference.removeEventListener(
                    savedLocationsListener
            );
        }

        if (measurementsReference != null
                && measurementsListener != null) {

            measurementsReference.removeEventListener(
                    measurementsListener
            );
        }

        super.onDestroy();
    }
}
