package com.example.hazemeasurementapp.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.hazemeasurementapp.R;
import com.example.hazemeasurementapp.models.HazeMeasurement;
import com.example.hazemeasurementapp.utils.ApiClassifier;
import com.example.hazemeasurementapp.utils.ReportAnalyticsHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom lightweight Android Canvas View for plotting Malaysian DOE API readings
 * across historical records without requiring external chart dependencies.
 */
public class ApiChartView extends View {

    private static final int MAX_VISIBLE_BARS = 8;

    private final List<HazeMeasurement> chartRecords = new ArrayList<>();

    private Paint barPaint;
    private Paint gridPaint;
    private Paint axisPaint;
    private Paint axisTextPaint;
    private Paint valueTextPaint;
    private Paint labelTextPaint;
    private Paint emptyTextPaint;
    private Paint trendLinePaint;
    private Paint trendDotPaint;
    private final RectF barRect = new RectF();

    public ApiChartView(Context context) {
        super(context);
        initPaints();
    }

    public ApiChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        initPaints();
    }

    public ApiChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initPaints();
    }

    private void initPaints() {
        Context ctx = getContext();

        barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        barPaint.setStyle(Paint.Style.FILL);

        gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(dp(1f));
        gridPaint.setColor(ContextCompat.getColor(ctx, R.color.card_divider));
        gridPaint.setPathEffect(new DashPathEffect(new float[]{dp(4f), dp(4f)}, 0));

        axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        axisPaint.setStyle(Paint.Style.STROKE);
        axisPaint.setStrokeWidth(dp(1.2f));
        axisPaint.setColor(ContextCompat.getColor(ctx, R.color.mint_teal));

        axisTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        axisTextPaint.setColor(ContextCompat.getColor(ctx, R.color.light_text));
        axisTextPaint.setTextSize(sp(10f));
        axisTextPaint.setTextAlign(Paint.Align.RIGHT);

        valueTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        valueTextPaint.setColor(ContextCompat.getColor(ctx, R.color.deep_teal));
        valueTextPaint.setTextSize(sp(11f));
        valueTextPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        valueTextPaint.setTextAlign(Paint.Align.CENTER);

        labelTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        labelTextPaint.setColor(ContextCompat.getColor(ctx, R.color.dark_text));
        labelTextPaint.setTextSize(sp(10f));
        labelTextPaint.setTextAlign(Paint.Align.CENTER);

        emptyTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        emptyTextPaint.setColor(ContextCompat.getColor(ctx, R.color.light_text));
        emptyTextPaint.setTextSize(sp(13f));
        emptyTextPaint.setTextAlign(Paint.Align.CENTER);

        trendLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trendLinePaint.setStyle(Paint.Style.STROKE);
        trendLinePaint.setStrokeWidth(dp(1.8f));
        trendLinePaint.setColor(ContextCompat.getColor(ctx, R.color.deep_teal));
        trendLinePaint.setAlpha(120);

        trendDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trendDotPaint.setStyle(Paint.Style.FILL);
        trendDotPaint.setColor(ContextCompat.getColor(ctx, R.color.deep_teal));
    }

    /**
     * Updates the chart with chronologically ordered records (earliest to latest).
     * Displays up to the most recent MAX_VISIBLE_BARS records so labels remain readable.
     */
    public void setRecords(List<HazeMeasurement> records) {
        chartRecords.clear();
        if (records != null && !records.isEmpty()) {
            List<HazeMeasurement> sorted = ReportAnalyticsHelper.sortChronologicallyAsc(records);
            int start = Math.max(0, sorted.size() - MAX_VISIBLE_BARS);
            chartRecords.addAll(sorted.subList(start, sorted.size()));
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }

        if (chartRecords.isEmpty()) {
            barPaint.setColor(ContextCompat.getColor(getContext(), R.color.soft_white));
            barRect.set(dp(8f), dp(8f), width - dp(8f), height - dp(8f));
            canvas.drawRoundRect(barRect, dp(12f), dp(12f), barPaint);
            canvas.drawText(
                    "No API measurements available yet",
                    width / 2f,
                    height / 2f + dp(4f),
                    emptyTextPaint
            );
            return;
        }

        float leftPad = dp(38f);
        float rightPad = dp(12f);
        float topPad = dp(24f);
        float bottomPad = dp(34f);

        float plotLeft = leftPad;
        float plotRight = width - rightPad;
        float plotTop = topPad;
        float plotBottom = height - bottomPad;
        float plotWidth = plotRight - plotLeft;
        float plotHeight = plotBottom - plotTop;

        if (plotWidth <= 0 || plotHeight <= 0) {
            return;
        }

        // Determine dynamic Y-axis scale (minimum 350 so DOE 50/100/200/300 tiers are clear)
        int maxApi = 350;
        for (HazeMeasurement item : chartRecords) {
            int api = ReportAnalyticsHelper.safeApi(item);
            if (api > maxApi) {
                maxApi = ((api + 49) / 50) * 50;
            }
        }

        // Draw DOE reference threshold grid lines (0, 100, 200, 300)
        int[] gridLevels = {0, 100, 200, 300};
        for (int level : gridLevels) {
            if (level > maxApi) {
                continue;
            }
            float ratio = (float) level / (float) maxApi;
            float y = plotBottom - (ratio * plotHeight);
            if (level == 0) {
                canvas.drawLine(plotLeft, y, plotRight, y, axisPaint);
            } else {
                canvas.drawLine(plotLeft, y, plotRight, y, gridPaint);
            }
            canvas.drawText(String.valueOf(level), plotLeft - dp(6f), y + dp(3.5f), axisTextPaint);
        }

        int count = chartRecords.size();
        float slotWidth = plotWidth / count;
        float barWidth = Math.min(dp(34f), slotWidth * 0.58f);
        float cornerRadius = dp(6f);

        float[] centerXs = new float[count];
        float[] topYs = new float[count];

        // Draw DOE color-coded bars and labels
        for (int i = 0; i < count; i++) {
            HazeMeasurement record = chartRecords.get(i);
            int api = ReportAnalyticsHelper.safeApi(record);

            float centerX = plotLeft + (i + 0.5f) * slotWidth;
            float barHeight = Math.max(dp(4f), ((float) api / (float) maxApi) * plotHeight);
            float barTop = plotBottom - barHeight;

            centerXs[i] = centerX;
            topYs[i] = barTop;

            int colorRes = ApiClassifier.getStatusColor(api);
            barPaint.setColor(ContextCompat.getColor(getContext(), colorRes));

            barRect.set(
                    centerX - barWidth / 2f,
                    barTop,
                    centerX + barWidth / 2f,
                    plotBottom
            );
            canvas.drawRoundRect(barRect, cornerRadius, cornerRadius, barPaint);

            // API value label above bar
            canvas.drawText(
                    String.valueOf(api),
                    centerX,
                    Math.max(dp(12f), barTop - dp(6f)),
                    valueTextPaint
            );

            // Short location label below X-axis
            String loc = record.getLocationName() != null ? record.getLocationName().trim() : "";
            if (loc.isEmpty()) {
                loc = record.getRecordID() != null ? record.getRecordID() : ("#" + (i + 1));
            }
            String shortLabel = truncateLabel(loc, count >= 6 ? 7 : 9);
            canvas.drawText(shortLabel, centerX, plotBottom + dp(16f), labelTextPaint);
        }

        // Draw subtle trend line across bar tops when 2+ points exist
        if (count >= 2) {
            for (int i = 0; i < count - 1; i++) {
                canvas.drawLine(centerXs[i], topYs[i], centerXs[i + 1], topYs[i + 1], trendLinePaint);
            }
            for (int i = 0; i < count; i++) {
                canvas.drawCircle(centerXs[i], topYs[i], dp(2.5f), trendDotPaint);
            }
        }
    }

    private String truncateLabel(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, Math.max(1, maxChars - 1)) + "…";
    }

    private float dp(float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        );
    }

    private float sp(float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                value,
                getResources().getDisplayMetrics()
        );
    }
}
