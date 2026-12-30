package com.example.hazemeasurementapp;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hazemeasurementapp.adapters.LocationAdapter;
import com.example.hazemeasurementapp.models.LocationOption;
import com.example.hazemeasurementapp.utils.ApimsApiClient;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LocationPickerActivity extends AppCompatActivity {

    public static final String EXTRA_LOCATION_NAME = "extra_location_name";
    public static final String EXTRA_STATE_NAME = "extra_state_name";
    public static final String EXTRA_IS_LIVE_STATION = "extra_is_live_station";
    public static final String EXTRA_STATION_ID = "extra_station_id";
    public static final String EXTRA_STATION_NAME = "extra_station_name";
    public static final String EXTRA_API_READING = "extra_api_reading";
    public static final String EXTRA_API_STATUS = "extra_api_status";
    public static final String EXTRA_SOURCE_TIMESTAMP = "extra_source_timestamp";
    public static final String EXTRA_DATA_SOURCE = "extra_data_source";
    public static final String EXTRA_LATITUDE = "extra_latitude";
    public static final String EXTRA_LONGITUDE = "extra_longitude";

    private View rootLayout;
    private View headerLayout;
    private EditText etSearchLocation;
    private RecyclerView rvLocationList;
    private ProgressBar progressStations;
    private TextView tvSourceStatus;
    private TextView tvEmptyState;
    private MaterialButton btnLiveStations;
    private MaterialButton btnSampleLocations;

    private LocationAdapter adapter;
    private boolean showingLiveStations = true;
    private boolean closing = false;
    private boolean loadingStations = false;
    private final List<LocationOption> liveStations = new ArrayList<>();
    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_location_picker);

        rootLayout = findViewById(R.id.locationPickerRoot);
        headerLayout = findViewById(R.id.locationPickerHeader);
        ImageButton btnBack = findViewById(R.id.btnBack);
        etSearchLocation = findViewById(R.id.etSearchLocation);
        rvLocationList = findViewById(R.id.rvLocationList);
        progressStations = findViewById(R.id.progressStations);
        tvSourceStatus = findViewById(R.id.tvSourceStatus);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        btnLiveStations = findViewById(R.id.btnLiveStations);
        btnSampleLocations = findViewById(R.id.btnSampleLocations);

        setupSafeInsets();
        rvLocationList.setLayoutManager(new LinearLayoutManager(this));
        btnBack.setOnClickListener(v -> closePicker());
        btnLiveStations.setOnClickListener(v -> showLiveMode());
        btnSampleLocations.setOnClickListener(v -> showSampleMode());

        etSearchLocation.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (adapter != null) {
                    adapter.getFilter().filter(s, countAfterFilter -> updateEmptyState(countAfterFilter));
                }
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { closePicker(); }
        });

        showLiveMode();
    }

    private void setupSafeInsets() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat controller =
                new WindowInsetsControllerCompat(getWindow(), rootLayout);
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);

        int rootLeft = rootLayout.getPaddingLeft();
        int rootRight = rootLayout.getPaddingRight();
        int rootBottom = rootLayout.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(rootLeft + bars.left, 0, rootRight + bars.right,
                    rootBottom + bars.bottom);
            return insets;
        });

        int headerTop = headerLayout.getPaddingTop();
        int headerLeft = headerLayout.getPaddingLeft();
        int headerRight = headerLayout.getPaddingRight();
        int headerBottom = headerLayout.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(headerLayout, (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.statusBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(headerLeft + bars.left, headerTop + bars.top,
                    headerRight + bars.right, headerBottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(rootLayout);
    }

    private void showLiveMode() {
        showingLiveStations = true;
        btnLiveStations.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(getColor(R.color.deep_teal)));
        btnLiveStations.setTextColor(getColor(R.color.surface_white));
        btnSampleLocations.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(getColor(R.color.surface_white)));
        btnSampleLocations.setTextColor(getColor(R.color.deep_teal));
        etSearchLocation.setHint("Search DOE station, city, state or station ID...");
        etSearchLocation.setText("");
        displayLocations(liveStations);
        loadLiveStations();
    }

    private void showSampleMode() {
        showingLiveStations = false;
        btnSampleLocations.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(getColor(R.color.deep_teal)));
        btnSampleLocations.setTextColor(getColor(R.color.surface_white));
        btnLiveStations.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(getColor(R.color.surface_white)));
        btnLiveStations.setTextColor(getColor(R.color.deep_teal));
        etSearchLocation.setHint("Search sample city or state...");
        etSearchLocation.setText("");
        tvSourceStatus.setText("Manual / sample mode · Enter the API reading on the measurement form.");
        progressStations.setVisibility(View.GONE);
        displayLocations(getSampleLocations());
    }

    private void loadLiveStations() {
        if (!showingLiveStations || loadingStations) return;
        loadingStations = true;
        progressStations.setVisibility(View.VISIBLE);
        tvEmptyState.setVisibility(View.GONE);
        tvSourceStatus.setText("Connecting to the DOE APIMS public station feed...");
        rvLocationList.setVisibility(View.INVISIBLE);

        networkExecutor.execute(() -> {
            try {
                List<LocationOption> result = ApimsApiClient.fetchActiveStations();
                mainHandler.post(() -> {
                    loadingStations = false;
                    if (isFinishing() || isDestroyed() || !showingLiveStations) return;
                    liveStations.clear();
                    liveStations.addAll(result);
                    progressStations.setVisibility(View.GONE);
                    rvLocationList.setVisibility(View.VISIBLE);
                    tvSourceStatus.setText("DOE APIMS · " + liveStations.size()
                            + " active stations · Live feed retrieved successfully.");
                    displayLocations(liveStations);
                });
            } catch (Exception exception) {
                mainHandler.post(() -> {
                    loadingStations = false;
                    if (isFinishing() || isDestroyed() || !showingLiveStations) return;
                    progressStations.setVisibility(View.GONE);
                    rvLocationList.setVisibility(View.VISIBLE);
                    if (!liveStations.isEmpty()) {
                        tvSourceStatus.setText("Live refresh failed. Showing the last retrieved DOE APIMS readings; check your connection and tap Live DOE Stations to retry.");
                        displayLocations(liveStations);
                    } else {
                        tvSourceStatus.setText("DOE APIMS is unavailable. Check your internet connection or use Sample / Manual.");
                        tvEmptyState.setText("Unable to retrieve live station data.\n\nTap Live DOE Stations to retry, or choose Sample / Manual to continue testing.");
                        tvEmptyState.setVisibility(View.VISIBLE);
                    }
                    Toast.makeText(this, "Could not load DOE APIMS: "
                            + exception.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void displayLocations(List<LocationOption> locations) {
        adapter = new LocationAdapter(locations, this::returnSelectedLocation);
        rvLocationList.setAdapter(adapter);
        updateEmptyState(locations.size());
    }

    private void updateEmptyState(int count) {
        if (count == 0 && progressStations.getVisibility() != View.VISIBLE) {
            tvEmptyState.setText(showingLiveStations
                    ? "No matching DOE stations. Try another search or use Sample / Manual."
                    : "No matching sample locations. Try another city or state.");
            tvEmptyState.setVisibility(View.VISIBLE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
        }
    }

    private void returnSelectedLocation(LocationOption location) {
        if (location == null || closing) return;

        Intent result = new Intent();
        result.putExtra(EXTRA_LOCATION_NAME, location.getLocationName());
        result.putExtra(EXTRA_STATE_NAME, location.getState());
        result.putExtra(EXTRA_IS_LIVE_STATION, location.isLiveData());

        if (location.isLiveData()) {
            result.putExtra(EXTRA_STATION_ID, location.getStationId());
            result.putExtra(EXTRA_STATION_NAME, location.getStationName());
            result.putExtra(EXTRA_API_READING, location.getApiReading());
            result.putExtra(EXTRA_API_STATUS, location.getApiStatus());
            result.putExtra(EXTRA_SOURCE_TIMESTAMP, location.getSourceTimestamp());
            result.putExtra(EXTRA_DATA_SOURCE, ApimsApiClient.SOURCE_NAME);
            if (location.getLatitude() != null) {
                result.putExtra(EXTRA_LATITUDE, location.getLatitude());
            }
            if (location.getLongitude() != null) {
                result.putExtra(EXTRA_LONGITUDE, location.getLongitude());
            }
        }

        closing = true;
        setResult(RESULT_OK, result);
        finish();
        overridePendingTransition(0, 0);
    }

    private void closePicker() {
        if (closing || isFinishing()) return;
        closing = true;
        setResult(RESULT_CANCELED);
        finish();
        overridePendingTransition(0, 0);
    }

    private List<LocationOption> getSampleLocations() {
        List<LocationOption> list = new ArrayList<>();
        list.add(new LocationOption("Kuantan", "Pahang"));
        list.add(new LocationOption("Pekan", "Pahang"));
        list.add(new LocationOption("Mersing", "Johor"));
        list.add(new LocationOption("Kuala Lumpur", "W.P. Kuala Lumpur"));
        list.add(new LocationOption("Georgetown", "Penang"));
        list.add(new LocationOption("Ipoh", "Perak"));
        list.add(new LocationOption("Shah Alam", "Selangor"));
        list.add(new LocationOption("Seremban", "Negeri Sembilan"));
        list.add(new LocationOption("Melaka", "Melaka"));
        list.add(new LocationOption("Johor Bahru", "Johor"));
        list.add(new LocationOption("Alor Setar", "Kedah"));
        list.add(new LocationOption("Kangar", "Perlis"));
        list.add(new LocationOption("Kota Bharu", "Kelantan"));
        list.add(new LocationOption("Kuala Terengganu", "Terengganu"));
        list.add(new LocationOption("Kota Kinabalu", "Sabah"));
        list.add(new LocationOption("Kuching", "Sarawak"));
        list.add(new LocationOption("Miri", "Sarawak"));
        list.add(new LocationOption("Sandakan", "Sabah"));
        list.add(new LocationOption("Tawau", "Sabah"));
        list.add(new LocationOption("Labuan", "W.P. Labuan"));
        return list;
    }

    @Override
    protected void onDestroy() {
        networkExecutor.shutdownNow();
        super.onDestroy();
    }
}
