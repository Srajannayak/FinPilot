package com.finpilot.app.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * Circular visual gauge for the 0-100 Financial Health Score.
 */
public class HealthScoreGaugeView extends View {

    private int score = 75;
    private Paint trackPaint;
    private Paint progressPaint;
    private Paint textPaint;
    private Paint labelPaint;
    private RectF arcBounds = new RectF();

    public HealthScoreGaugeView(Context context) {
        super(context);
        init();
    }

    public HealthScoreGaugeView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public HealthScoreGaugeView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(dpToPx(7));
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(Color.parseColor("#E5ECE8")); // Subtle border track

        progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(dpToPx(7));
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(Color.parseColor("#22A861")); // Soft Fintech Green

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.parseColor("#18201D")); // Dark charcoal text
        textPaint.setTextSize(spToPx(16));
        textPaint.setFakeBoldText(true);
        textPaint.setTextAlign(Paint.Align.CENTER);

        labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        labelPaint.setColor(Color.parseColor("#64748B")); // Muted neutral gray
        labelPaint.setTextSize(spToPx(9));
        labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setScore(int score) {
        this.score = Math.max(0, Math.min(100, score));

        // Color coding by health level
        if (this.score >= 75) {
            progressPaint.setColor(Color.parseColor("#059669")); // Emerald
        } else if (this.score >= 50) {
            progressPaint.setColor(Color.parseColor("#D97706")); // Amber
        } else {
            progressPaint.setColor(Color.parseColor("#E11D48")); // Rose
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        float stroke = dpToPx(7);
        float size = Math.min(w, h) - stroke - dpToPx(4);
        float left = (w - size) / 2f;
        float top = (h - size) / 2f;
        arcBounds.set(left, top, left + size, top + size);

        // Draw track
        canvas.drawArc(arcBounds, 135f, 270f, false, trackPaint);

        // Draw progress
        float sweep = (score / 100f) * 270f;
        canvas.drawArc(arcBounds, 135f, sweep, false, progressPaint);

        // Text in center
        float centerX = w / 2f;
        float centerY = h / 2f;
        canvas.drawText(String.valueOf(score), centerX, centerY + spToPx(4), textPaint);
        canvas.drawText("SCORE", centerX, centerY + spToPx(16), labelPaint);
    }

    private float dpToPx(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }

    private float spToPx(float sp) {
        return sp * getResources().getDisplayMetrics().scaledDensity;
    }
}
