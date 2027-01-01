package com.example.hazemeasurementapp.views;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Decorative continuously drifting haze; it is not a sensor or API measurement. */
public class HazeMistView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ValueAnimator animator;
    private float phase;

    public HazeMistView(Context context) { super(context); init(); }
    public HazeMistView(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    public HazeMistView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(false);
        setFocusable(false);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        drawMist(canvas,
                w * (0.15f + 0.70f * fraction(phase)), h * 0.72f,
                w * 0.48f, h * 0.38f, 0.62f);
        drawMist(canvas,
                w * (0.86f - 0.66f * fraction(phase + 0.34f)), h * 0.40f,
                w * 0.39f, h * 0.30f, 0.43f);
        drawMist(canvas,
                w * (0.12f + 0.76f * fraction(phase + 0.68f)), h * 0.93f,
                w * 0.34f, h * 0.25f, 0.34f);
    }

    private float fraction(float value) {
        return (float) (0.5 - 0.5 * Math.cos(value * Math.PI * 2.0));
    }

    private void drawMist(Canvas canvas, float cx, float cy,
                          float radiusX, float radiusY, float strength) {
        int centerAlpha = Math.round(66 * strength);
        int midAlpha = Math.round(34 * strength);
        int[] colors = new int[] {
                (centerAlpha << 24) | 0x00D4CFC4,
                (midAlpha << 24) | 0x00C6E1DA,
                0x00000000
        };
        float[] stops = new float[] {0f, 0.52f, 1f};
        paint.setShader(new RadialGradient(cx, cy, Math.max(radiusX, radiusY),
                colors, stops, Shader.TileMode.CLAMP));
        canvas.drawOval(cx - radiusX, cy - radiusY,
                cx + radiusX, cy + radiusY, paint);
        paint.setShader(null);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startMotion();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopMotion();
        super.onDetachedFromWindow();
    }

    private void startMotion() {
        if (animator != null) return;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(18000L);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(valueAnimator -> {
            phase = (float) valueAnimator.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    private void stopMotion() {
        if (animator != null) {
            animator.cancel();
            animator.removeAllUpdateListeners();
            animator = null;
        }
    }
}
