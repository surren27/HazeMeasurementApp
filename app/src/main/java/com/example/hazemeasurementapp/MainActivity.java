
package com.example.hazemeasurementapp;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    private View cardMeasurement;
    private View cardDashboard;
    private View cardHistory;
    private View cardReports;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        View mainScrollView = findViewById(R.id.mainScrollView);

        int initialLeft = mainScrollView.getPaddingLeft();
        int initialTop = mainScrollView.getPaddingTop();
        int initialRight = mainScrollView.getPaddingRight();
        int initialBottom = mainScrollView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(
                mainScrollView, (view, windowInsets) -> {

                    Insets systemBars = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            initialLeft + systemBars.left,
                            initialTop + systemBars.top,
                            initialRight + systemBars.right,
                            initialBottom + systemBars.bottom
                    );

                    return windowInsets;
                }
        );

        ViewCompat.requestApplyInsets(mainScrollView);
        cardMeasurement = findViewById(R.id.cardMeasurement);
        cardDashboard = findViewById(R.id.cardDashboard);
        cardHistory = findViewById(R.id.cardHistory);
        cardReports = findViewById(R.id.cardReports);

        setupModuleNavigation();
    }

    private void setupModuleNavigation() {

        cardMeasurement.setOnClickListener(v ->
                showModuleMessage("Haze Measurement & Location"));

        cardDashboard.setOnClickListener(v ->
                showModuleMessage("Air Quality Dashboard"));

        cardHistory.setOnClickListener(v ->
                startActivity(new android.content.Intent(MainActivity.this, HazeHistoryActivity.class)));

        cardReports.setOnClickListener(v ->
                showModuleMessage("Reports & Recommendations"));
    }

    private void showModuleMessage(String moduleName) {

        Toast.makeText(
                this,
                moduleName + " module is not integrated yet.",
                Toast.LENGTH_SHORT
        ).show();
    }
}
