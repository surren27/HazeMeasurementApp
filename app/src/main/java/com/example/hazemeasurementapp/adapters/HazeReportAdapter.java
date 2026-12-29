package com.example.hazemeasurementapp.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hazemeasurementapp.R;
import com.example.hazemeasurementapp.models.HazeMeasurement;
import com.example.hazemeasurementapp.utils.ApiClassifier;
import com.example.hazemeasurementapp.utils.ReportAnalyticsHelper;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView Adapter for HazeReportActivity displaying historical haze records
 * with color-coded DOE status badges and optional supplementary sensor context.
 */
public class HazeReportAdapter extends RecyclerView.Adapter<HazeReportAdapter.ReportViewHolder> {

    public interface OnReportItemClickListener {
        void onReportItemClick(HazeMeasurement measurement);
    }

    private final List<HazeMeasurement> items;
    private final OnReportItemClickListener listener;

    public HazeReportAdapter(List<HazeMeasurement> items, OnReportItemClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ReportViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_haze_report, parent, false);
        return new ReportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReportViewHolder holder, int position) {
        HazeMeasurement item = items.get(position);
        Context context = holder.itemView.getContext();

        int api = ReportAnalyticsHelper.safeApi(item);
        String status = (item.getHazeStatus() != null && !item.getHazeStatus().trim().isEmpty())
                ? item.getHazeStatus()
                : ApiClassifier.getHazeStatus(api);

        String recordId = item.getRecordID() != null && !item.getRecordID().trim().isEmpty()
                ? item.getRecordID()
                : ("#" + (position + 1));
        if (recordId.length() > 8) {
            recordId = recordId.substring(0, 8);
        }

        holder.tvReportItemId.setText(recordId);
        holder.tvReportItemLocation.setText(ReportAnalyticsHelper.formatFullLocation(item));
        holder.tvReportItemDateTime.setText(ReportAnalyticsHelper.formatDateTime(item));
        holder.tvReportItemApi.setText("API " + api);
        holder.tvReportItemStatus.setText(status);

        int badgeColor = ContextCompat.getColor(context, ApiClassifier.getStatusColor(api));
        int badgeTextColor = ContextCompat.getColor(
                context, ReportAnalyticsHelper.getBadgeTextColorRes(api));
        holder.cardReportItemBadge.setCardBackgroundColor(badgeColor);
        holder.tvReportItemStatus.setTextColor(badgeTextColor);

        // Optional supplementary environmental context (ambient light / pressure)
        List<String> envParts = new ArrayList<>();
        if (item.getAmbientLightLux() != null) {
            envParts.add(String.format(Locale.US, "%.0f lx", item.getAmbientLightLux()));
        }
        if (item.getAtmosphericPressureHpa() != null) {
            envParts.add(String.format(Locale.US, "%.1f hPa", item.getAtmosphericPressureHpa()));
        }
        if (envParts.isEmpty()) {
            holder.tvReportItemSensorContext.setVisibility(View.GONE);
        } else {
            holder.tvReportItemSensorContext.setVisibility(View.VISIBLE);
            StringBuilder sb = new StringBuilder("Env Context: ");
            for (int i = 0; i < envParts.size(); i++) {
                if (i > 0) {
                    sb.append(" • ");
                }
                sb.append(envParts.get(i));
            }
            holder.tvReportItemSensorContext.setText(sb.toString());
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onReportItemClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class ReportViewHolder extends RecyclerView.ViewHolder {
        final TextView tvReportItemId;
        final TextView tvReportItemLocation;
        final TextView tvReportItemDateTime;
        final TextView tvReportItemSensorContext;
        final TextView tvReportItemApi;
        final TextView tvReportItemStatus;
        final MaterialCardView cardReportItemBadge;

        ReportViewHolder(@NonNull View itemView) {
            super(itemView);
            tvReportItemId = itemView.findViewById(R.id.tvReportItemId);
            tvReportItemLocation = itemView.findViewById(R.id.tvReportItemLocation);
            tvReportItemDateTime = itemView.findViewById(R.id.tvReportItemDateTime);
            tvReportItemSensorContext = itemView.findViewById(R.id.tvReportItemSensorContext);
            tvReportItemApi = itemView.findViewById(R.id.tvReportItemApi);
            tvReportItemStatus = itemView.findViewById(R.id.tvReportItemStatus);
            cardReportItemBadge = itemView.findViewById(R.id.cardReportItemBadge);
        }
    }
}
