package com.example.hazemeasurementapp.adapters;

import android.content.Context;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hazemeasurementapp.R;
import com.example.hazemeasurementapp.models.DoeCategoryGuide;
import com.example.hazemeasurementapp.utils.ApiClassifier;
import com.example.hazemeasurementapp.utils.ReportAnalyticsHelper;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

/**
 * RecyclerView Adapter for HazeRecommendationActivity displaying all 5 official
 * Malaysian DOE API categories and visually highlighting the active reading's category.
 */
public class RecommendationGuideAdapter
        extends RecyclerView.Adapter<RecommendationGuideAdapter.GuideViewHolder> {

    private final List<DoeCategoryGuide> categories;
    private int activeApiReading = -1;

    public RecommendationGuideAdapter(List<DoeCategoryGuide> categories) {
        this.categories = categories;
    }

    public void setActiveApiReading(int activeApiReading) {
        this.activeApiReading = activeApiReading;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GuideViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recommendation_guide, parent, false);
        return new GuideViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GuideViewHolder holder, int position) {
        DoeCategoryGuide category = categories.get(position);
        Context context = holder.itemView.getContext();

        int repApi = category.getRepresentativeApi();
        int badgeColor = ContextCompat.getColor(context, ApiClassifier.getStatusColor(repApi));
        int badgeTextColor = ContextCompat.getColor(
                context, ReportAnalyticsHelper.getBadgeTextColorRes(repApi));

        holder.cardGuideBadge.setCardBackgroundColor(badgeColor);
        holder.tvGuideStatus.setText(category.getStatusName());
        holder.tvGuideStatus.setTextColor(badgeTextColor);

        holder.tvGuideRange.setText(category.getRangeLabel());
        holder.tvGuideOfficial.setText(category.getOfficialRecommendation());
        holder.tvGuideTips.setText(category.getPracticalTips());

        boolean isActive = category.matchesApi(activeApiReading);
        holder.tvGuideActiveTag.setVisibility(isActive ? View.VISIBLE : View.GONE);

        int strokePx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                isActive ? 2f : 1f,
                context.getResources().getDisplayMetrics()
        );
        holder.cardGuideContainer.setStrokeWidth(strokePx);
        holder.cardGuideContainer.setStrokeColor(ContextCompat.getColor(
                context,
                isActive ? R.color.forest_teal : R.color.card_divider
        ));
        holder.cardGuideContainer.setCardBackgroundColor(ContextCompat.getColor(
                context,
                isActive ? R.color.teal_tint_bg : R.color.surface_white
        ));
    }

    @Override
    public int getItemCount() {
        return categories != null ? categories.size() : 0;
    }

    static class GuideViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView cardGuideContainer;
        final MaterialCardView cardGuideBadge;
        final TextView tvGuideStatus;
        final TextView tvGuideRange;
        final TextView tvGuideActiveTag;
        final TextView tvGuideOfficial;
        final TextView tvGuideTips;

        GuideViewHolder(@NonNull View itemView) {
            super(itemView);
            cardGuideContainer = itemView.findViewById(R.id.cardGuideContainer);
            cardGuideBadge = itemView.findViewById(R.id.cardGuideBadge);
            tvGuideStatus = itemView.findViewById(R.id.tvGuideStatus);
            tvGuideRange = itemView.findViewById(R.id.tvGuideRange);
            tvGuideActiveTag = itemView.findViewById(R.id.tvGuideActiveTag);
            tvGuideOfficial = itemView.findViewById(R.id.tvGuideOfficial);
            tvGuideTips = itemView.findViewById(R.id.tvGuideTips);
        }
    }
}
