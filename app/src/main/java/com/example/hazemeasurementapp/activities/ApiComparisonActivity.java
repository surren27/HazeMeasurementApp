package com.example.hazemeasurementapp.activities;

import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hazemeasurementapp.R;
import com.example.hazemeasurementapp.BottomNavigationHelper;
import com.example.hazemeasurementapp.adapters.ApiComparisonAdapter;
import com.example.hazemeasurementapp.database.FirebaseAuthHelper;
import com.example.hazemeasurementapp.database.FirebaseHelper;
import com.example.hazemeasurementapp.models.ComparisonRowItem;
import com.example.hazemeasurementapp.models.HazeMeasurement;
import com.example.hazemeasurementapp.utils.ApiClassifier;
import com.example.hazemeasurementapp.utils.ReportAnalyticsHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * ApiComparisonActivity — Location & Chronological API Comparison
 *
 * Responsibilities:
 * 1. Retrieves all HazeMeasurement records from Firebase Realtime Database.
 * 2. Provides Compare by Location vs Compare by Date mode toggles and Record A / Record B Spinners.
 * 3. Displays side-by-side metrics (handling null optional fields safely as "N/A"), API delta,
 *    percentage change, DOE status shift, and proportional visual comparison bars.
 * 4. Displays consecutive deltas in a RecyclerView (ApiComparisonAdapter).
 * 5. Integrates Hardware Sensor 2: Barometer / Pressure Sensor (Sensor.TYPE_PRESSURE) as
 *    Supplementary Environmental Context, comparing live hPa with saved record pressure and logging
 *    pressure events to Firebase SensorEvents.
 * 6. Launches HazeRecommendationActivity for the higher-risk reading (Explicit Intent)
 *    and shares comparison text via ACTION_SEND (Implicit Intent).
 */
public class ApiComparisonActivity extends AppCompatActivity implements SensorEventListener {

    private View btnComparisonBack;
    private TextView btnModeLocation;
    private TextView btnModeDate;

    private MaterialCardView cardCompEmptyBanner;
    private TextView tvCompEmptyMessage;

    private Spinner spinnerRecordA;
    private Spinner spinnerRecordB;

    // Side-by-Side Column A
    private TextView tvColALocation;
    private TextView tvColADateTime;
    private TextView tvColAApi;
    private MaterialCardView cardColABadge;
    private TextView tvColAStatus;
    private TextView tvColAMetrics;

    // Side-by-Side Column B
    private TextView tvColBLocation;
    private TextView tvColBDateTime;
    private TextView tvColBApi;
    private MaterialCardView cardColBBadge;
    private TextView tvColBStatus;
    private TextView tvColBMetrics;

    // Difference & Visual Bar Views
    private TextView tvDiffHeadline;
    private TextView tvDiffSubtext;
    private TextView tvBarLabelA;
    private View viewVisualBarA;
    private TextView tvBarLabelB;
    private View viewVisualBarB;

    // Sensor 2: Barometer (Sensor.TYPE_PRESSURE)
    private TextView tvLivePressureValue;
    private TextView tvPressureCondition;
    private TextView tvPressureRecordCompare;
    private MaterialButton btnSavePressureEvent;
    private SensorManager sensorManager;
    private Sensor pressureSensor;
    private Float currentPressureHpa = null;

    private MaterialButton btnViewHigherRiskAdvice;
    private MaterialButton btnShareComparison;

    private TextView tvCompListHeader;
    private RecyclerView rvComparisonDeltas;
    private ApiComparisonAdapter comparisonAdapter;

    private final List<HazeMeasurement> allFirebaseRecords = new ArrayList<>();
    private final List<HazeMeasurement> orderedRecords = new ArrayList<>();
    private final List<ComparisonRowItem> deltaRows = new ArrayList<>();

    private boolean compareByLocationMode = true;
    private boolean suppressSpinnerCallbacks = false;

    private HazeMeasurement selectedRecordA = null;
    private HazeMeasurement selectedRecordB = null;

