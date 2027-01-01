package com.example.hazemeasurementapp.activities;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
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
import com.example.hazemeasurementapp.adapters.RecommendationGuideAdapter;
import com.example.hazemeasurementapp.database.FirebaseAuthHelper;
import com.example.hazemeasurementapp.database.FirebaseHelper;
import com.example.hazemeasurementapp.models.HazeMeasurement;
import com.example.hazemeasurementapp.utils.ApiClassifier;
import com.example.hazemeasurementapp.utils.ReportAnalyticsHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * HazeRecommendationActivity — Malaysian DOE Health Recommendations & Environmental Context
 *
 * Responsibilities:
 * 1. Displays Malaysian DOE Haze Status and official health recommendation using ApiClassifier
 *    for the active API reading passed via Explicit Intent extras (or automatically fetches the
 *    latest measurement from Firebase if launched directly without extras).
 * 2. Renders a tailored 4-point practical health action checklist.
 * 3. Displays all 5 official Malaysian DOE API categories in a RecyclerView
 *    (RecommendationGuideAdapter), highlighting the active category.
 * 4. Integrates both hardware environmental sensors side-by-side (Ambient Light TYPE_LIGHT +
 *    Barometer TYPE_PRESSURE) as Supplementary Environmental Context, with lifecycle cleanup
 *    and a "Save Environmental Snapshot" button writing to Firebase SensorEvents.
 * 5. Supports two Implicit Intents: Share Health Advisory (ACTION_SEND) and Check Official
 *    DOE APIMS website (ACTION_VIEW -> https://apims.doe.gov.my).
 */
public class HazeRecommendationActivity extends AppCompatActivity implements SensorEventListener {

    public static final String EXTRA_RECORD_ID = "extra_record_id";
    public static final String EXTRA_API_READING = "extra_api_reading";
    public static final String EXTRA_LOCATION_NAME = "extra_location_name";
    public static final String EXTRA_STATE = "extra_state";
    public static final String EXTRA_DATE = "extra_date";
    public static final String EXTRA_TIME = "extra_time";
    public static final String EXTRA_AMBIENT_LIGHT_LUX = "extra_ambient_light_lux";
    public static final String EXTRA_PRESSURE_HPA = "extra_pressure_hpa";

    private static final String DOE_APIMS_URL = "https://apims.doe.gov.my";

    private View btnRecBack;
    private TextView tvRecLocation;
    private TextView tvRecDateTime;
    private TextView tvRecApiValue;
    private MaterialCardView cardRecStatusBadge;
    private TextView tvRecStatusName;
    private TextView tvRecOfficialGuidance;
    private TextView tvRecClassifierDetail;

    private TextView tvChecklist1;
    private TextView tvChecklist2;
    private TextView tvChecklist3;
    private TextView tvChecklist4;

    // Dual Hardware Sensors (TYPE_LIGHT + TYPE_PRESSURE)
    private TextView tvDualLightValue;
    private TextView tvDualLightContext;
    private TextView tvDualPressureValue;
    private TextView tvDualPressureContext;
    private MaterialButton btnSaveEnvSnapshot;

    private SensorManager sensorManager;
    private Sensor lightSensor;
    private Sensor pressureSensor;
    private Float liveLuxReading = null;
    private Float livePressureHpa = null;

    private MaterialButton btnShareAdvisory;
    private MaterialButton btnCheckDoeApims;

    private RecyclerView rvDoeCategoryGuide;
    private RecommendationGuideAdapter guideAdapter;

    // Active reading metadata
    private int activeApiReading = -1;
    private String activeLocationLabel = "Unknown Location";
    private String activeDateTimeLabel = "Latest Reading";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_haze_recommendation);

        initializeViews();
        setupWindowInsets();
        setupDoeGuideRecyclerView();
        initializeDualSensors();
        setupClickListeners();
        BottomNavigationHelper.setup(
                this,
                BottomNavigationHelper.Screen.REPORTS,
                () -> BottomNavigationHelper.openScreen(
                        this, BottomNavigationHelper.Screen.REPORTS)
        );
        resolveIncomingIntentOrFetchLatest();
    }

    private void initializeViews() {
        btnRecBack = findViewById(R.id.btnRecBack);
        tvRecLocation = findViewById(R.id.tvRecLocation);
        tvRecDateTime = findViewById(R.id.tvRecDateTime);
        tvRecApiValue = findViewById(R.id.tvRecApiValue);
        cardRecStatusBadge = findViewById(R.id.cardRecStatusBadge);
        tvRecStatusName = findViewById(R.id.tvRecStatusName);
        tvRecOfficialGuidance = findViewById(R.id.tvRecOfficialGuidance);
        tvRecClassifierDetail = findViewById(R.id.tvRecClassifierDetail);

        tvChecklist1 = findViewById(R.id.tvChecklist1);
        tvChecklist2 = findViewById(R.id.tvChecklist2);
        tvChecklist3 = findViewById(R.id.tvChecklist3);
        tvChecklist4 = findViewById(R.id.tvChecklist4);

        tvDualLightValue = findViewById(R.id.tvDualLightValue);
        tvDualLightContext = findViewById(R.id.tvDualLightContext);
        tvDualPressureValue = findViewById(R.id.tvDualPressureValue);
        tvDualPressureContext = findViewById(R.id.tvDualPressureContext);
        btnSaveEnvSnapshot = findViewById(R.id.btnSaveEnvSnapshot);

        btnShareAdvisory = findViewById(R.id.btnShareAdvisory);
        btnCheckDoeApims = findViewById(R.id.btnCheckDoeApims);

        rvDoeCategoryGuide = findViewById(R.id.rvDoeCategoryGuide);
    }

    private void setupWindowInsets() {
        View root = findViewById(R.id.recommendationRoot);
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

    private void setupDoeGuideRecyclerView() {
        rvDoeCategoryGuide.setLayoutManager(new LinearLayoutManager(this));
        guideAdapter = new RecommendationGuideAdapter(ReportAnalyticsHelper.getAllDoeCategories());
        rvDoeCategoryGuide.setAdapter(guideAdapter);
    }

    /**
     * Initializes both hardware environmental sensors side-by-side:
     * - Sensor.TYPE_LIGHT (Ambient Light in lx)
     * - Sensor.TYPE_PRESSURE (Barometer in hPa)
     */
    private void initializeDualSensors() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
            pressureSensor = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE);
        }

        if (lightSensor == null) {
            tvDualLightValue.setText("Ambient Light Sensor not available on this device");
            tvDualLightValue.setTextSize(12f);
            tvDualLightContext.setText("Hardware unavailable");
        }

        if (pressureSensor == null) {
            tvDualPressureValue.setText("Barometer not available on this device");
            tvDualPressureValue.setTextSize(12f);
            tvDualPressureContext.setText("Hardware unavailable");
        }

        if (lightSensor == null && pressureSensor == null) {
            btnSaveEnvSnapshot.setEnabled(false);
            btnSaveEnvSnapshot.setAlpha(0.55f);
        }
    }

    private void setupClickListeners() {
        btnRecBack.setOnClickListener(v -> finish());

        btnSaveEnvSnapshot.setOnClickListener(v -> saveEnvironmentalSnapshot());

        // Implicit Intent 1: Share Health Advisory via ACTION_SEND
        btnShareAdvisory.setOnClickListener(v -> shareHealthAdvisory());

        // Implicit Intent 2: Open Official Malaysian DOE APIMS via ACTION_VIEW
        btnCheckDoeApims.setOnClickListener(v -> openOfficialDoeApims());
    }

    private void resolveIncomingIntentOrFetchLatest() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra(EXTRA_API_READING)) {
            int api = intent.getIntExtra(EXTRA_API_READING, 0);
            String city = intent.getStringExtra(EXTRA_LOCATION_NAME);
            String state = intent.getStringExtra(EXTRA_STATE);
            String date = intent.getStringExtra(EXTRA_DATE);
            String time = intent.getStringExtra(EXTRA_TIME);

            HazeMeasurement temp = new HazeMeasurement();
            temp.setLocationName(city);
            temp.setState(state);
            temp.setDate(date);
            temp.setTime(time);
            temp.setApiReading(api);

            displayRecommendationForMeasurement(temp);
            return;
        }

        // Fallback when opened without Intent extras: automatically fetch latest record from Firebase
        FirebaseAuthHelper.ensureSignedIn(new FirebaseAuthHelper.AuthCallback() {
            @Override
            public void onSuccess() {
                fetchLatestMeasurementFromFirebase();
            }

            @Override
            public void onFailure(Exception exception) {
                displayNoDataState("Firebase sign-in failed: " + exception.getMessage());
            }
        });
    }

    private void fetchLatestMeasurementFromFirebase() {
        FirebaseHelper.getInstance().getAllMeasurements()
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        List<HazeMeasurement> records = new ArrayList<>();
                        for (DataSnapshot child : snapshot.getChildren()) {
                            HazeMeasurement item = child.getValue(HazeMeasurement.class);
                            if (item != null) {
                                records.add(item);
                            }
                        }

                        if (records.isEmpty()) {
                            displayNoDataState("No measurement records found in Firebase yet.");
                            return;
                        }

                        List<HazeMeasurement> sortedAsc =
                                ReportAnalyticsHelper.sortChronologicallyAsc(records);
                        HazeMeasurement latest = sortedAsc.get(sortedAsc.size() - 1);
                        displayRecommendationForMeasurement(latest);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        displayNoDataState("Could not load measurement: " + error.getMessage());
                    }
                });
    }

    private void displayRecommendationForMeasurement(HazeMeasurement measurement) {
        activeApiReading = ReportAnalyticsHelper.safeApi(measurement);
        activeLocationLabel = ReportAnalyticsHelper.formatFullLocation(measurement);
        activeDateTimeLabel = ReportAnalyticsHelper.formatDateTime(measurement);

        String doeStatus = ApiClassifier.getHazeStatus(activeApiReading);
        String officialShortGuidance = ReportAnalyticsHelper.getOfficialDoeGuidance(activeApiReading);
        String detailedClassifierAdvice = ApiClassifier.getRecommendation(activeApiReading);

        tvRecLocation.setText(activeLocationLabel.toUpperCase(Locale.ROOT));
        tvRecDateTime.setText("Recorded: " + activeDateTimeLabel);
        tvRecApiValue.setText(String.valueOf(activeApiReading));
        tvRecStatusName.setText(doeStatus);

        int badgeColor = ContextCompat.getColor(
                this, ApiClassifier.getStatusColor(activeApiReading));
        int badgeTextColor = ContextCompat.getColor(
                this, ReportAnalyticsHelper.getBadgeTextColorRes(activeApiReading));
        cardRecStatusBadge.setCardBackgroundColor(badgeColor);
        tvRecStatusName.setTextColor(badgeTextColor);

        tvRecOfficialGuidance.setText(officialShortGuidance);
        tvRecClassifierDetail.setText(detailedClassifierAdvice);

        String[] checklist = ReportAnalyticsHelper.getActionChecklist(activeApiReading);
        tvChecklist1.setText("• " + checklist[0]);
        tvChecklist2.setText("• " + checklist[1]);
        tvChecklist3.setText("• " + checklist[2]);
        tvChecklist4.setText("• " + checklist[3]);

        guideAdapter.setActiveApiReading(activeApiReading);
    }

    private void displayNoDataState(String reason) {
        activeApiReading = -1;
        activeLocationLabel = "No Active Location";
        activeDateTimeLabel = "--";

        tvRecLocation.setText("NO MEASUREMENT SELECTED");
        tvRecDateTime.setText(reason);
        tvRecApiValue.setText("--");
        tvRecStatusName.setText("No Data");
        cardRecStatusBadge.setCardBackgroundColor(ContextCompat.getColor(this, R.color.api_invalid));
        tvRecStatusName.setTextColor(ContextCompat.getColor(this, R.color.surface_white));

        tvRecOfficialGuidance.setText("Refer to the Malaysian DOE API reference scale below");
        tvRecClassifierDetail.setText("Add a haze measurement record to view tailored health guidance.");

        tvChecklist1.setText("• Respiratory Protection: Keep N95 masks available during dry haze seasons.");
        tvChecklist2.setText("• Outdoor Activities: Check current API readings before outdoor workouts.");
        tvChecklist3.setText("• Indoor Air Care: Maintain clean indoor ventilation and hydration.");
        tvChecklist4.setText("• Official Source: Check Malaysian DOE APIMS for live station updates.");

        guideAdapter.setActiveApiReading(-1);
    }

    private void saveEnvironmentalSnapshot() {
        if (lightSensor == null && pressureSensor == null) {
            Toast.makeText(this,
                    "Neither Ambient Light nor Barometer sensor is available on this device.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (liveLuxReading == null && livePressureHpa == null) {
            Toast.makeText(this,
                    "Waiting for live sensor readouts before saving snapshot.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> snapshotData = new HashMap<>();
        List<String> summaryParts = new ArrayList<>();

        if (liveLuxReading != null) {
            double lux = Math.round(liveLuxReading * 10.0) / 10.0;
            snapshotData.put("ambientLightLux", lux);
            snapshotData.put("lightContext",
                    ReportAnalyticsHelper.getAmbientLightContextLabel(liveLuxReading));
            summaryParts.add(lux + " lx");
        }
        if (livePressureHpa != null) {
            double hpa = Math.round(livePressureHpa * 10.0) / 10.0;
            snapshotData.put("atmosphericPressureHpa", hpa);
            snapshotData.put("pressureContext",
                    ReportAnalyticsHelper.getPressureConditionLabel(livePressureHpa));
            summaryParts.add(hpa + " hPa");
        }
        if (activeApiReading >= 0) {
            snapshotData.put("referenceApiReading", activeApiReading);
            snapshotData.put("referenceLocation", activeLocationLabel);
        }

        String joinedSummary = String.join(" & ", summaryParts);
        String description = "Dual environmental snapshot from Health Recommendations ("
                + joinedSummary + "; supplementary context only)";

        FirebaseHelper.getInstance()
                .addSensorEvent("Environmental Snapshot (Light + Barometer)", description, snapshotData)
                .addOnSuccessListener(unused -> Toast.makeText(
                        HazeRecommendationActivity.this,
                        "Environmental snapshot (" + joinedSummary + ") saved to Firebase.",
                        Toast.LENGTH_SHORT
                ).show())
                .addOnFailureListener(e -> Toast.makeText(
                        HazeRecommendationActivity.this,
                        "Failed to save snapshot: " + e.getMessage(),
                        Toast.LENGTH_SHORT
                ).show());
    }

    private void shareHealthAdvisory() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== MALAYSIAN HAZE HEALTH ADVISORY ===\n");

        if (activeApiReading >= 0) {
            String status = ApiClassifier.getHazeStatus(activeApiReading);
            sb.append("Location: ").append(activeLocationLabel).append("\n");
            sb.append("Date/Time: ").append(activeDateTimeLabel).append("\n");
            sb.append("API Reading: ").append(activeApiReading)
                    .append(" (").append(status).append(")\n");
            sb.append("Official DOE Guidance: ")
                    .append(ReportAnalyticsHelper.getOfficialDoeGuidance(activeApiReading))
                    .append("\n");
            sb.append("Advisory Summary: ")
                    .append(ApiClassifier.getRecommendation(activeApiReading))
                    .append("\n\n");

            sb.append("Recommended Precautions:\n");
            for (String item : ReportAnalyticsHelper.getActionChecklist(activeApiReading)) {
                sb.append("- ").append(item).append("\n");
            }
        } else {
            sb.append("General Malaysian DOE Haze Guidance:\n");
            sb.append("0–50 (Good): Normal outdoor activities\n");
            sb.append("51–100 (Moderate): Reduce prolonged or strenuous outdoor activities if sensitive\n");
            sb.append("101–200 (Unhealthy): Reduce outdoor activities, especially for sensitive groups\n");
            sb.append("201–300 (Very Unhealthy): Avoid strenuous outdoor activities\n");
            sb.append(">300 (Hazardous): Minimise outdoor exposure and follow official health advisories\n");
        }

        sb.append("\nSupplementary Environmental Context:\n");
        if (liveLuxReading != null) {
            sb.append(String.format(Locale.US, "- Ambient Light: %.1f lx (%s)\n",
                    liveLuxReading,
                    ReportAnalyticsHelper.getAmbientLightContextLabel(liveLuxReading)));
        } else {
            sb.append("- Ambient Light: Not available\n");
        }
        if (livePressureHpa != null) {
            sb.append(String.format(Locale.US, "- Barometer: %.1f hPa (%s)\n",
                    livePressureHpa,
                    ReportAnalyticsHelper.getPressureConditionLabel(livePressureHpa)));
        } else {
            sb.append("- Barometer: Not available\n");
        }
        sb.append("(Light and pressure are supplementary environmental context only "
                + "and do not measure API, PM2.5, or PM10.)\n");
        sb.append("Official DOE Portal: ").append(DOE_APIMS_URL);

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Haze Health Advisory - " + activeLocationLabel);
        shareIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(shareIntent, "Share Health Advisory via"));
    }

    private void openOfficialDoeApims() {
        Intent viewIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(DOE_APIMS_URL));
        try {
            startActivity(viewIntent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(
                    this,
                    "No web browser found to open " + DOE_APIMS_URL,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null) {
            if (lightSensor != null) {
                sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL);
            }
            if (pressureSensor != null) {
                sensorManager.registerListener(this, pressureSensor, SensorManager.SENSOR_DELAY_NORMAL);
            }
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
    public void onSensorChanged(SensorEvent event) {
        if (event.values == null || event.values.length == 0) {
            return;
        }
        if (event.sensor.getType() == Sensor.TYPE_LIGHT) {
            liveLuxReading = event.values[0];
            tvDualLightValue.setText(String.format(Locale.US, "%.1f lx", liveLuxReading));
            tvDualLightContext.setText(
                    ReportAnalyticsHelper.getAmbientLightContextLabel(liveLuxReading));
        } else if (event.sensor.getType() == Sensor.TYPE_PRESSURE) {
            livePressureHpa = event.values[0];
            tvDualPressureValue.setText(String.format(Locale.US, "%.1f hPa", livePressureHpa));
            tvDualPressureContext.setText(
                    ReportAnalyticsHelper.getPressureConditionLabel(livePressureHpa));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No extra action needed for sensor accuracy updates
    }
}
