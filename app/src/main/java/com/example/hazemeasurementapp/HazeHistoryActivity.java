package com.example.hazemeasurementapp;

import android.content.Context;
import androidx.core.content.ContextCompat;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import androidx.annotation.NonNull;

import com.example.hazemeasurementapp.database.FirebaseAuthHelper;
import com.example.hazemeasurementapp.database.FirebaseHelper;
import com.example.hazemeasurementapp.models.HazeMeasurement;
import com.example.hazemeasurementapp.utils.ApiClassifier;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import java.util.ArrayList;
import java.util.List;
import android.content.Intent;

public class HazeHistoryActivity extends AppCompatActivity implements SensorEventListener {
    private MaterialCardView cardLatestStatus;
    private TextView btnFilter1Day, btnFilter7Days, btnFilter1Month;
    private View btnBack, cardSearchBar;
    private TextView tvLatestApi, tvLatestStatus, tvLatestLocation, tvLatestDateTime;
    private RecyclerView rvHazeHistory;

    private HazeHistoryAdapter adapter;
    private final List<HazeMeasurement> allRecords = new ArrayList<>();
    private final List<HazeMeasurement> filteredRecords = new ArrayList<>();
    private ValueEventListener measurementsListener;

    // Accelerometer variables for Shake-to-Refresh
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private long lastShakeTime = 0;
    private static final float shakeThreshold = 2.4f;
    private static final int shakeDelay = 1500;

