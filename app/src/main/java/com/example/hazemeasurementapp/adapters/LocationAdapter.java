package com.example.hazemeasurementapp.adapters;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hazemeasurementapp.R;
import com.example.hazemeasurementapp.models.LocationOption;

import java.util.ArrayList;
import java.util.List;

public class LocationAdapter extends RecyclerView.Adapter<LocationAdapter.ViewHolder>
        implements Filterable {

    private final List<LocationOption> originalList;
    private List<LocationOption> filteredList;
    private final OnLocationClickListener listener;

    public interface OnLocationClickListener {
        void onLocationClick(LocationOption location);
    }

    public LocationAdapter(
            List<LocationOption> locationList,
            OnLocationClickListener listener) {

        this.originalList = new ArrayList<>(locationList);
        this.filteredList = new ArrayList<>(locationList);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_location, parent, false);

        return new ViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder,
            int position) {

        LocationOption location = filteredList.get(position);

        holder.tvCityName.setText(location.getLocationName());
        holder.tvStateName.setText(location.getState());

        if (location.hasVerifiedCoordinates()) {

            holder.tvCoordStatus.setText(
                    "GPS Verified • " +
                            location.getLatitude() + ", " +
                            location.getLongitude()
            );

        } else {

            holder.tvCoordStatus.setText(
                    "Manual location • coordinates not copied from GPS"
            );
        }

        holder.itemView.setOnClickListener(v -> {

            if (listener != null) {
                listener.onLocationClick(location);
            }
        });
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

                if (constraint == null || constraint.length() == 0) {

                    filtered.addAll(originalList);

                } else {

                    String filterPattern =
                            constraint.toString().toLowerCase().trim();

                    for (LocationOption item : originalList) {

                        String city = item.getLocationName() == null
                                ? ""
                                : item.getLocationName().toLowerCase();

                        String state = item.getState() == null
                                ? ""
                                : item.getState().toLowerCase();

                        if (city.contains(filterPattern) ||
                                state.contains(filterPattern)) {

                            filtered.add(item);
                        }
                    }
                }

                FilterResults results = new FilterResults();
                results.values = filtered;

                return results;
            }

            @SuppressLint("NotifyDataSetChanged")
            @SuppressWarnings("unchecked")
            @Override
            protected void publishResults(
                    CharSequence constraint,
                    FilterResults results) {

                filteredList = (List<LocationOption>) results.values;
                notifyDataSetChanged();
            }
        };
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        TextView tvCityName;
        TextView tvStateName;
        TextView tvCoordStatus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            tvCityName = itemView.findViewById(R.id.tvCityName);
            tvStateName = itemView.findViewById(R.id.tvStateName);
            tvCoordStatus = itemView.findViewById(R.id.tvCoordStatus);
        }
    }
}
