package com.example.hazemeasurementapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
public class MeasurementDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_RECORD_ID = "recordID";
    public static final String EXTRA_LOCATION = "locationName";
    public static final String EXTRA_STATE = "state";
    public static final String EXTRA_DATE = "date";
    public static final String EXTRA_TIME = "time";
    public static final String EXTRA_API = "apiReading";
    public static final String EXTRA_STATUS = "hazeStatus";
    public static final String EXTRA_DAYS_AGO = "daysAgo";

    public static final String EXTRA_ACTION = "resultAction";
    public static final String ACTION_UPDATED = "UPDATED";
    public static final String ACTION_DELETED = "DELETED";

    private View btnDetailsBack, btnShareRecord, btnEditRecord, btnDeleteRecord;
    private MaterialCardView cardDetailStatus;
    private TextView tvDetailApi, tvDetailStatus;
    private TextView tvDetailRecordId, tvDetailLocation, tvDetailDate, tvDetailTime;
    private TextView tvHealthAdvisory;


    private String recordId;
    private String locationName;
    private String state;
    private String date;
    private String time;
    private int apiReading;
    private String hazeStatus;
    private int daysAgo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_measurement_details);

        btnDetailsBack = findViewById(R.id.btnDetailsBack);
        cardDetailStatus = findViewById(R.id.cardDetailStatus);
        tvDetailApi = findViewById(R.id.tvDetailApi);
        tvDetailStatus = findViewById(R.id.tvDetailStatus);
        tvDetailRecordId = findViewById(R.id.tvDetailRecordId);
        tvDetailLocation = findViewById(R.id.tvDetailLocation);
        tvDetailDate = findViewById(R.id.tvDetailDate);
        tvDetailTime = findViewById(R.id.tvDetailTime);
        tvHealthAdvisory = findViewById(R.id.tvHealthAdvisory);

        btnShareRecord = findViewById(R.id.btnShareRecord);
        btnEditRecord = findViewById(R.id.btnEditRecord);
        btnDeleteRecord = findViewById(R.id.btnDeleteRecord);

        Intent intent = getIntent();
        recordId = getSafeExtra(intent, EXTRA_RECORD_ID, "H001");
        locationName = getSafeExtra(intent, EXTRA_LOCATION, "Unknown");
        state = getSafeExtra(intent, EXTRA_STATE, "");
        date = getSafeExtra(intent, EXTRA_DATE, "-");
        time = getSafeExtra(intent, EXTRA_TIME, "-");
        apiReading = intent.getIntExtra(EXTRA_API, 0);
        daysAgo = intent.getIntExtra(EXTRA_DAYS_AGO, 1);
        hazeStatus = getSafeExtra(intent, EXTRA_STATUS, classifyApiStatus(apiReading));

        displayRecordDetails();

        btnDetailsBack.setOnClickListener(v -> finish());
        btnShareRecord.setOnClickListener(v -> shareRecord());
        btnEditRecord.setOnClickListener(v -> showEditDialog());
        btnDeleteRecord.setOnClickListener(v -> showDeleteConfirmation());
    }

    private String getSafeExtra(Intent intent, String key, String fallback) {
        String value = intent.getStringExtra(key);
        return (value == null || value.trim().isEmpty()) ? fallback : value;
    }

    private void displayRecordDetails() {
        tvDetailApi.setText(String.valueOf(apiReading));
        tvDetailStatus.setText(hazeStatus);

        cardDetailStatus.setCardBackgroundColor(
                HazeHistoryAdapter.getStatusColor(this, apiReading)
        );
        int badgeTextColor = (apiReading > 50 && apiReading <= 100)
                ? R.color.dark_text
                : R.color.surface_white;
        tvDetailStatus.setTextColor(ContextCompat.getColor(this, badgeTextColor));

        tvDetailRecordId.setText(recordId);
        String fullLocation = state.isEmpty() ? locationName : (locationName + ", " + state);
        tvDetailLocation.setText(fullLocation);
        tvDetailDate.setText(date);
        tvDetailTime.setText(time);
        tvHealthAdvisory.setText(getHealthAdvisory(apiReading));
    }

    private String classifyApiStatus(int api) {
        if (api <= 50) return "Good";
        if (api <= 100) return "Moderate";
        if (api <= 200) return "Unhealthy";
        if (api <= 300) return "Very Unhealthy";
        return "Hazardous";
    }

    private String getHealthAdvisory(int api) {
        if (api <= 50) {
            return "Air quality is in good condition. It is completely safe for outdoor activities.";
        } else if (api <= 100) {
            return "Air quality is acceptable. Sensitive individuals should limit prolonged outdoor activity.";
        } else if (api <= 200) {
            return "Air quality is unhealthy. Reduce prolonged or heavy outdoor exertion and wear a mask if needed.";
        } else if (api <= 300) {
            return "Air quality is very unhealthy. Avoid outdoor activities, stay indoors, and wear an N95 mask if going outside.";
        } else {
            return "Hazardous air quality. Remain indoors with windows closed and follow official emergency advisories.";
        }
    }

    private void shareRecord() {
        String fullLocation = state.isEmpty() ? locationName : (locationName + ", " + state);
        String shareText = "Haze Measurement Report\n"
                + "Record ID: " + recordId + "\n"
                + "Location: " + fullLocation + "\n"
                + "Date & Time: " + date + " (" + time + ")\n"
                + "API Reading: " + apiReading + " (" + hazeStatus + ")\n"
                + "Advisory: " + getHealthAdvisory(apiReading);

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Haze API Report - " + fullLocation);
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(shareIntent, "Share Haze Measurement"));
    }

    private void showEditDialog() {
        // Note: If the team routes editing to Member 1's EditHazeReadingActivity later,
        // replace this dialog with an explicit Intent carrying EXTRA_RECORD_ID.
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        EditText etLocation = createDialogInput("Location (e.g. Kuantan)", locationName, InputType.TYPE_CLASS_TEXT);
        EditText etState = createDialogInput("State (e.g. Pahang)", state, InputType.TYPE_CLASS_TEXT);
        EditText etApi = createDialogInput("API Reading (e.g. 75)", String.valueOf(apiReading), InputType.TYPE_CLASS_NUMBER);
        EditText etDate = createDialogInput("Date (dd/MM/yyyy)", date, InputType.TYPE_CLASS_TEXT);
        EditText etTime = createDialogInput("Time (e.g. 11:00 AM)", time, InputType.TYPE_CLASS_TEXT);

        container.addView(etLocation);
        container.addView(etState);
        container.addView(etApi);
        container.addView(etDate);
        container.addView(etTime);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Edit Measurement (" + recordId + ")")
                .setView(container)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String newLocation = etLocation.getText().toString().trim();
            String newState = etState.getText().toString().trim();
            String apiText = etApi.getText().toString().trim();
            String newDate = etDate.getText().toString().trim();
            String newTime = etTime.getText().toString().trim();

            if (newLocation.isEmpty() || newState.isEmpty() || apiText.isEmpty()
                    || newDate.isEmpty() || newTime.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            int newApi;
            try {
                newApi = Integer.parseInt(apiText);
                if (newApi < 0) {
                    Toast.makeText(this, "API must be 0 or higher", Toast.LENGTH_SHORT).show();
                    return;
                }
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Enter a valid number for API", Toast.LENGTH_SHORT).show();
                return;
            }

            locationName = newLocation;
            state = newState;
            apiReading = newApi;
            date = newDate;
            time = newTime;
            hazeStatus = classifyApiStatus(apiReading);

            // TODO: Update record in Firebase Realtime Database once database helper is added
            displayRecordDetails();
            setResult(RESULT_OK, buildResultIntent(ACTION_UPDATED));
            Toast.makeText(this, "Record updated", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        }));

        dialog.show();
    }

    private EditText createDialogInput(String hint, String value, int inputType) {
        EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setText(value);
        editText.setInputType(inputType);
        return editText;
    }

    private void showDeleteConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Record")
                .setMessage("Are you sure you want to delete record " + recordId + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    // TODO: Delete record from Firebase Realtime Database once database helper is added
                    setResult(RESULT_OK, buildResultIntent(ACTION_DELETED));
                    Toast.makeText(this, "Record deleted", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private Intent buildResultIntent(String action) {
        Intent result = new Intent();
        result.putExtra(EXTRA_ACTION, action);
        result.putExtra(EXTRA_RECORD_ID, recordId);
        result.putExtra(EXTRA_LOCATION, locationName);
        result.putExtra(EXTRA_STATE, state);
        result.putExtra(EXTRA_DATE, date);
        result.putExtra(EXTRA_TIME, time);
        result.putExtra(EXTRA_API, apiReading);
        result.putExtra(EXTRA_STATUS, hazeStatus);
        result.putExtra(EXTRA_DAYS_AGO, daysAgo);
        return result;
    }


}
