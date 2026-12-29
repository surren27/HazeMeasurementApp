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
import com.example.hazemeasurementapp.models.ComparisonRowItem;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

/**
 * RecyclerView Adapter for ApiComparisonActivity showing consecutive chronological
 * or location-based API differences (+ / - delta and DOE status transitions).
 */
public class ApiComparisonAdapter
        extends RecyclerView.Adapter<ApiComparisonAdapter.ComparisonViewHolder> {

    public interface OnComparisonRowClickListener {
        void onComparisonRowClick(ComparisonRowItem item);
    }

    private final List<ComparisonRowItem> items;
    private final OnComparisonRowClickListener listener;

    public ApiComparisonAdapter(
            List<ComparisonRowItem> items,
            OnComparisonRowClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ComparisonViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_api_comparison, parent, false);
        return new ComparisonViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ComparisonViewHolder holder, int position) {
        ComparisonRowItem item = items.get(position);
        Context context = holder.itemView.getContext();

        holder.tvCompItemTitle.setText(item.getComparisonTitle());
        holder.tvCompItemSubtitle.setText(item.getComparisonSubtitle());
        holder.tvCompItemTransition.setText(item.getStatusTransition());

        int delta = item.getDeltaApi();
        String deltaText;
        int badgeColorRes;

        if (delta > 0) {
            deltaText = "+" + delta + " API";
            badgeColorRes = delta >= 50 ? R.color.api_very_unhealthy : R.color.api_unhealthy;
        } else if (delta < 0) {
            deltaText = delta + " API";
            badgeColorRes = R.color.api_good;
        } else {
            deltaText = "0 API";
            badgeColorRes = R.color.forest_teal;
        }

        holder.tvCompItemDelta.setText(deltaText);
        holder.cardCompItemDelta.setCardBackgroundColor(
                ContextCompat.getColor(context, badgeColorRes)
        );
        holder.tvCompItemDelta.setTextColor(
                ContextCompat.getColor(context, R.color.surface_white)
        );

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onComparisonRowClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class ComparisonViewHolder extends RecyclerView.ViewHolder {
        final TextView tvCompItemTitle;
        final TextView tvCompItemSubtitle;
        final TextView tvCompItemTransition;
        final TextView tvCompItemDelta;
        final MaterialCardView cardCompItemDelta;

        ComparisonViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCompItemTitle = itemView.findViewById(R.id.tvCompItemTitle);
            tvCompItemSubtitle = itemView.findViewById(R.id.tvCompItemSubtitle);
            tvCompItemTransition = itemView.findViewById(R.id.tvCompItemTransition);
            tvCompItemDelta = itemView.findViewById(R.id.tvCompItemDelta);
            cardCompItemDelta = itemView.findViewById(R.id.cardCompItemDelta);
        }
    }
}
