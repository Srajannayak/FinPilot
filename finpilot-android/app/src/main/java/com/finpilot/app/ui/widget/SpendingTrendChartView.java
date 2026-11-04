package com.finpilot.app.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import com.finpilot.app.util.CurrencyHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom interactive Canvas bar chart for daily/weekly spending trends.
 * Supports touch selection, tooltips, and graceful empty states.
 */
public class SpendingTrendChartView extends View {

    public static class BarItem {
        public final String label;
        public final double amount;

        public BarItem(String label, double amount) {
            this.label = label;
            this.amount = amount;
        }
    }

    private List<BarItem> items = new ArrayList<>();
    private int selectedIndex = -1;

    private Paint barPaint;
    private Paint barSelectedPaint;
    private Paint gridPaint;
    private Paint textPaint;
    private Paint tooltipBgPaint;
    private Paint tooltipTextPaint;

    private RectF barRect = new RectF();
    private RectF tooltipRect = new RectF();

    public SpendingTrendChartView(Context context) {
        super(context);
        init();
    }

    public SpendingTrendChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public SpendingTrendChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        barPaint.setColor(Color.parseColor("#22A861")); // Soft Fintech Green

        barSelectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        barSelectedPaint.setColor(Color.parseColor("#1A874D")); // Darker Green Highlight

        gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gridPaint.setColor(Color.parseColor("#E5ECE8")); // Subtle 1dp grid
        gridPaint.setStrokeWidth(2f);
        gridPaint.setPathEffect(new DashPathEffect(new float[]{8f, 8f}, 0));

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.parseColor("#64748B")); // Muted neutral gray
        textPaint.setTextSize(spToPx(11));
        textPaint.setTextAlign(Paint.Align.CENTER);

        tooltipBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        tooltipBgPaint.setColor(Color.parseColor("#18201D")); // Charcoal tooltip container

        tooltipTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        tooltipTextPaint.setColor(Color.WHITE);
        tooltipTextPaint.setTextSize(spToPx(11.5f));
        tooltipTextPaint.setFakeBoldText(true);
        tooltipTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(List<BarItem> data) {
        this.items = (data != null) ? new ArrayList<>(data) : new ArrayList<>();
        this.selectedIndex = -1;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();

        if (items.isEmpty() || width == 0 || height == 0) {
            String emptyMsg = "Not enough data yet";
            canvas.drawText(emptyMsg, width / 2f, height / 2f, textPaint);
            return;
        }

        double maxAmount = 100.0;
        for (BarItem item : items) {
            if (item.amount > maxAmount) {
                maxAmount = item.amount;
            }
        }

        float paddingBottom = spToPx(22);
        float paddingTop = spToPx(24);
        float availableHeight = height - paddingBottom - paddingTop;
        float barSlotWidth = (float) width / items.size();
        float barWidth = Math.min(barSlotWidth * 0.45f, 28f);

        // Draw background horizontal grid line
        float midY = paddingTop + availableHeight / 2f;
        canvas.drawLine(0, midY, width, midY, gridPaint);

        for (int i = 0; i < items.size(); i++) {
            BarItem item = items.get(i);
            float barHeight = (float) ((item.amount / maxAmount) * availableHeight);
            barHeight = Math.max(barHeight, 4f); // Minimum visual height for zero/low bars

            float centerX = i * barSlotWidth + barSlotWidth / 2f;
            float left = centerX - barWidth / 2f;
            float top = height - paddingBottom - barHeight;
            float right = left + barWidth;
            float bottom = height - paddingBottom;

            barRect.set(left, top, right, bottom);
            Paint paintToUse = (i == selectedIndex) ? barSelectedPaint : barPaint;
            canvas.drawRoundRect(barRect, 6f, 6f, paintToUse);

            // Draw Day Label
            canvas.drawText(item.label, centerX, height - spToPx(6), textPaint);

            // Draw Tooltip if selected
            if (i == selectedIndex) {
                String tipText = CurrencyHelper.formatRupee(item.amount);
                float tipWidth = tooltipTextPaint.measureText(tipText) + 20f;
                float tipHeight = spToPx(20);
                float tipLeft = Math.max(8f, Math.min(width - tipWidth - 8f, centerX - tipWidth / 2f));
                float tipTop = Math.max(4f, top - tipHeight - 8f);

                tooltipRect.set(tipLeft, tipTop, tipLeft + tipWidth, tipTop + tipHeight);
                canvas.drawRoundRect(tooltipRect, 8f, 8f, tooltipBgPaint);
                canvas.drawText(tipText, tooltipRect.centerX(), tipRectCenterY(tooltipRect), tooltipTextPaint);
            }
        }
    }

    private float tipRectCenterY(RectF rect) {
        Paint.FontMetrics fm = tooltipTextPaint.getFontMetrics();
        return rect.centerY() - (fm.ascent + fm.descent) / 2f;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN && !items.isEmpty()) {
            float x = event.getX();
            float barSlotWidth = (float) getWidth() / items.size();
            int index = (int) (x / barSlotWidth);
            if (index >= 0 && index < items.size()) {
                selectedIndex = (selectedIndex == index) ? -1 : index;
                invalidate();
                performClick();
                return true;
            }
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private float spToPx(float sp) {
        return sp * getResources().getDisplayMetrics().scaledDensity;
    }
}
