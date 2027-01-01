package com.example.hazemeasurementapp.adapters;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hazemeasurementapp.R;
import com.example.hazemeasurementapp.models.LocationOption;
import com.example.hazemeasurementapp.utils.ApiClassifier;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LocationAdapter extends RecyclerView.Adapter<LocationAdapter.ViewHolder>
        implements Filterable {

    private final List<LocationOption> originalList;
    private List<LocationOption> filteredList;
    private final OnLocationClickListener listener;

    public interface OnLocationClickListener {
        void onLocationClick(LocationOption location);
    }

    public LocationAdapter(List<LocationOption> locations, OnLocationClickListener listener) {
        this.originalList = new ArrayList<>(locations);
        this.filteredList = new ArrayList<>(locations);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_location, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LocationOption item = filteredList.get(position);

        if (item.isLiveData()) {
            holder.tvCityName.setText(item.getStationName());
            holder.tvStateName.setText(item.getLocationName() + ", " + item.getState());
            holder.tvApiBadge.setVisibility(View.VISIBLE);
            int api = item.getApiReading() == null ? -1 : item.getApiReading();
            holder.tvApiBadge.setText("API " + api + " · " + item.getApiStatus());
            int badgeColor = ContextCompat.getColor(
                    holder.itemView.getContext(), ApiClassifier.getStatusColor(api));
            GradientDrawable badge = new GradientDrawable();
            badge.setColor(badgeColor);
            badge.setCornerRadius(dp(holder.itemView, 18));
            holder.tvApiBadge.setBackground(badge);
            holder.tvApiBadge.setTextColor(api > 50 && api <= 100
                    ? Color.rgb(23, 42, 42) : Color.WHITE);
            holder.tvCoordStatus.setText("DOE APIMS · Station " + item.getStationId());
            holder.tvStationTimestamp.setVisibility(View.VISIBLE);
            holder.tvStationTimestamp.setText("Updated: " + formatTimestamp(item.getSourceTimestamp()));
        } else {
            holder.tvCityName.setText(item.getLocationName());
            holder.tvStateName.setText(item.getState());
            holder.tvApiBadge.setVisibility(View.GONE);
            holder.tvCoordStatus.setText("Manual / sample location · Enter API reading on the form");
            holder.tvStationTimestamp.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onLocationClick(item);
        });
    }

    private static float dp(View view, float value) {
        return value * view.getResources().getDisplayMetrics().density;
    }

    private String formatTimestamp(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "Not provided by source";
        try {
            SimpleDateFormat input = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            Date date = input.parse(raw);
            if (date != null) {
                return new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(date);
            }
        } catch (ParseException ignored) {
        }
        return raw.replace('T', ' ');
    }

    @Override
    public int getItemCount() {
        return filteredList.size();
    }

    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                List<LocationOption> filtered = new ArrayList<>();
                String query = constraint == null ? "" : constraint.toString().trim().toLowerCase(Locale.ROOT);
                for (LocationOption item : originalList) {
                    String city = safe(item.getLocationName()).toLowerCase(Locale.ROOT);
                    String state = safe(item.getState()).toLowerCase(Locale.ROOT);
                    String station = safe(item.getStationName()).toLowerCase(Locale.ROOT);
                    String stationId = safe(item.getStationId()).toLowerCase(Locale.ROOT);
                    if (query.isEmpty() || city.contains(query) || state.contains(query)
                            || station.contains(query) || stationId.contains(query)) {
                        filtered.add(item);
                    }
                }
                FilterResults results = new FilterResults();
                results.values = filtered;
                results.count = filtered.size();
                return results;
            }

            @SuppressWarnings("unchecked")
            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                filteredList = (List<LocationOption>) results.values;
                notifyDataSetChanged();
            }
        };
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvCityName;
        final TextView tvStateName;
        final TextView tvCoordStatus;
        final TextView tvApiBadge;
        final TextView tvStationTimestamp;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCityName = itemView.findViewById(R.id.tvCityName);
            tvStateName = itemView.findViewById(R.id.tvStateName);
            tvCoordStatus = itemView.findViewById(R.id.tvCoordStatus);
            tvApiBadge = itemView.findViewById(R.id.tvApiBadge);
            tvStationTimestamp = itemView.findViewById(R.id.tvStationTimestamp);
        }
    }
}
