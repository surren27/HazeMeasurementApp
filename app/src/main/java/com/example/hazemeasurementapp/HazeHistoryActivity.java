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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.card.MaterialCardView;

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
    private final List<HazeHistoryAdapter.HazeItem> allRecords = new ArrayList<>();
    private final List<HazeHistoryAdapter.HazeItem> filteredRecords = new ArrayList<>();

    // Accelerometer variables for Shake-to-Refresh
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private long lastShakeTime = 0;
    private static final float shakeThreshold = 2.4f;
    private static final int shakeDelay = 1500;

    private int currentFilterDays = 1;

    private final ActivityResultLauncher<Intent> detailsLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) return;

                Intent data = result.getData();
                String action = data.getStringExtra(MeasurementDetailsActivity.EXTRA_ACTION);
                String targetId = data.getStringExtra(MeasurementDetailsActivity.EXTRA_RECORD_ID);
                if (targetId == null) return;

                for (int i = 0; i < allRecords.size(); i++) {
                    if (allRecords.get(i).recordID.equals(targetId)) {
                        if (MeasurementDetailsActivity.ACTION_DELETED.equals(action)) {
                            allRecords.remove(i);
                        } else if (MeasurementDetailsActivity.ACTION_UPDATED.equals(action)) {
                            allRecords.set(i, new HazeHistoryAdapter.HazeItem(
                                    targetId,
                                    data.getStringExtra(MeasurementDetailsActivity.EXTRA_LOCATION),
                                    data.getStringExtra(MeasurementDetailsActivity.EXTRA_STATE),
                                    data.getStringExtra(MeasurementDetailsActivity.EXTRA_DATE),
                                    data.getStringExtra(MeasurementDetailsActivity.EXTRA_TIME),
                                    data.getIntExtra(MeasurementDetailsActivity.EXTRA_API, 0),
                                    data.getStringExtra(MeasurementDetailsActivity.EXTRA_STATUS),
                                    data.getIntExtra(MeasurementDetailsActivity.EXTRA_DAYS_AGO, 1)
                            ));
                        }
                        break;
                    }
                }
                updateLatestRecordCard();
                applyDateFilter(currentFilterDays);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.haze_history_page);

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
            intent.putExtra(MeasurementDetailsActivity.EXTRA_RECORD_ID, item.recordID);
            intent.putExtra(MeasurementDetailsActivity.EXTRA_LOCATION, item.locationName);
            intent.putExtra(MeasurementDetailsActivity.EXTRA_STATE, item.state);
            intent.putExtra(MeasurementDetailsActivity.EXTRA_DATE, item.date);
            intent.putExtra(MeasurementDetailsActivity.EXTRA_TIME, item.time);
            intent.putExtra(MeasurementDetailsActivity.EXTRA_API, item.apiReading);
            intent.putExtra(MeasurementDetailsActivity.EXTRA_STATUS, item.hazeStatus);
            intent.putExtra(MeasurementDetailsActivity.EXTRA_DAYS_AGO, item.daysAgo);
            detailsLauncher.launch(intent);
        });

        rvHazeHistory.setAdapter(adapter);

        btnBack.setOnClickListener(v -> finish());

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

        loadSampleRecords();
    }

    private void loadSampleRecords() {
        allRecords.clear();
        //Sample of Data for demo
        allRecords.add(new HazeHistoryAdapter.HazeItem("H001", "Shah Alam", "Selangor", "26/12/2026", "11:00 AM", 40, "Good", 1));
        allRecords.add(new HazeHistoryAdapter.HazeItem("H002", "Kuantan", "Pahang", "26/12/2026", "11:00 AM", 75, "Moderate", 1));
        allRecords.add(new HazeHistoryAdapter.HazeItem("H003", "Miri", "Sarawak", "24/12/2026", "10:00 AM", 102, "Unhealthy", 3));
        allRecords.add(new HazeHistoryAdapter.HazeItem("H004", "Kota Kinabalu", "Sabah", "21/12/2026", "11:00 AM", 220, "Very Unhealthy", 5));
        allRecords.add(new HazeHistoryAdapter.HazeItem("H005", "Kuala Terengganu", "Terengganu", "12/12/2026", "11:00 AM", 310, "Hazardous", 14));

        updateLatestRecordCard();
        applyDateFilter(currentFilterDays);
    }

    private void updateLatestRecordCard() {
        if (allRecords.isEmpty()) return;

        HazeHistoryAdapter.HazeItem latest = allRecords.get(0);
        tvLatestApi.setText(String.valueOf(latest.apiReading));
        tvLatestStatus.setText(latest.hazeStatus);
        cardLatestStatus.setCardBackgroundColor(
                HazeHistoryAdapter.getStatusColor(this, latest.apiReading)
        );
        int badgeTextColor = (latest.apiReading > 50 && latest.apiReading <= 100)
                ? R.color.dark_text
                : R.color.surface_white;
        tvLatestStatus.setTextColor(ContextCompat.getColor(this, badgeTextColor));
        tvLatestLocation.setText(latest.locationName + ", " + latest.state);
        tvLatestDateTime.setText(latest.date + " (" + latest.time + ")");
    }

    private void applyDateFilter(int maxDays) {
        currentFilterDays = maxDays;
        filteredRecords.clear();

        for (HazeHistoryAdapter.HazeItem item : allRecords) {
            if (item.daysAgo <= maxDays) {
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
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;

        float gX = event.values[0] / SensorManager.GRAVITY_EARTH;
        float gY = event.values[1] / SensorManager.GRAVITY_EARTH;
        float gZ = event.values[2] / SensorManager.GRAVITY_EARTH;
        float gForce = (float) Math.sqrt(gX * gX + gY * gY + gZ * gZ);

        long now = System.currentTimeMillis();
        if (gForce > shakeThreshold && (now - lastShakeTime) > shakeDelay) {
            lastShakeTime = now;
            loadSampleRecords();
            Toast.makeText(this, "Haze history refreshed!", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    // For shaking detection
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
