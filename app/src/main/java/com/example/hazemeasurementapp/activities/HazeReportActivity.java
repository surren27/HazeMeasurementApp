package com.example.hazemeasurementapp.activities;

import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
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
import com.example.hazemeasurementapp.adapters.HazeReportAdapter;
import com.example.hazemeasurementapp.database.FirebaseAuthHelper;
import com.example.hazemeasurementapp.database.FirebaseHelper;
import com.example.hazemeasurementapp.models.HazeMeasurement;
import com.example.hazemeasurementapp.utils.ApiClassifier;
import com.example.hazemeasurementapp.utils.ReportAnalyticsHelper;
import com.example.hazemeasurementapp.views.ApiChartView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * HazeReportActivity — Haze Reports & Analytics Dashboard
 *
 * Responsibilities:
 * 1. Authenticates via FirebaseAuthHelper and loads all HazeMeasurement records via FirebaseHelper.
 * 2. Computes summary analytics (Total, Average API, Highest API, Lowest API, and Trend Indicator).
 * 3. Renders a custom Canvas bar/trend chart (ApiChartView) color-coded by Malaysian DOE API category.
 * 4. Integrates Hardware Sensor 1: Ambient Light Sensor (Sensor.TYPE_LIGHT) as Supplementary
 *    Environmental Context with proper lifecycle cleanup and Firebase SensorEvents logging.
 * 5. Displays historical records in a RecyclerView (HazeReportAdapter); tapping opens recommendations.
 * 6. Launches ApiComparisonActivity & HazeRecommendationActivity via Explicit Intents,
 *    and shares a structured plain-text summary report via Implicit Intent (ACTION_SEND).
 */
public class HazeReportActivity extends AppCompatActivity implements SensorEventListener {

    private View btnReportBack;
    private MaterialCardView cardEmptyStateBanner;

    private TextView tvTotalRecords;
    private TextView tvAverageApi;
    private TextView tvAverageStatus;
    private TextView tvHighestApi;
    private TextView tvHighestLocation;
    private TextView tvLowestApi;
    private TextView tvLowestLocation;
    private TextView tvTrendIndicator;

    private ApiChartView apiChartView;

    // Sensor 1: Ambient Light Sensor (TYPE_LIGHT)
    private TextView tvLightLuxValue;
    private TextView tvLightContextLabel;
    private MaterialButton btnLogLightContext;
    private SensorManager sensorManager;
    private Sensor ambientLightSensor;
    private Float currentLuxReading = null;

    private MaterialButton btnOpenComparison;
    private MaterialButton btnOpenRecommendations;
    private MaterialButton btnShareReport;

    private TextView tvRecordListCount;
    private RecyclerView rvHazeReportList;
    private HazeReportAdapter reportAdapter;

    private final List<HazeMeasurement> rawRecords = new ArrayList<>();
    private final List<HazeMeasurement> displayRecordsDesc = new ArrayList<>();
    private ValueEventListener measurementsListener;