    private ValueEventListener measurementsListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_api_comparison);

        initializeViews();
        setupWindowInsets();
        setupRecyclerView();
        initializeBarometerSensor();
        setupListeners();
        BottomNavigationHelper.setup(
                this,
                BottomNavigationHelper.Screen.REPORTS,
                () -> BottomNavigationHelper.openScreen(
                        this, BottomNavigationHelper.Screen.REPORTS)
        );
        authenticateAndLoadMeasurements();
    }

    private void initializeViews() {
        btnComparisonBack = findViewById(R.id.btnComparisonBack);
        btnModeLocation = findViewById(R.id.btnModeLocation);
        btnModeDate = findViewById(R.id.btnModeDate);

        cardCompEmptyBanner = findViewById(R.id.cardCompEmptyBanner);
        tvCompEmptyMessage = findViewById(R.id.tvCompEmptyMessage);

        spinnerRecordA = findViewById(R.id.spinnerRecordA);
        spinnerRecordB = findViewById(R.id.spinnerRecordB);

        tvColALocation = findViewById(R.id.tvColALocation);
        tvColADateTime = findViewById(R.id.tvColADateTime);
        tvColAApi = findViewById(R.id.tvColAApi);
        cardColABadge = findViewById(R.id.cardColABadge);
        tvColAStatus = findViewById(R.id.tvColAStatus);
        tvColAMetrics = findViewById(R.id.tvColAMetrics);

        tvColBLocation = findViewById(R.id.tvColBLocation);
        tvColBDateTime = findViewById(R.id.tvColBDateTime);
        tvColBApi = findViewById(R.id.tvColBApi);
        cardColBBadge = findViewById(R.id.cardColBBadge);
        tvColBStatus = findViewById(R.id.tvColBStatus);
        tvColBMetrics = findViewById(R.id.tvColBMetrics);

        tvDiffHeadline = findViewById(R.id.tvDiffHeadline);
        tvDiffSubtext = findViewById(R.id.tvDiffSubtext);
        tvBarLabelA = findViewById(R.id.tvBarLabelA);
        viewVisualBarA = findViewById(R.id.viewVisualBarA);
        tvBarLabelB = findViewById(R.id.tvBarLabelB);
        viewVisualBarB = findViewById(R.id.viewVisualBarB);

        tvLivePressureValue = findViewById(R.id.tvLivePressureValue);
        tvPressureCondition = findViewById(R.id.tvPressureCondition);
        tvPressureRecordCompare = findViewById(R.id.tvPressureRecordCompare);
        btnSavePressureEvent = findViewById(R.id.btnSavePressureEvent);

        btnViewHigherRiskAdvice = findViewById(R.id.btnViewHigherRiskAdvice);
        btnShareComparison = findViewById(R.id.btnShareComparison);

        tvCompListHeader = findViewById(R.id.tvCompListHeader);
        rvComparisonDeltas = findViewById(R.id.rvComparisonDeltas);
    }

    private void setupWindowInsets() {
        View root = findViewById(R.id.comparisonRoot);
        int left = root.getPaddingLeft();
        int top = root.getPaddingTop();
        int right = root.getPaddingRight();
        int bottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(
                    left + bars.left,
                    top + bars.top,
                    right + bars.right,
                    bottom + bars.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    private void setupRecyclerView() {
        rvComparisonDeltas.setLayoutManager(new LinearLayoutManager(this));
        comparisonAdapter = new ApiComparisonAdapter(deltaRows, item -> {
            int idxA = findRecordIndex(item.getFirstRecord());
            int idxB = findRecordIndex(item.getSecondRecord());
            if (idxA >= 0 && idxB >= 0) {
                suppressSpinnerCallbacks = true;
                spinnerRecordA.setSelection(idxA);
                spinnerRecordB.setSelection(idxB);
                suppressSpinnerCallbacks = false;
                selectedRecordA = orderedRecords.get(idxA);
                selectedRecordB = orderedRecords.get(idxB);
                updateSideBySideComparison();
                Toast.makeText(this,
                        "Loaded " + item.getComparisonTitle() + " above",
                        Toast.LENGTH_SHORT).show();
            }
        });
        rvComparisonDeltas.setAdapter(comparisonAdapter);
    }

    /**
     * Initializes Hardware Sensor 2: Barometer / Pressure Sensor (Sensor.TYPE_PRESSURE).
     * Gracefully displays unavailability message without crashing if absent.
     */
    private void initializeBarometerSensor() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            pressureSensor = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE);
        }

        if (pressureSensor == null) {
            tvLivePressureValue.setText("Barometer not available on this device");
            tvLivePressureValue.setTextSize(15f);
            tvPressureCondition.setText("Atmospheric Condition: Unavailable on hardware");
            tvPressureRecordCompare.setText("Saved record pressure remains visible in comparison cards.");
            btnSavePressureEvent.setEnabled(false);
            btnSavePressureEvent.setAlpha(0.55f);
        }
    }

    private void setupListeners() {
        btnComparisonBack.setOnClickListener(v -> finish());

        btnModeLocation.setOnClickListener(v -> {
            if (!compareByLocationMode) {
                compareByLocationMode = true;
                updateModeToggleVisuals();
                rebuildComparisonState(true);
            }
        });

        btnModeDate.setOnClickListener(v -> {
            if (compareByLocationMode) {
                compareByLocationMode = false;
                updateModeToggleVisuals();
                rebuildComparisonState(true);
            }
        });

        AdapterView.OnItemSelectedListener spinnerListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressSpinnerCallbacks || orderedRecords.isEmpty()) {
                    return;
                }
                int posA = spinnerRecordA.getSelectedItemPosition();
                int posB = spinnerRecordB.getSelectedItemPosition();
                if (posA >= 0 && posA < orderedRecords.size()) {
                    selectedRecordA = orderedRecords.get(posA);
                }
                if (posB >= 0 && posB < orderedRecords.size()) {
                    selectedRecordB = orderedRecords.get(posB);
                }
                updateSideBySideComparison();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };

        spinnerRecordA.setOnItemSelectedListener(spinnerListener);
        spinnerRecordB.setOnItemSelectedListener(spinnerListener);

        btnSavePressureEvent.setOnClickListener(v -> savePressureEventToFirebase());

        // Explicit Intent: Open HazeRecommendationActivity for whichever selected record has higher API
        btnViewHigherRiskAdvice.setOnClickListener(v -> openHigherRiskRecommendation());

        // Implicit Intent: Share side-by-side comparison summary
        btnShareComparison.setOnClickListener(v -> shareComparisonSummary());
    }

    private void updateModeToggleVisuals() {
        if (compareByLocationMode) {
            btnModeLocation.setBackgroundColor(ContextCompat.getColor(this, R.color.deep_teal));
            btnModeLocation.setTextColor(ContextCompat.getColor(this, R.color.surface_white));
            btnModeDate.setBackgroundColor(ContextCompat.getColor(this, R.color.surface_white));
            btnModeDate.setTextColor(ContextCompat.getColor(this, R.color.dark_text));
            tvCompListHeader.setText("Location-Based API Deltas (Tap row to inspect)");
        } else {
            btnModeDate.setBackgroundColor(ContextCompat.getColor(this, R.color.deep_teal));
            btnModeDate.setTextColor(ContextCompat.getColor(this, R.color.surface_white));
            btnModeLocation.setBackgroundColor(ContextCompat.getColor(this, R.color.surface_white));
            btnModeLocation.setTextColor(ContextCompat.getColor(this, R.color.dark_text));
            tvCompListHeader.setText("Chronological API Deltas (Tap row to inspect)");
        }
    }

    private void authenticateAndLoadMeasurements() {
        FirebaseAuthHelper.ensureSignedIn(new FirebaseAuthHelper.AuthCallback() {
            @Override
            public void onSuccess() {
                attachMeasurementsListener();
            }

            @Override
            public void onFailure(Exception exception) {
                Toast.makeText(
                        ApiComparisonActivity.this,
                        "Firebase sign-in failed: " + exception.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void attachMeasurementsListener() {
        if (measurementsListener != null) {
            FirebaseHelper.getInstance().getAllMeasurements()
                    .removeEventListener(measurementsListener);
        }

        measurementsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allFirebaseRecords.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    HazeMeasurement item = child.getValue(HazeMeasurement.class);
                    if (item != null) {
                        if (item.getRecordID() == null || item.getRecordID().trim().isEmpty()) {
                            item.setRecordID(child.getKey());
                        }
                        allFirebaseRecords.add(item);
                    }
                }
                rebuildComparisonState(false);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(
                        ApiComparisonActivity.this,
                        "Failed to load records: " + error.getMessage(),
                        Toast.LENGTH_SHORT
                ).show();
            }
        };

        FirebaseHelper.getInstance().getAllMeasurements()
                .addValueEventListener(measurementsListener);
    }

    private void rebuildComparisonState(boolean resetDefaultSelection) {
        orderedRecords.clear();
        if (compareByLocationMode) {
            orderedRecords.addAll(ReportAnalyticsHelper.sortByLocation(allFirebaseRecords));
        } else {
            orderedRecords.addAll(ReportAnalyticsHelper.sortChronologicallyAsc(allFirebaseRecords));
        }

        if (orderedRecords.isEmpty()) {
            cardCompEmptyBanner.setVisibility(View.VISIBLE);
            tvCompEmptyMessage.setText("No haze measurement records found in Firebase yet.");

            spinnerRecordA.setAdapter(null);
            spinnerRecordB.setAdapter(null);
            selectedRecordA = null;
            selectedRecordB = null;
            deltaRows.clear();
            comparisonAdapter.notifyDataSetChanged();
            updateSideBySideComparison();
            return;
        }

        if (orderedRecords.size() == 1) {
            cardCompEmptyBanner.setVisibility(View.VISIBLE);
            tvCompEmptyMessage.setText("Only 1 record is currently stored in Firebase. Add another measurement for distinct comparison.");
        } else {
            cardCompEmptyBanner.setVisibility(View.GONE);
        }

        List<String> labels = new ArrayList<>();
        for (HazeMeasurement rec : orderedRecords) {
            int api = ReportAnalyticsHelper.safeApi(rec);
            String loc = ReportAnalyticsHelper.formatFullLocation(rec);
            String dt = ReportAnalyticsHelper.formatDateTime(rec);
            if (compareByLocationMode) {
                labels.add(loc + " — API " + api + " (" + dt + ")");
            } else {
                labels.add(dt + " — " + loc + " (API " + api + ")");
            }
        }

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                labels
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        int indexA = 0;
        int indexB = orderedRecords.size() > 1 ? 1 : 0;

        if (!resetDefaultSelection && selectedRecordA != null && selectedRecordB != null) {
            int prevA = findRecordIndex(selectedRecordA);
            int prevB = findRecordIndex(selectedRecordB);
            if (prevA >= 0) {
                indexA = prevA;
            }
            if (prevB >= 0) {
                indexB = prevB;
            }
        } else if (!compareByLocationMode && orderedRecords.size() > 1) {
            // In Date mode, defaulting Record A to earliest and Record B to latest highlights overall shift clearly
            indexA = 0;
            indexB = orderedRecords.size() - 1;
        }

        suppressSpinnerCallbacks = true;
        spinnerRecordA.setAdapter(spinnerAdapter);
        spinnerRecordB.setAdapter(spinnerAdapter);
        spinnerRecordA.setSelection(indexA);
        spinnerRecordB.setSelection(indexB);
        suppressSpinnerCallbacks = false;

        selectedRecordA = orderedRecords.get(indexA);
        selectedRecordB = orderedRecords.get(indexB);

        rebuildDeltaRecyclerRows();
        updateSideBySideComparison();
    }

    private void rebuildDeltaRecyclerRows() {
        deltaRows.clear();
        for (int i = 0; i < orderedRecords.size() - 1; i++) {
            HazeMeasurement first = orderedRecords.get(i);
            HazeMeasurement second = orderedRecords.get(i + 1);

            int api1 = ReportAnalyticsHelper.safeApi(first);
            int api2 = ReportAnalyticsHelper.safeApi(second);
            String status1 = ApiClassifier.getHazeStatus(api1);
            String status2 = ApiClassifier.getHazeStatus(api2);

            String loc1 = first.getLocationName() != null ? first.getLocationName() : "Record " + (i + 1);
            String loc2 = second.getLocationName() != null ? second.getLocationName() : "Record " + (i + 2);

            String title;
            String subtitle;
            if (compareByLocationMode) {
                title = loc1 + " → " + loc2;
                subtitle = ReportAnalyticsHelper.formatDateTime(first)
                        + "  vs  " + ReportAnalyticsHelper.formatDateTime(second);
            } else {
                title = ReportAnalyticsHelper.formatDateTime(first)
                        + " → " + (second.getTime() != null ? second.getTime() : "");
                subtitle = loc1 + " → " + loc2;
            }

            String transition = "API " + api1 + " (" + status1 + ") → API " + api2 + " (" + status2 + ")";
            deltaRows.add(new ComparisonRowItem(first, second, title, subtitle, api1, api2, transition));
        }
        comparisonAdapter.notifyDataSetChanged();
    }

    private void updateSideBySideComparison() {
        if (selectedRecordA == null || selectedRecordB == null) {
            clearColumnViews();
            updatePressureComparisonLine();
            return;
        }

        bindColumn(
                selectedRecordA,
                tvColALocation,
                tvColADateTime,
                tvColAApi,
                cardColABadge,
                tvColAStatus,
                tvColAMetrics
        );
        bindColumn(
                selectedRecordB,
                tvColBLocation,
                tvColBDateTime,
                tvColBApi,
                cardColBBadge,
                tvColBStatus,
                tvColBMetrics
        );

        int apiA = ReportAnalyticsHelper.safeApi(selectedRecordA);
        int apiB = ReportAnalyticsHelper.safeApi(selectedRecordB);
        int diff = apiB - apiA;

        String statusA = ApiClassifier.getHazeStatus(apiA);
        String statusB = ApiClassifier.getHazeStatus(apiB);

        String locB = selectedRecordB.getLocationName() != null
                ? selectedRecordB.getLocationName() : "Record B";

        if (diff > 0) {
            tvDiffHeadline.setText("+" + diff + " API Higher in " + locB);
            tvDiffHeadline.setTextColor(ContextCompat.getColor(this, R.color.api_very_unhealthy));
        } else if (diff < 0) {
            tvDiffHeadline.setText(diff + " API Lower in " + locB);
            tvDiffHeadline.setTextColor(ContextCompat.getColor(this, R.color.api_good));
        } else {
            tvDiffHeadline.setText("0 API Difference (Identical Readings)");
            tvDiffHeadline.setTextColor(ContextCompat.getColor(this, R.color.deep_teal));
        }

        String pctText;
        if (apiA > 0) {
            double pct = ((double) diff / (double) apiA) * 100.0;
            pctText = String.format(Locale.US, "%s%.1f%%", diff >= 0 ? "+" : "", pct);
        } else if (apiB == 0) {
            pctText = "0.0%";
        } else {
            pctText = "N/A (Baseline 0)";
        }

        tvDiffSubtext.setText("Status Shift: " + statusA + " → " + statusB
                + "  •  Change: " + pctText);

        // Update proportional visual comparison bars (weightSum = 1000)
        int maxScale = Math.max(350, Math.max(apiA, apiB));
        float weightA = Math.max(40f, (apiA / (float) maxScale) * 1000f);
        float weightB = Math.max(40f, (apiB / (float) maxScale) * 1000f);

        String shortLocA = selectedRecordA.getLocationName() != null
                ? selectedRecordA.getLocationName() : "Record A";
        String shortLocB = selectedRecordB.getLocationName() != null
                ? selectedRecordB.getLocationName() : "Record B";

        tvBarLabelA.setText("A (" + shortLocA + "): API " + apiA + " • " + statusA);
        tvBarLabelB.setText("B (" + shortLocB + "): API " + apiB + " • " + statusB);

        applyBarWeightAndColor(viewVisualBarA, weightA, apiA);
        applyBarWeightAndColor(viewVisualBarB, weightB, apiB);

        updatePressureComparisonLine();
    }

    private void applyBarWeightAndColor(View barView, float weight, int api) {
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) barView.getLayoutParams();
        params.weight = weight;
        barView.setLayoutParams(params);
        barView.setBackgroundColor(ContextCompat.getColor(this, ApiClassifier.getStatusColor(api)));
    }

    private void bindColumn(
            HazeMeasurement record,
            TextView tvLoc,
            TextView tvDt,
            TextView tvApi,
            MaterialCardView cardBadge,
            TextView tvStatus,
            TextView tvMetrics) {

        int api = ReportAnalyticsHelper.safeApi(record);
        String status = (record.getHazeStatus() != null && !record.getHazeStatus().trim().isEmpty())
                ? record.getHazeStatus()
                : ApiClassifier.getHazeStatus(api);

        tvLoc.setText(ReportAnalyticsHelper.formatFullLocation(record));
        tvDt.setText(ReportAnalyticsHelper.formatDateTime(record));
        tvApi.setText(String.valueOf(api));
        tvStatus.setText(status);

        cardBadge.setCardBackgroundColor(
                ContextCompat.getColor(this, ApiClassifier.getStatusColor(api)));
        tvStatus.setTextColor(
                ContextCompat.getColor(this, ReportAnalyticsHelper.getBadgeTextColorRes(api)));

        String metrics = "PM2.5: "
                + ReportAnalyticsHelper.formatOptionalMetric(record.getPm25(), "%.1f", "µg/m³")
                + "\nPM10: "
                + ReportAnalyticsHelper.formatOptionalMetric(record.getPm10(), "%.1f", "µg/m³")
                + "\nTemp: "
                + ReportAnalyticsHelper.formatOptionalMetric(record.getTemperatureC(), "%.1f", "°C")
                + "\nHumidity: "
                + ReportAnalyticsHelper.formatOptionalMetric(record.getHumidityPercent(), "%.0f", "%")
                + "\nPressure: "
                + ReportAnalyticsHelper.formatOptionalMetric(record.getAtmosphericPressureHpa(), "%.1f", "hPa")
                + "\nLight: "
                + ReportAnalyticsHelper.formatOptionalMetric(record.getAmbientLightLux(), "%.0f", "lx");
        tvMetrics.setText(metrics);
    }

    private void clearColumnViews() {
        tvColALocation.setText("--");
        tvColADateTime.setText("--");
        tvColAApi.setText("--");
        tvColAStatus.setText("--");
        cardColABadge.setCardBackgroundColor(ContextCompat.getColor(this, R.color.api_invalid));
        tvColAMetrics.setText("PM2.5: N/A\nPM10: N/A\nTemp: N/A\nHumidity: N/A\nPressure: N/A\nLight: N/A");

        tvColBLocation.setText("--");
        tvColBDateTime.setText("--");
        tvColBApi.setText("--");
        tvColBStatus.setText("--");
        cardColBBadge.setCardBackgroundColor(ContextCompat.getColor(this, R.color.api_invalid));
        tvColBMetrics.setText("PM2.5: N/A\nPM10: N/A\nTemp: N/A\nHumidity: N/A\nPressure: N/A\nLight: N/A");

        tvDiffHeadline.setText("No records selected");
        tvDiffSubtext.setText("Load or add records to view comparison.");
        tvBarLabelA.setText("Record A: --");
        tvBarLabelB.setText("Record B: --");
    }

    private void updatePressureComparisonLine() {
        if (currentPressureHpa == null) {
            return;
        }
        HazeMeasurement refRecord = selectedRecordB != null ? selectedRecordB : selectedRecordA;
        if (refRecord == null || refRecord.getAtmosphericPressureHpa() == null) {
            tvPressureRecordCompare.setText(
                    "Selected record has no saved pressure reading (N/A) for delta comparison.");
            return;
        }

        double savedHpa = refRecord.getAtmosphericPressureHpa();
        double deltaHpa = currentPressureHpa - savedHpa;
        String loc = refRecord.getLocationName() != null ? refRecord.getLocationName() : "selected record";
        tvPressureRecordCompare.setText(String.format(
                Locale.US,
                "Live vs %s saved (%.1f hPa): %s%.1f hPa",
                loc,
                savedHpa,
                deltaHpa >= 0 ? "+" : "",
                deltaHpa
        ));
    }

    private void savePressureEventToFirebase() {
        if (pressureSensor == null) {
            Toast.makeText(this,
                    "Barometer is not available on this device.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (currentPressureHpa == null) {
            Toast.makeText(this,
                    "Waiting for an initial pressure reading from the barometer.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        double roundedHpa = Math.round(currentPressureHpa * 10.0) / 10.0;
        String condition = ReportAnalyticsHelper.getPressureConditionLabel(currentPressureHpa);
        String description = "Atmospheric pressure logged from API Comparison ("
                + condition + "; supplementary environmental context only)";

        FirebaseHelper.getInstance()
                .addSensorEvent("Barometer (TYPE_PRESSURE)", description, roundedHpa)
                .addOnSuccessListener(unused -> Toast.makeText(
                        ApiComparisonActivity.this,
                        "Saved " + roundedHpa + " hPa to Firebase SensorEvents.",
                        Toast.LENGTH_SHORT
                ).show())
                .addOnFailureListener(e -> Toast.makeText(
                        ApiComparisonActivity.this,
                        "Failed to save pressure event: " + e.getMessage(),
                        Toast.LENGTH_SHORT
                ).show());
    }

    private void openHigherRiskRecommendation() {
        if (selectedRecordA == null && selectedRecordB == null) {
            Intent intent = new Intent(this, HazeRecommendationActivity.class);
            startActivity(intent);
            return;
        }

        HazeMeasurement higherRisk;
        if (selectedRecordA == null) {
            higherRisk = selectedRecordB;
        } else if (selectedRecordB == null) {
            higherRisk = selectedRecordA;
        } else {
            int apiA = ReportAnalyticsHelper.safeApi(selectedRecordA);
            int apiB = ReportAnalyticsHelper.safeApi(selectedRecordB);
            higherRisk = (apiB >= apiA) ? selectedRecordB : selectedRecordA;
        }

        Intent intent = new Intent(this, HazeRecommendationActivity.class);
        intent.putExtra(HazeRecommendationActivity.EXTRA_RECORD_ID, higherRisk.getRecordID());
        intent.putExtra(HazeRecommendationActivity.EXTRA_API_READING,
                ReportAnalyticsHelper.safeApi(higherRisk));
        intent.putExtra(HazeRecommendationActivity.EXTRA_LOCATION_NAME, higherRisk.getLocationName());
        intent.putExtra(HazeRecommendationActivity.EXTRA_STATE, higherRisk.getState());
        intent.putExtra(HazeRecommendationActivity.EXTRA_DATE, higherRisk.getDate());
        intent.putExtra(HazeRecommendationActivity.EXTRA_TIME, higherRisk.getTime());
        if (currentPressureHpa != null) {
            intent.putExtra(HazeRecommendationActivity.EXTRA_PRESSURE_HPA,
                    (double) currentPressureHpa);
        } else if (higherRisk.getAtmosphericPressureHpa() != null) {
            intent.putExtra(HazeRecommendationActivity.EXTRA_PRESSURE_HPA,
                    higherRisk.getAtmosphericPressureHpa());
        }
        startActivity(intent);
    }

    private void shareComparisonSummary() {
        if (selectedRecordA == null || selectedRecordB == null) {
            Toast.makeText(this, "No records available to share.", Toast.LENGTH_SHORT).show();
            return;
        }

        int apiA = ReportAnalyticsHelper.safeApi(selectedRecordA);
        int apiB = ReportAnalyticsHelper.safeApi(selectedRecordB);
        int diff = apiB - apiA;

        StringBuilder sb = new StringBuilder();
        sb.append("=== HAZE API COMPARISON REPORT ===\n");
        sb.append("Comparison Mode: ")
                .append(compareByLocationMode ? "By Location" : "By Date")
                .append("\n\n");

        sb.append("Record A: ").append(ReportAnalyticsHelper.formatFullLocation(selectedRecordA)).append("\n");
        sb.append("  Date/Time: ").append(ReportAnalyticsHelper.formatDateTime(selectedRecordA)).append("\n");
        sb.append("  API: ").append(apiA).append(" (").append(ApiClassifier.getHazeStatus(apiA)).append(")\n");
        sb.append("  PM2.5 / PM10: ")
                .append(ReportAnalyticsHelper.formatOptionalMetric(selectedRecordA.getPm25(), "%.1f", "µg/m³"))
                .append(" / ")
                .append(ReportAnalyticsHelper.formatOptionalMetric(selectedRecordA.getPm10(), "%.1f", "µg/m³"))
                .append("\n\n");

        sb.append("Record B: ").append(ReportAnalyticsHelper.formatFullLocation(selectedRecordB)).append("\n");
        sb.append("  Date/Time: ").append(ReportAnalyticsHelper.formatDateTime(selectedRecordB)).append("\n");
        sb.append("  API: ").append(apiB).append(" (").append(ApiClassifier.getHazeStatus(apiB)).append(")\n");
        sb.append("  PM2.5 / PM10: ")
                .append(ReportAnalyticsHelper.formatOptionalMetric(selectedRecordB.getPm25(), "%.1f", "µg/m³"))
                .append(" / ")
                .append(ReportAnalyticsHelper.formatOptionalMetric(selectedRecordB.getPm10(), "%.1f", "µg/m³"))
                .append("\n\n");

        sb.append("API Difference (B vs A): ")
                .append(diff >= 0 ? "+" : "").append(diff).append(" API\n");
        sb.append("Status Shift: ")
                .append(ApiClassifier.getHazeStatus(apiA))
                .append(" -> ")
                .append(ApiClassifier.getHazeStatus(apiB)).append("\n");

        int maxApi = Math.max(apiA, apiB);
        sb.append("Higher-Risk DOE Advice: ")
                .append(ReportAnalyticsHelper.getOfficialDoeGuidance(maxApi)).append("\n\n");

        sb.append("Supplementary Environmental Context:\n");
        if (currentPressureHpa != null) {
            sb.append(String.format(Locale.US, "Live Barometer: %.1f hPa (%s)\n",
                    currentPressureHpa,
                    ReportAnalyticsHelper.getPressureConditionLabel(currentPressureHpa)));
        } else {
            sb.append("Live Barometer: Not available on this device\n");
        }
        sb.append("(Atmospheric pressure does not directly measure API, PM2.5, or PM10.)");

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Haze API Comparison Report");
        shareIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(shareIntent, "Share API Comparison via"));
    }

    private int findRecordIndex(HazeMeasurement target) {
        if (target == null) {
            return -1;
        }
        String targetId = target.getRecordID();
        for (int i = 0; i < orderedRecords.size(); i++) {
            HazeMeasurement item = orderedRecords.get(i);
            if (targetId != null && targetId.equals(item.getRecordID())) {
                return i;
            }
            if (item == target) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null && pressureSensor != null) {
            sensorManager.registerListener(
                    this,
                    pressureSensor,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
        }
    }

    @Override
    protected void onPause() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (measurementsListener != null) {
            FirebaseHelper.getInstance().getAllMeasurements()
                    .removeEventListener(measurementsListener);
        }
        super.onDestroy();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_PRESSURE && event.values.length > 0) {
            currentPressureHpa = event.values[0];
            tvLivePressureValue.setText(String.format(Locale.US, "%.1f hPa", currentPressureHpa));
            tvPressureCondition.setText("Condition: "
                    + ReportAnalyticsHelper.getPressureConditionLabel(currentPressureHpa));
            updatePressureComparisonLine();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No extra action needed for barometer accuracy changes
    }
}
