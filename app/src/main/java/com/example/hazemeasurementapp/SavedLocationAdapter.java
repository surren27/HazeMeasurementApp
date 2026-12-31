package com.example.hazemeasurementapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hazemeasurementapp.models.HazeMeasurement;
import com.example.hazemeasurementapp.models.SavedLocation;
import com.example.hazemeasurementapp.utils.ApiClassifier;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SavedLocationAdapter
        extends RecyclerView.Adapter<SavedLocationAdapter.LocationViewHolder> {

    public interface OnLocationActionListener {
        void onEdit(SavedLocation location);
        void onDelete(SavedLocation location);
        void onViewDashboard(SavedLocation location);
    }

    private final List<SavedLocation> locationList;
    private final Map<String, HazeMeasurement> latestMeasurements;
    private final OnLocationActionListener listener;

    public SavedLocationAdapter(
            List<SavedLocation> locationList,
            Map<String, HazeMeasurement> latestMeasurements,
            OnLocationActionListener listener) {

        this.locationList = locationList;
        this.latestMeasurements = latestMeasurements;
        this.listener = listener;
    }

    @NonNull
    @Override
    public LocationViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_saved_location, parent, false);

        return new LocationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull LocationViewHolder holder,
            int position) {

        SavedLocation location = locationList.get(position);

        holder.tvLocationName.setText(location.getLocationName());
        holder.tvLocationState.setText(location.getState());

        String key = SavedLocationsActivity.locationKey(
                location.getLocationName(),
                location.getState()
        );

        HazeMeasurement measurement = latestMeasurements.get(key);

        if (measurement == null ||
                measurement.getApiReading() == null ||
                measurement.getApiReading() < 0 ||
                measurement.getApiReading() > 500) {

            holder.tvApi.setText("--");
            holder.tvApiStatus.setText("No Data");

            holder.tvApiStatus.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            ContextCompat.getColor(
                                    holder.itemView.getContext(),
                                    R.color.api_invalid
                            )
                    )
            );

            holder.tvApiStatus.setTextColor(
                    ContextCompat.getColor(
                            holder.itemView.getContext(),
                            R.color.surface_white
                    )
            );

            holder.tvUpdated.setText("No API record available");

        } else {

            int api = measurement.getApiReading();

            String status = ApiClassifier.getHazeStatus(api);

            holder.tvApi.setText(String.valueOf(api));
            holder.tvApiStatus.setText(status);

            int statusColor = ContextCompat.getColor(
                    holder.itemView.getContext(),
                    ApiClassifier.getStatusColor(api)
            );

            holder.tvApiStatus.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(statusColor)
            );

            int textColor = (api >= 51 && api <= 100)
                    ? R.color.dark_text
                    : R.color.surface_white;

            holder.tvApiStatus.setTextColor(
                    ContextCompat.getColor(
                            holder.itemView.getContext(),
                            textColor
                    )
            );

            String date = measurement.getDate();
            String time = measurement.getTime();

            String updatedText = "Latest measurement";

            if (date != null && !date.trim().isEmpty()) {
                updatedText = "Updated: " + date;

                if (time != null && !time.trim().isEmpty()) {
                    updatedText += " · " + time;
                }

            } else if (measurement.getCreatedAt() != null) {

                SimpleDateFormat formatter =
                        new SimpleDateFormat(
                                "dd MMM yyyy, hh:mm a",
                                Locale.getDefault()
                        );

                updatedText = "Updated: " +
                        formatter.format(
                                new Date(measurement.getCreatedAt())
                        );
            }

            holder.tvUpdated.setText(updatedText);
        }

        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEdit(location);
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDelete(location);
            }
        });

        holder.btnViewDashboard.setOnClickListener(v -> {
            if (listener != null) {
                listener.onViewDashboard(location);
            }
        });
    }

    @Override
    public int getItemCount() {
        return locationList.size();
    }

    static class LocationViewHolder extends RecyclerView.ViewHolder {

        TextView tvLocationName;
        TextView tvLocationState;
        TextView tvApi;
        TextView tvApiStatus;
        TextView tvUpdated;

        MaterialButton btnEdit;
        MaterialButton btnDelete;
        MaterialButton btnViewDashboard;

        LocationViewHolder(@NonNull View itemView) {
            super(itemView);

            tvLocationName =
                    itemView.findViewById(R.id.tvSavedLocationName);

            tvLocationState =
                    itemView.findViewById(R.id.tvSavedLocationState);

            tvApi =
                    itemView.findViewById(R.id.tvSavedApi);

            tvApiStatus =
                    itemView.findViewById(R.id.tvSavedApiStatus);

            tvUpdated =
                    itemView.findViewById(R.id.tvSavedUpdated);

            btnEdit =
                    itemView.findViewById(R.id.btnEditLocation);

            btnDelete =
                    itemView.findViewById(R.id.btnDeleteLocation);

            btnViewDashboard =
                    itemView.findViewById(R.id.btnViewDashboard);
        }
    }
}