    private int currentFilterDays = 1;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.haze_history_page);

        View historyContent = findViewById(R.id.historyContent);
        applyHistoryWindowInsets(historyContent);

        btnBack = findViewById(R.id.btnBack);
        cardSearchBar = findViewById(R.id.cardSearchBar);

        tvLatestApi = findViewById(R.id.tvLatestApi);
        tvLatestStatus = findViewById(R.id.tvLatestStatus);

        cardLatestStatus = findViewById(R.id.cardLatestStatus);

        tvLatestLocation = findViewById(R.id.tvLatestLocation);
        tvLatestDateTime = findViewById(R.id.tvLatestDateTime);

        btnFilter1Day = findViewById(R.id.btnFilter1Day);
        btnFilter7Days = findViewById(R.id.btnFilter7Days);
        btnFilter1Month = findViewById(R.id.btnFilter1Month);
        rvHazeHistory = findViewById(R.id.rvHazeHistory);



        rvHazeHistory.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HazeHistoryAdapter(filteredRecords, item -> {
            Intent intent = new Intent(HazeHistoryActivity.this, MeasurementDetailsActivity.class);
            intent.putExtra(MeasurementDetailsActivity.EXTRA_RECORD_ID, item.getRecordID());
            startActivity(intent);
        });
        rvHazeHistory.setAdapter(adapter);

        btnBack.setOnClickListener(v -> returnToPreviousScreen());
        BottomNavigationHelper.setup(this, BottomNavigationHelper.Screen.HISTORY,
                this::loadRecordsFromFirebase);
        cardSearchBar.setOnClickListener(v ->
                startActivity(new Intent(HazeHistoryActivity.this, SearchActivityInHazeHistory.class)));
        btnFilter1Day.setOnClickListener(v -> applyDateFilter(1));
        btnFilter7Days.setOnClickListener(v -> applyDateFilter(7));
        btnFilter1Month.setOnClickListener(v -> applyDateFilter(30));

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (accelerometer == null) {
                Toast.makeText(this, "Accelerometer not available on this device", Toast.LENGTH_SHORT).show();
            }
        }

        signInAndLoadRecords();
    }
    /** Keeps the title and header below the Android status bar / camera cut-out. */
    private void applyHistoryWindowInsets(View content) {
        if (content == null) return;

        final int initialLeft = content.getPaddingLeft();
        final int initialTop = content.getPaddingTop();
        final int initialRight = content.getPaddingRight();
        final int initialBottom = content.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(content, (view, windowInsets) -> {
            Insets safeInsets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.statusBars()
                            | WindowInsetsCompat.Type.displayCutout());

            view.setPadding(
                    initialLeft + safeInsets.left,
                    initialTop + safeInsets.top,
                    initialRight + safeInsets.right,
                    initialBottom);
            return windowInsets;
        });

        ViewCompat.requestApplyInsets(content);
    }

    /** Closes History and returns to the activity that opened it (normally Home). */
    private void returnToPreviousScreen() {
        if (isFinishing()) return;
        finish();
        overridePendingTransition(0, 0);
    }

    private void signInAndLoadRecords() {
        FirebaseAuthHelper.ensureSignedIn(new FirebaseAuthHelper.AuthCallback() {
            @Override
            public void onSuccess() {
                loadRecordsFromFirebase();
            }

            @Override
            public void onFailure(Exception exception) {
                Toast.makeText(HazeHistoryActivity.this,
                        "Firebase sign-in failed: " + exception.getMessage(),
                        Toast.LENGTH_LONG).show();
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
                        if (item.getRecordID() == null || item.getRecordID().isEmpty()) {
                            item.setRecordID(child.getKey());
                        }
                        allRecords.add(item);
                    }
                }
                allRecords.sort((a, b) -> Long.compare(
                        b.getCreatedAt() != null ? b.getCreatedAt() : 0L,
                        a.getCreatedAt() != null ? a.getCreatedAt() : 0L
                ));
                updateLatestRecordCard();
                applyDateFilter(currentFilterDays);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(HazeHistoryActivity.this,
                        "Failed to load history: " + error.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        };

        FirebaseHelper.getInstance().getAllMeasurements()
                .addValueEventListener(measurementsListener);
    }

    private void updateLatestRecordCard() {
        if (allRecords.isEmpty()) {
            tvLatestApi.setText("-");
            tvLatestStatus.setText("No Data");
            cardLatestStatus.setCardBackgroundColor(ContextCompat.getColor(this, R.color.api_invalid));
            tvLatestStatus.setTextColor(ContextCompat.getColor(this, R.color.surface_white));
            tvLatestLocation.setText("No records yet");
            tvLatestDateTime.setText("-");
            return;
        }

        HazeMeasurement latest = allRecords.get(0);
        int api = latest.getApiReading() != null ? latest.getApiReading() : 0;
        String status = latest.getHazeStatus() != null
                ? latest.getHazeStatus()
                : ApiClassifier.getHazeStatus(api);

        tvLatestApi.setText(String.valueOf(api));
        tvLatestStatus.setText(status);
        cardLatestStatus.setCardBackgroundColor(
                ContextCompat.getColor(this, ApiClassifier.getStatusColor(api))
        );
        int badgeTextColor = (api > 50 && api <= 100)
                ? R.color.dark_text
                : R.color.surface_white;
        tvLatestStatus.setTextColor(ContextCompat.getColor(this, badgeTextColor));
        tvLatestLocation.setText(latest.getLocationName() + ", " + latest.getState());
        tvLatestDateTime.setText(latest.getDate() + " (" + latest.getTime() + ")");
    }

    private long getDaysAgo(HazeMeasurement item) {
        if (item.getDate() == null) return 0;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            Date recordDate = sdf.parse(item.getDate());
            if (recordDate != null) {
                long diffMs = System.currentTimeMillis() - recordDate.getTime();
                return Math.max(0, diffMs / (1000L * 60 * 60 * 24));
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private void applyDateFilter(int maxDays) {
        currentFilterDays = maxDays;
        filteredRecords.clear();

        for (HazeMeasurement item : allRecords) {
            if (getDaysAgo(item) <= maxDays) {
                filteredRecords.add(item);
            }
        }
        adapter.notifyDataSetChanged();
        updateFilterTabStyles(maxDays);
    }

    private void updateFilterTabStyles(int activeDays) {
        setTabStyle(btnFilter1Day, activeDays == 1);
        setTabStyle(btnFilter7Days, activeDays == 7);
        setTabStyle(btnFilter1Month, activeDays == 30);
    }

    private void setTabStyle(TextView tab, boolean isActive) {
        if (isActive) {
            tab.setBackgroundColor(ContextCompat.getColor(this, R.color.deep_teal));
            tab.setTextColor(ContextCompat.getColor(this, R.color.surface_white));
        }
        else {
            tab.setBackgroundColor(ContextCompat.getColor(this, R.color.surface_white));
            tab.setTextColor(ContextCompat.getColor(this, R.color.dark_text));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null && accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (measurementsListener != null) {
            FirebaseHelper.getInstance().getAllMeasurements()
                    .removeEventListener(measurementsListener);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;

        float gX = event.values[0] / SensorManager.GRAVITY_EARTH;
        float gY = event.values[1] / SensorManager.GRAVITY_EARTH;
        float gZ = event.values[2] / SensorManager.GRAVITY_EARTH;
        float gForce = (float) Math.sqrt(gX * gX + gY * gY + gZ * gZ);

        long now = System.currentTimeMillis();
        if (gForce > shakeThreshold && (now - lastShakeTime) > shakeDelay) {
            lastShakeTime = now;
            FirebaseHelper.getInstance().addSensorEvent(
                    "Accelerometer",
                    "Shake-to-refresh triggered in Haze History",
                    (double) gForce
            );
            loadRecordsFromFirebase();
            Toast.makeText(this, "Haze history refreshed!", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    // For shaking detection
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
