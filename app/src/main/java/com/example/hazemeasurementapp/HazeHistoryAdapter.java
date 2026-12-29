package com.example.hazemeasurementapp;

import android.content.Context;
import androidx.core.content.ContextCompat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
public class HazeHistoryAdapter extends RecyclerView.Adapter<HazeHistoryAdapter.ViewHolder> {
    public static class HazeItem {
        public String recordID;
        public String locationName;
        public String state;
        public String date;
        public String time;
        public int apiReading;
        public String hazeStatus;
        public int daysAgo; // Used for 1 Day / 7 Days / 1 Month demo filtering

        public HazeItem(String recordID, String locationName, String state,
                        String date, String time, int apiReading, String hazeStatus, int daysAgo) {
            this.recordID = recordID;
            this.locationName = locationName;
            this.state = state;
            this.date = date;
            this.time = time;
            this.apiReading = apiReading;
            this.hazeStatus = hazeStatus;
            this.daysAgo = daysAgo;
        }
    }

    public interface OnItemClickListener {
        void onItemClick(HazeItem item);
    }

    private final List<HazeItem> recordList;
    private final OnItemClickListener listener;

    public HazeHistoryAdapter(List<HazeItem> recordList, OnItemClickListener listener) {
        this.recordList = recordList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.items_haze_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HazeItem item = recordList.get(position);

        holder.tvItemLocation.setText(item.locationName + ", " + item.state);
        holder.tvItemDateTime.setText(item.date + " (" + item.time + ")");
        holder.tvItemApi.setText("API " + item.apiReading);
        holder.tvItemStatus.setText(item.hazeStatus);
        holder.tvItemStatus.setTextColor(getStatusColor(holder.itemView.getContext(), item.apiReading));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return recordList.size();
    }

    public static int getStatusColor(Context context, int api) {
        int colorApi;
        if (api < 0) {
            colorApi = R.color.api_invalid;
        }
        else if (api <= 50) {
            colorApi = R.color.api_good;
        }
        else if (api <= 100) {
            colorApi = R.color.api_moderate;
        }
        else if (api <= 200) {
            colorApi = R.color.api_unhealthy;
        }
        else if (api <= 300) {
            colorApi = R.color.api_very_unhealthy;
        }
        else {
            colorApi = R.color.api_hazardous;
        }
        return ContextCompat.getColor(context, colorApi);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvItemLocation, tvItemDateTime, tvItemApi, tvItemStatus;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvItemLocation = itemView.findViewById(R.id.tvItemLocation);
            tvItemDateTime = itemView.findViewById(R.id.tvItemDateTime);
            tvItemApi = itemView.findViewById(R.id.tvItemApi);
            tvItemStatus = itemView.findViewById(R.id.tvItemStatus);
        }
    }
}
