package com.example.hazemeasurementapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hazemeasurementapp.adapters.LocationAdapter;
import com.example.hazemeasurementapp.models.LocationOption;

import java.util.ArrayList;
import java.util.List;

public class LocationPickerActivity extends AppCompatActivity {

    public static final String EXTRA_LOCATION_NAME =
            "extra_location_name";

    public static final String EXTRA_STATE_NAME =
            "extra_state_name";

    private LocationAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_location_picker);

        ImageButton btnBack = findViewById(R.id.btnBack);
        EditText etSearchLocation =
                findViewById(R.id.etSearchLocation);
        RecyclerView rvLocationList =
                findViewById(R.id.rvLocationList);

        btnBack.setEnabled(true);
        btnBack.setClickable(true);

        btnBack.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });

        List<LocationOption> locationList =
                getMalaysianLocations();

        adapter = new LocationAdapter(locationList, location -> {

            Intent intent = new Intent();

            intent.putExtra(
                    EXTRA_LOCATION_NAME,
                    location.getLocationName()
            );

            intent.putExtra(
                    EXTRA_STATE_NAME,
                    location.getState()
            );

            setResult(RESULT_OK, intent);
            finish();
        });

        rvLocationList.setLayoutManager(
                new LinearLayoutManager(this)
        );

        rvLocationList.setAdapter(adapter);

        etSearchLocation.addTextChangedListener(
                new TextWatcher() {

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

                        adapter.getFilter().filter(s);
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                    }
                }
        );
    }

    private List<LocationOption> getMalaysianLocations() {

        List<LocationOption> list = new ArrayList<>();

        list.add(new LocationOption("Kuantan", "Pahang"));
        list.add(new LocationOption("Pekan", "Pahang"));
        list.add(new LocationOption("Mersing", "Johor"));
        list.add(new LocationOption("W.P. Kuala Lumpur",
                "W.P. Kuala Lumpur"));
        list.add(new LocationOption("Georgetown", "Penang"));
        list.add(new LocationOption("Ipoh", "Perak"));
        list.add(new LocationOption("Shah Alam", "Selangor"));
        list.add(new LocationOption("Seremban", "Negeri Sembilan"));
        list.add(new LocationOption("Melaka", "Melaka"));
        list.add(new LocationOption("Johor Bahru", "Johor"));
        list.add(new LocationOption("Alor Setar", "Kedah"));
        list.add(new LocationOption("Kangar", "Perlis"));
        list.add(new LocationOption("Kota Bharu", "Kelantan"));
        list.add(new LocationOption("Kuala Terengganu",
                "Terengganu"));
        list.add(new LocationOption("Kota Kinabalu", "Sabah"));
        list.add(new LocationOption("Kuching", "Sarawak"));
        list.add(new LocationOption("Miri", "Sarawak"));
        list.add(new LocationOption("Sandakan", "Sabah"));
        list.add(new LocationOption("Tawau", "Sabah"));
        list.add(new LocationOption("W.P. Labuan", "W.P. Labuan"));

        return list;
    }
}
