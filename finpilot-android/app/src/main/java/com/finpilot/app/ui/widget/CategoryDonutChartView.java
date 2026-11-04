package com.finpilot.app.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;

import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.util.CategoryColorHelper;
import com.finpilot.app.util.CurrencyHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Premium Multi-Color Donut / Ring Chart for Category Spending Breakdown.
 * - Center displays formatted total spending (e.g. ₹12,450 spent).
 * - Distinct, harmonious category colors from CategoryColorHelper (Food -> Orange, Shopping -> Blue, etc.).
 * - Smooth opening sweep animation.
 * - Touch inspection with slice elevation and detail callback.
 */
public class CategoryDonutChartView extends View {

    private List<CategoryTotal> data = new ArrayList<>();
    private double totalSpend = 0.0;
    private int selectedSlice = -1;
    private float animationProgress = 1.0f;

    public interface OnCategorySelectedListener {
        void onCategorySelected(CategoryTotal category, double percentage);
    }

    private OnCategorySelectedListener listener;

    private Paint slicePaint;
    private Paint centerAmountPaint;
    private Paint centerSubtextPaint;
    private Paint centerBadgePaint;
    private RectF chartBounds = new RectF();

    public void setOnCategorySelectedListener(OnCategorySelectedListener l) {
        this.listener = l;
    }

    public CategoryDonutChartView(Context context) {
        super(context);
        init();
    }

    public CategoryDonutChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CategoryDonutChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        slicePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        slicePaint.setStyle(Paint.Style.STROKE);
        slicePaint.setStrokeCap(Paint.Cap.ROUND);

        centerAmountPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        centerAmountPaint.setColor(Color.parseColor("#18201D")); // Dark charcoal
        centerAmountPaint.setTextSize(spToPx(16.5f));
        centerAmountPaint.setFakeBoldText(true);
        centerAmountPaint.setTextAlign(Paint.Align.CENTER);

        centerSubtextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        centerSubtextPaint.setColor(Color.parseColor("#64748B")); // Muted neutral gray
        centerSubtextPaint.setTextSize(spToPx(11f));
        centerSubtextPaint.setTextAlign(Paint.Align.CENTER);

        centerBadgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        centerBadgePaint.setStyle(Paint.Style.FILL);
    }

    public void setData(List<CategoryTotal> list) {
        this.data = (list != null) ? new ArrayList<>(list) : new ArrayList<>();
        this.totalSpend = 0.0;
        for (CategoryTotal ct : data) {
            totalSpend += ct.total;
        }
        this.selectedSlice = -1;

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(500);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            animationProgress = (float) animation.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int w = getWidth();
        int h = getHeight();

        if (w == 0 || h == 0 || data.isEmpty() || totalSpend <= 0) {
            canvas.drawText("No spending data", w / 2f, h / 2f, centerSubtextPaint);
            return;
        }

        float strokeWidth = Math.min(w, h) * 0.14f;
        float padding = strokeWidth / 2f + dpToPx(10);
        chartBounds.set(padding, padding, w - padding, h - padding);

        float startAngle = -90f;
        float gapAngle = (data.size() > 1) ? 2.5f : 0f;

        for (int i = 0; i < data.size(); i++) {
            CategoryTotal item = data.get(i);
            float totalSweep = (float) ((item.total / totalSpend) * 360.0);
            float actualSweep = Math.max(0f, (totalSweep - gapAngle) * animationProgress);

            if (actualSweep <= 0) {
                startAngle += totalSweep * animationProgress;
                continue;
            }

            int catColor = CategoryColorHelper.getColorForCategory(item.category);
            slicePaint.setColor(catColor);

            if (i == selectedSlice) {
                slicePaint.setStrokeWidth(strokeWidth + dpToPx(5));
            } else {
                slicePaint.setStrokeWidth(strokeWidth);
            }

            canvas.drawArc(chartBounds, startAngle + (gapAngle / 2f), actualSweep, false, slicePaint);
            startAngle += totalSweep * animationProgress;
        }

        // Draw center text
        float centerX = w / 2f;
        float centerY = h / 2f;

        if (selectedSlice >= 0 && selectedSlice < data.size()) {
            CategoryTotal selected = data.get(selectedSlice);
            double pct = (selected.total / totalSpend) * 100.0;
            String emoji = CategoryColorHelper.getEmojiForCategory(selected.category);

            canvas.drawText(CurrencyHelper.formatRupee(selected.total), centerX, centerY - dpToPx(4), centerAmountPaint);
            canvas.drawText(emoji + " " + selected.category + " (" + String.format(Locale.getDefault(), "%.0f%%", pct) + ")",
                    centerX, centerY + dpToPx(16), centerSubtextPaint);
        } else {
            canvas.drawText(CurrencyHelper.formatRupee(totalSpend), centerX, centerY - dpToPx(4), centerAmountPaint);
            canvas.drawText("total spent", centerX, centerY + dpToPx(16), centerSubtextPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN && !data.isEmpty()) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float x = event.getX() - cx;
            float y = event.getY() - cy;

            double touchAngle = Math.toDegrees(Math.atan2(y, x));
            touchAngle = (touchAngle + 90 + 360) % 360;

            float currentAngle = 0f;
            for (int i = 0; i < data.size(); i++) {
                CategoryTotal item = data.get(i);
                float sweep = (float) ((item.total / totalSpend) * 360.0);
                if (touchAngle >= currentAngle && touchAngle <= currentAngle + sweep) {
                    selectedSlice = (selectedSlice == i) ? -1 : i;
                    invalidate();
                    performClick();
                    if (listener != null && selectedSlice >= 0 && selectedSlice < data.size()) {
                        double pct = (data.get(selectedSlice).total / totalSpend) * 100.0;
                        listener.onCategorySelected(data.get(selectedSlice), pct);
                    }
                    return true;
                }
                currentAngle += sweep;
            }
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private float dpToPx(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }

    private float spToPx(float sp) {
        return sp * getResources().getDisplayMetrics().scaledDensity;
    }
}