    // Cached summary values for sharing & navigation
    private double cachedAverageApi = 0.0;
    private HazeMeasurement cachedHighestRecord = null;
    private HazeMeasurement cachedLowestRecord = null;
    private HazeMeasurement cachedLatestRecord = null;
    private String cachedTrendText = "No trend available";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_haze_report);

        initializeViews();
        setupWindowInsets();
        setupRecyclerView();
        initializeAmbientLightSensor();
        setupClickListeners();
        BottomNavigationHelper.setup(this, BottomNavigationHelper.Screen.REPORTS,
                this::authenticateAndLoadMeasurements);
        authenticateAndLoadMeasurements();
    }

    private void initializeViews() {
        btnReportBack = findViewById(R.id.btnReportBack);
        cardEmptyStateBanner = findViewById(R.id.cardEmptyStateBanner);

        tvTotalRecords = findViewById(R.id.tvTotalRecords);
        tvAverageApi = findViewById(R.id.tvAverageApi);
        tvAverageStatus = findViewById(R.id.tvAverageStatus);
        tvHighestApi = findViewById(R.id.tvHighestApi);
        tvHighestLocation = findViewById(R.id.tvHighestLocation);
        tvLowestApi = findViewById(R.id.tvLowestApi);
        tvLowestLocation = findViewById(R.id.tvLowestLocation);
        tvTrendIndicator = findViewById(R.id.tvTrendIndicator);

        apiChartView = findViewById(R.id.apiChartView);

        tvLightLuxValue = findViewById(R.id.tvLightLuxValue);
        tvLightContextLabel = findViewById(R.id.tvLightContextLabel);
        btnLogLightContext = findViewById(R.id.btnLogLightContext);

        btnOpenComparison = findViewById(R.id.btnOpenComparison);
        btnOpenRecommendations = findViewById(R.id.btnOpenRecommendations);
        btnShareReport = findViewById(R.id.btnShareReport);

        tvRecordListCount = findViewById(R.id.tvRecordListCount);
        rvHazeReportList = findViewById(R.id.rvHazeReportList);
    }

    private void setupWindowInsets() {
        View scrollView = findViewById(R.id.reportScrollView);
        int left = scrollView.getPaddingLeft();
        int top = scrollView.getPaddingTop();
        int right = scrollView.getPaddingRight();
        int bottom = scrollView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(scrollView, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(scrollView);
    }

    private void setupRecyclerView() {
        rvHazeReportList.setLayoutManager(new LinearLayoutManager(this));
        reportAdapter = new HazeReportAdapter(displayRecordsDesc, this::openRecommendationForRecord);
        rvHazeReportList.setAdapter(reportAdapter);
    }

    /**
     * Initializes Hardware Sensor 1: Ambient Light Sensor (Sensor.TYPE_LIGHT).
     * Gracefully handles emulators/devices that lack an ambient light sensor.
     */
    private void initializeAmbientLightSensor() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            ambientLightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
        }

        if (ambientLightSensor == null) {
            tvLightLuxValue.setText("Ambient Light Sensor not available on this device");
            tvLightLuxValue.setTextSize(15f);
            tvLightContextLabel.setText("Daylight / Visibility Context: Unavailable on hardware");
            btnLogLightContext.setEnabled(false);
            btnLogLightContext.setAlpha(0.55f);
        }
    }

    private void setupClickListeners() {
        btnReportBack.setOnClickListener(v -> BottomNavigationHelper.openHome(this));

        // Log Ambient Light sensor context to Firebase SensorEvents
        btnLogLightContext.setOnClickListener(v -> logAmbientLightToFirebase());

        // Explicit Intent 1: Open ApiComparisonActivity
        btnOpenComparison.setOnClickListener(v -> {
            Intent intent = new Intent(HazeReportActivity.this, ApiComparisonActivity.class);
            startActivity(intent);
        });

        // Explicit Intent 2: Open HazeRecommendationActivity with latest record & sensor context
        btnOpenRecommendations.setOnClickListener(v -> {
            if (cachedLatestRecord != null) {
                openRecommendationForRecord(cachedLatestRecord);
            } else {
                Intent intent = new Intent(HazeReportActivity.this, HazeRecommendationActivity.class);
                if (currentLuxReading != null) {
                    intent.putExtra(HazeRecommendationActivity.EXTRA_AMBIENT_LIGHT_LUX,
                            (double) currentLuxReading);
                }
                startActivity(intent);
            }
        });

        // Implicit Intent: Share full haze report as plain text
        btnShareReport.setOnClickListener(v -> shareHazeSummaryReport());
    }

    private void openRecommendationForRecord(HazeMeasurement record) {
        Intent intent = new Intent(HazeReportActivity.this, HazeRecommendationActivity.class);
        if (record != null) {
            intent.putExtra(HazeRecommendationActivity.EXTRA_RECORD_ID, record.getRecordID());
            intent.putExtra(HazeRecommendationActivity.EXTRA_API_READING,
                    ReportAnalyticsHelper.safeApi(record));
            intent.putExtra(HazeRecommendationActivity.EXTRA_LOCATION_NAME, record.getLocationName());
            intent.putExtra(HazeRecommendationActivity.EXTRA_STATE, record.getState());
            intent.putExtra(HazeRecommendationActivity.EXTRA_DATE, record.getDate());
            intent.putExtra(HazeRecommendationActivity.EXTRA_TIME, record.getTime());
            if (record.getAtmosphericPressureHpa() != null) {
                intent.putExtra(HazeRecommendationActivity.EXTRA_PRESSURE_HPA,
                        record.getAtmosphericPressureHpa());
            }
        }
        if (currentLuxReading != null) {
            intent.putExtra(HazeRecommendationActivity.EXTRA_AMBIENT_LIGHT_LUX,
                    (double) currentLuxReading);
        }
        startActivity(intent);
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
                        HazeReportActivity.this,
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
                rawRecords.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    HazeMeasurement record = child.getValue(HazeMeasurement.class);
                    if (record != null) {
                        if (record.getRecordID() == null || record.getRecordID().trim().isEmpty()) {
                            record.setRecordID(child.getKey());
                        }
                        rawRecords.add(record);
                    }
                }
                refreshReportDashboard();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(
                        HazeReportActivity.this,
                        "Unable to load haze measurements: " + error.getMessage(),
                        Toast.LENGTH_SHORT
                ).show();
            }
        };

        FirebaseHelper.getInstance().getAllMeasurements()
                .addValueEventListener(measurementsListener);
    }

    private void refreshReportDashboard() {
        if (rawRecords.isEmpty()) {
            cardEmptyStateBanner.setVisibility(View.VISIBLE);
            tvTotalRecords.setText("0");
            tvAverageApi.setText("--");
            tvAverageStatus.setText("No records yet");
            tvHighestApi.setText("--");
            tvHighestLocation.setText("No record");
            tvLowestApi.setText("--");
            tvLowestLocation.setText("No record");
            tvTrendIndicator.setText("No measurements available yet");
            tvTrendIndicator.setTextColor(ContextCompat.getColor(this, R.color.deep_teal));

            cachedAverageApi = 0.0;
            cachedHighestRecord = null;
            cachedLowestRecord = null;
            cachedLatestRecord = null;
            cachedTrendText = "No measurements available";

            apiChartView.setRecords(new ArrayList<>());
            displayRecordsDesc.clear();
            reportAdapter.notifyDataSetChanged();
            tvRecordListCount.setText("0 items");
            return;
        }

        cardEmptyStateBanner.setVisibility(View.GONE);

        List<HazeMeasurement> ascList = ReportAnalyticsHelper.sortChronologicallyAsc(rawRecords);
        List<HazeMeasurement> descList = ReportAnalyticsHelper.sortChronologicallyDesc(rawRecords);

        int count = ascList.size();
        long sumApi = 0;
        HazeMeasurement highest = null;
        HazeMeasurement lowest = null;

        for (HazeMeasurement item : ascList) {
            int api = ReportAnalyticsHelper.safeApi(item);
            sumApi += api;
            if (highest == null || api > ReportAnalyticsHelper.safeApi(highest)) {
                highest = item;
            }
            if (lowest == null || api < ReportAnalyticsHelper.safeApi(lowest)) {
                lowest = item;
            }
        }

        cachedAverageApi = (double) sumApi / count;
        int roundedAvg = (int) Math.round(cachedAverageApi);
        cachedHighestRecord = highest;
        cachedLowestRecord = lowest;
        cachedLatestRecord = ascList.get(ascList.size() - 1);
        cachedTrendText = ReportAnalyticsHelper.calculateTrendLabel(ascList);

        tvTotalRecords.setText(String.valueOf(count));
        tvAverageApi.setText(String.format(Locale.US, "%.1f", cachedAverageApi));
        tvAverageStatus.setText("Avg Tier: " + ApiClassifier.getHazeStatus(roundedAvg));

        if (highest != null) {
            int highApi = ReportAnalyticsHelper.safeApi(highest);
            tvHighestApi.setText(highApi + " (" + ApiClassifier.getHazeStatus(highApi) + ")");
            tvHighestLocation.setText(ReportAnalyticsHelper.formatFullLocation(highest));
        }

        if (lowest != null) {
            int lowApi = ReportAnalyticsHelper.safeApi(lowest);
            tvLowestApi.setText(lowApi + " (" + ApiClassifier.getHazeStatus(lowApi) + ")");
            tvLowestLocation.setText(ReportAnalyticsHelper.formatFullLocation(lowest));
        }

        tvTrendIndicator.setText(cachedTrendText);
        if (cachedTrendText.startsWith("Improving")) {
            tvTrendIndicator.setTextColor(ContextCompat.getColor(this, R.color.api_good));
        } else if (cachedTrendText.startsWith("Worsening")) {
            tvTrendIndicator.setTextColor(ContextCompat.getColor(this, R.color.api_very_unhealthy));
        } else {
            tvTrendIndicator.setTextColor(ContextCompat.getColor(this, R.color.deep_teal));
        }

        apiChartView.setRecords(ascList);

        displayRecordsDesc.clear();
        displayRecordsDesc.addAll(descList);
        reportAdapter.notifyDataSetChanged();
        tvRecordListCount.setText(count + (count == 1 ? " item" : " items"));
    }

    private void logAmbientLightToFirebase() {
        if (ambientLightSensor == null) {
            Toast.makeText(this,
                    "Ambient Light Sensor is not available on this device.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (currentLuxReading == null) {
            Toast.makeText(this,
                    "Waiting for an initial lux reading from the sensor.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        double roundedLux = Math.round(currentLuxReading * 10.0) / 10.0;
        String contextLabel = ReportAnalyticsHelper.getAmbientLightContextLabel(currentLuxReading);
        String description = "Ambient light context logged from Haze Report ("
                + contextLabel + "; supplementary environmental context only)";

        FirebaseHelper.getInstance()
                .addSensorEvent("Ambient Light (TYPE_LIGHT)", description, roundedLux)
                .addOnSuccessListener(unused -> Toast.makeText(
                        HazeReportActivity.this,
                        "Logged " + roundedLux + " lx to Firebase SensorEvents.",
                        Toast.LENGTH_SHORT
                ).show())
                .addOnFailureListener(e -> Toast.makeText(
                        HazeReportActivity.this,
                        "Failed to log sensor event: " + e.getMessage(),
                        Toast.LENGTH_SHORT
                ).show());
    }

    private void shareHazeSummaryReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== HAZE MEASUREMENT SUMMARY REPORT ===\n");

        if (rawRecords.isEmpty()) {
            sb.append("Database Status: No haze measurement records logged yet.\n");
        } else {
            sb.append("Total Records Analysed: ").append(rawRecords.size()).append("\n");
            sb.append(String.format(Locale.US, "Average API: %.1f (%s)\n",
                    cachedAverageApi,
                    ApiClassifier.getHazeStatus((int) Math.round(cachedAverageApi))));

            if (cachedHighestRecord != null) {
                sb.append("Highest API: ")
                        .append(ReportAnalyticsHelper.safeApi(cachedHighestRecord))
                        .append(" at ")
                        .append(ReportAnalyticsHelper.formatFullLocation(cachedHighestRecord))
                        .append("\n");
            }
            if (cachedLowestRecord != null) {
                sb.append("Lowest API: ")
                        .append(ReportAnalyticsHelper.safeApi(cachedLowestRecord))
                        .append(" at ")
                        .append(ReportAnalyticsHelper.formatFullLocation(cachedLowestRecord))
                        .append("\n");
            }
            sb.append("Overall Trend: ").append(cachedTrendText).append("\n\n");

            if (cachedLatestRecord != null) {
                int latestApi = ReportAnalyticsHelper.safeApi(cachedLatestRecord);
                sb.append("--- LATEST RECORD ---\n");
                sb.append("Location: ")
                        .append(ReportAnalyticsHelper.formatFullLocation(cachedLatestRecord))
                        .append("\n");
                sb.append("Date/Time: ")
                        .append(ReportAnalyticsHelper.formatDateTime(cachedLatestRecord))
                        .append("\n");
                sb.append("API Reading: ").append(latestApi)
                        .append(" (").append(ApiClassifier.getHazeStatus(latestApi)).append(")\n");
                sb.append("DOE Health Guidance: ")
                        .append(ReportAnalyticsHelper.getOfficialDoeGuidance(latestApi))
                        .append("\n");
                if (cachedLatestRecord.getAtmosphericPressureHpa() != null) {
                    sb.append(String.format(Locale.US, "Recorded Pressure: %.1f hPa\n",
                            cachedLatestRecord.getAtmosphericPressureHpa()));
                }
            }
        }

        sb.append("\n--- SUPPLEMENTARY ENVIRONMENTAL CONTEXT ---\n");
        if (currentLuxReading != null) {
            sb.append(String.format(Locale.US, "Live Ambient Light: %.1f lx (%s)\n",
                    currentLuxReading,
                    ReportAnalyticsHelper.getAmbientLightContextLabel(currentLuxReading)));
        } else if (ambientLightSensor == null) {
            sb.append("Live Ambient Light: Sensor not available on this device\n");
        } else {
            sb.append("Live Ambient Light: Awaiting sensor readout\n");
        }
        sb.append("(Note: Ambient light and pressure are supplementary environmental context "
                + "and do not measure API, PM2.5, or PM10 directly.)");

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Haze Analytics & Summary Report");
        shareIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(shareIntent, "Share Haze Report via"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null && ambientLightSensor != null) {
            sensorManager.registerListener(
                    this,
                    ambientLightSensor,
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
        if (event.sensor.getType() == Sensor.TYPE_LIGHT && event.values.length > 0) {
            currentLuxReading = event.values[0];
            String contextLabel = ReportAnalyticsHelper.getAmbientLightContextLabel(currentLuxReading);
            tvLightLuxValue.setText(String.format(Locale.US, "%.1f lx", currentLuxReading));
            tvLightContextLabel.setText("Daylight / Visibility Context: " + contextLabel);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No extra action needed for ambient light accuracy updates
    }
}
