package com.example.hazemeasurementapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.hazemeasurementapp.database.FirebaseAuthHelper;
import com.example.hazemeasurementapp.database.FirebaseHelper;
import com.example.hazemeasurementapp.models.HazeMeasurement;
import com.example.hazemeasurementapp.utils.ApiClassifier;
import com.example.hazemeasurementapp.utils.ValidationHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.Locale;

public class MeasurementDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_RECORD_ID = "recordID";

    private View btnDetailsBack, btnShareRecord, btnEditRecord, btnDeleteRecord;
    private MaterialCardView cardDetailStatus;
    private TextView tvDetailApi, tvDetailStatus;
    private TextView tvDetailRecordId, tvDetailLocation, tvDetailDate, tvDetailTime;
    private TextView tvDetailPm25, tvDetailPm10, tvDetailTemp, tvDetailHumidity;
    private TextView tvHealthAdvisory;

    private String recordId;
    private HazeMeasurement currentRecord;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_measurement_details);

        setupWindowInsets();
        BottomNavigationHelper.setup(
                this,
                BottomNavigationHelper.Screen.HISTORY,
                () -> BottomNavigationHelper.openScreen(
                        this, BottomNavigationHelper.Screen.HISTORY)
        );

        btnDetailsBack = findViewById(R.id.btnDetailsBack);
        cardDetailStatus = findViewById(R.id.cardDetailStatus);
        tvDetailApi = findViewById(R.id.tvDetailApi);
        tvDetailStatus = findViewById(R.id.tvDetailStatus);
        tvDetailRecordId = findViewById(R.id.tvDetailRecordId);
        tvDetailLocation = findViewById(R.id.tvDetailLocation);
        tvDetailDate = findViewById(R.id.tvDetailDate);
        tvDetailTime = findViewById(R.id.tvDetailTime);
        tvDetailPm25 = findViewById(R.id.tvDetailPm25);
        tvDetailPm10 = findViewById(R.id.tvDetailPm10);
        tvDetailTemp = findViewById(R.id.tvDetailTemp);
        tvDetailHumidity = findViewById(R.id.tvDetailHumidity);
        tvHealthAdvisory = findViewById(R.id.tvHealthAdvisory);

        btnShareRecord = findViewById(R.id.btnShareRecord);
        btnEditRecord = findViewById(R.id.btnEditRecord);
        btnDeleteRecord = findViewById(R.id.btnDeleteRecord);

        recordId = getIntent().getStringExtra(EXTRA_RECORD_ID);

        btnDetailsBack.setOnClickListener(v -> finish());
        btnShareRecord.setOnClickListener(v -> shareRecord());
        btnEditRecord.setOnClickListener(v -> showEditDialog());
        btnDeleteRecord.setOnClickListener(v -> showDeleteConfirmation());

        signInAndLoadRecord();
    }

    private void setupWindowInsets() {
        View root = findViewById(R.id.detailsRoot);
        int initialLeft = root.getPaddingLeft();
        int initialTop = root.getPaddingTop();
        int initialRight = root.getPaddingRight();
        int initialBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(
                    initialLeft + systemBars.left,
                    initialTop + systemBars.top,
                    initialRight + systemBars.right,
                    initialBottom + systemBars.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    private void signInAndLoadRecord() {
        if (recordId == null || recordId.trim().isEmpty()) {
            Toast.makeText(this, "Record ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        FirebaseAuthHelper.ensureSignedIn(new FirebaseAuthHelper.AuthCallback() {
            @Override
            public void onSuccess() {
                loadMeasurementFromFirebase();
            }

            @Override
            public void onFailure(Exception exception) {
                Toast.makeText(MeasurementDetailsActivity.this,
                        "Firebase sign-in failed: " + exception.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadMeasurementFromFirebase() {
        FirebaseHelper.getInstance().getMeasurement(recordId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        currentRecord = snapshot.getValue(HazeMeasurement.class);
                        if (currentRecord == null) {
                            Toast.makeText(MeasurementDetailsActivity.this,
                                    "Record no longer exists",
                                    Toast.LENGTH_SHORT).show();
                            finish();
                            return;
                        }
                        if (currentRecord.getRecordID() == null || currentRecord.getRecordID().isEmpty()) {
                            currentRecord.setRecordID(recordId);
                        }
                        displayRecordDetails();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(MeasurementDetailsActivity.this,
                                "Failed to load record: " + error.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void displayRecordDetails() {
        if (currentRecord == null) return;

        int api = currentRecord.getApiReading() != null ? currentRecord.getApiReading() : 0;
        String status = currentRecord.getHazeStatus() != null
                ? currentRecord.getHazeStatus()
                : ApiClassifier.getHazeStatus(api);
        String recommendation = currentRecord.getRecommendation() != null
                ? currentRecord.getRecommendation()
                : ApiClassifier.getRecommendation(api);

        tvDetailApi.setText(String.valueOf(api));
        tvDetailStatus.setText(status);

        cardDetailStatus.setCardBackgroundColor(
                ContextCompat.getColor(this, ApiClassifier.getStatusColor(api))
        );
        int badgeTextColor = (api > 50 && api <= 100)
                ? R.color.dark_text
                : R.color.surface_white;
        tvDetailStatus.setTextColor(ContextCompat.getColor(this, badgeTextColor));

        tvDetailRecordId.setText(recordId);
        String location = currentRecord.getLocationName() != null ? currentRecord.getLocationName() : "Unknown";
        String state = currentRecord.getState() != null ? currentRecord.getState() : "";
        String fullLocation = state.isEmpty() ? location : (location + ", " + state);

        tvDetailLocation.setText(fullLocation);
        tvDetailDate.setText(currentRecord.getDate() != null ? currentRecord.getDate() : "-");
        tvDetailTime.setText(currentRecord.getTime() != null ? currentRecord.getTime() : "-");

        // Optional environmental readings
        tvDetailPm25.setText(currentRecord.getPm25() != null
                ? String.format(Locale.getDefault(), "%.1f µg/m³", currentRecord.getPm25()) : "N/A");
        tvDetailPm10.setText(currentRecord.getPm10() != null
                ? String.format(Locale.getDefault(), "%.1f µg/m³", currentRecord.getPm10()) : "N/A");
        tvDetailTemp.setText(currentRecord.getTemperatureC() != null
                ? String.format(Locale.getDefault(), "%.1f °C", currentRecord.getTemperatureC()) : "N/A");
        tvDetailHumidity.setText(currentRecord.getHumidityPercent() != null
                ? String.format(Locale.getDefault(), "%.0f%%", currentRecord.getHumidityPercent()) : "N/A");

        tvHealthAdvisory.setText(recommendation);
    }

    private void shareRecord() {
        if (currentRecord == null) return;

        int api = currentRecord.getApiReading() != null ? currentRecord.getApiReading() : 0;
        String status = ApiClassifier.getHazeStatus(api);
        String recommendation = ApiClassifier.getRecommendation(api);
        String location = currentRecord.getLocationName() != null ? currentRecord.getLocationName() : "Unknown";
        String state = currentRecord.getState() != null ? currentRecord.getState() : "";
        String fullLocation = state.isEmpty() ? location : (location + ", " + state);

        String shareText = "Haze Measurement Report\n"
                + "Record ID: " + recordId + "\n"
                + "Location: " + fullLocation + "\n"
                + "Date & Time: " + currentRecord.getDate() + " (" + currentRecord.getTime() + ")\n"
                + "API Reading: " + api + " (" + status + ")\n"
                + "PM2.5: " + tvDetailPm25.getText() + " | PM10: " + tvDetailPm10.getText() + "\n"
                + "Temp: " + tvDetailTemp.getText() + " | Humidity: " + tvDetailHumidity.getText() + "\n"
                + "Advisory: " + recommendation;

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Haze API Report - " + fullLocation);
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(shareIntent, "Share Haze Measurement"));
    }

    private void showEditDialog() {
        if (currentRecord == null) return;

        ScrollView scrollView = new ScrollView(this);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        String curLocation = currentRecord.getLocationName() != null ? currentRecord.getLocationName() : "";
        String curState = currentRecord.getState() != null ? currentRecord.getState() : "";
        String curApi = currentRecord.getApiReading() != null ? String.valueOf(currentRecord.getApiReading()) : "";
        String curDate = currentRecord.getDate() != null ? currentRecord.getDate() : "";
        String curTime = currentRecord.getTime() != null ? currentRecord.getTime() : "";
        String curPm25 = currentRecord.getPm25() != null ? String.valueOf(currentRecord.getPm25()) : "";
        String curPm10 = currentRecord.getPm10() != null ? String.valueOf(currentRecord.getPm10()) : "";
        String curTemp = currentRecord.getTemperatureC() != null ? String.valueOf(currentRecord.getTemperatureC()) : "";
        String curHum = currentRecord.getHumidityPercent() != null ? String.valueOf(currentRecord.getHumidityPercent()) : "";

        int decimalType = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;

        EditText etLocation = createDialogInput("Location (e.g. Kuantan)", curLocation, InputType.TYPE_CLASS_TEXT);
        EditText etState = createDialogInput("State (e.g. Pahang)", curState, InputType.TYPE_CLASS_TEXT);
        EditText etApi = createDialogInput("API Reading (e.g. 75)", curApi, InputType.TYPE_CLASS_NUMBER);
        EditText etDate = createDialogInput("Date (dd/MM/yyyy)", curDate, InputType.TYPE_CLASS_TEXT);
        EditText etTime = createDialogInput("Time (e.g. 11:00 AM)", curTime, InputType.TYPE_CLASS_TEXT);
        EditText etPm25 = createDialogInput("PM2.5 µg/m³ (optional)", curPm25, decimalType);
        EditText etPm10 = createDialogInput("PM10 µg/m³ (optional)", curPm10, decimalType);
        EditText etTemp = createDialogInput("Temperature °C (optional)", curTemp, decimalType);
        EditText etHum = createDialogInput("Humidity % (optional)", curHum, decimalType);

        container.addView(etLocation);
        container.addView(etState);
        container.addView(etApi);
        container.addView(etDate);
        container.addView(etTime);
        container.addView(etPm25);
        container.addView(etPm10);
        container.addView(etTemp);
        container.addView(etHum);
        scrollView.addView(container);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Edit Measurement (" + recordId + ")")
                .setView(scrollView)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String newLocation = etLocation.getText().toString().trim();
            String newState = etState.getText().toString().trim();
            String apiText = etApi.getText().toString().trim();
            String newDate = etDate.getText().toString().trim();
            String newTime = etTime.getText().toString().trim();

            String error = ValidationHelper.validateMeasurement(
                    newLocation, newState, newDate, newTime, apiText);
            if (!error.isEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
                return;
            }

            Double newPm25, newPm10, newTemp, newHum;
            try {
                newPm25 = parseOptionalDouble(etPm25.getText().toString());
                newPm10 = parseOptionalDouble(etPm10.getText().toString());
                newTemp = parseOptionalDouble(etTemp.getText().toString());
                newHum = parseOptionalDouble(etHum.getText().toString());
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Enter valid numbers for optional readings", Toast.LENGTH_SHORT).show();
                return;
            }

            int newApi = Integer.parseInt(apiText);
            currentRecord.setLocationName(newLocation);
            currentRecord.setState(newState);
            currentRecord.setApiReading(newApi);
            currentRecord.setDate(newDate);
            currentRecord.setTime(newTime);
            currentRecord.setPm25(newPm25);
            currentRecord.setPm10(newPm10);
            currentRecord.setTemperatureC(newTemp);
            currentRecord.setHumidityPercent(newHum);
            currentRecord.setHazeStatus(ApiClassifier.getHazeStatus(newApi));
            currentRecord.setRecommendation(ApiClassifier.getRecommendation(newApi));

            FirebaseHelper.getInstance().updateMeasurement(recordId, currentRecord)
                    .addOnSuccessListener(unused -> {
                        displayRecordDetails();
                        Toast.makeText(this, "Record updated", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                    );
        }));

        dialog.show();
    }

    private Double parseOptionalDouble(String raw) {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.isEmpty()) return null;
        return Double.parseDouble(trimmed);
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
                    FirebaseHelper.getInstance().deleteMeasurement(recordId)
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(this, "Record deleted", Toast.LENGTH_SHORT).show();
                                finish();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Delete failed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                            );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}