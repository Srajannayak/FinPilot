package com.finpilot.app.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;

import com.finpilot.app.util.CurrencyHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * CurvedSpendingGraphView: A fluid, premium cubic Bézier spending trend graph.
 * Features:
 * - Smooth mathematical cubic curves (Path.cubicTo).
 * - Soft fintech emerald gradient fill under the curve.
 * - Interactive touch scrubbing with floating tooltip (Date, ₹ Amount, Txn count).
 * - Animated curve interpolation when switching timeframes (7D, 30D, 3M, 6M, 1Y).
 */
public class CurvedSpendingGraphView extends View {

    public static class SpendingPoint {
        public final String dateLabel;
        public final double amount;
        public final int transactionCount;

        public SpendingPoint(String dateLabel, double amount, int transactionCount) {
            this.dateLabel = dateLabel;
            this.amount = amount;
            this.transactionCount = transactionCount;
        }
    }

    private List<SpendingPoint> points = new ArrayList<>();
    private int selectedIndex = -1;
    private float animationProgress = 1.0f;

    private Paint curvePaint;
    private Paint fillPaint;
    private Paint gridPaint;
    private Paint textPaint;
    private Paint pointDotPaint;
    private Paint pointHighlightPaint;
    private Paint indicatorLinePaint;
    private Paint tooltipBgPaint;
    private Paint tooltipTextPaint;
    private Paint tooltipSubtextPaint;

    private Path curvePath = new Path();
    private Path fillPath = new Path();
    private RectF tooltipRect = new RectF();

    public CurvedSpendingGraphView(Context context) {
        super(context);
        init();
    }

    public CurvedSpendingGraphView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CurvedSpendingGraphView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        curvePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        curvePaint.setColor(Color.parseColor("#22A861")); // Soft Fintech Emerald
        curvePaint.setStrokeWidth(dpToPx(2.5f));
        curvePaint.setStyle(Paint.Style.STROKE);
        curvePaint.setStrokeCap(Paint.Cap.ROUND);
        curvePaint.setStrokeJoin(Paint.Join.ROUND);

        fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setStyle(Paint.Style.FILL);

        gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gridPaint.setColor(Color.parseColor("#E5ECE8")); // Subtle 1dp border tone
        gridPaint.setStrokeWidth(dpToPx(1f));
        gridPaint.setPathEffect(new DashPathEffect(new float[]{dpToPx(4), dpToPx(4)}, 0));

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.parseColor("#64748B")); // Slate neutral
        textPaint.setTextSize(spToPx(10.5f));
        textPaint.setTextAlign(Paint.Align.CENTER);

        pointDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pointDotPaint.setColor(Color.parseColor("#22A861"));
        pointDotPaint.setStyle(Paint.Style.FILL);

        pointHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pointHighlightPaint.setColor(Color.WHITE);
        pointHighlightPaint.setStyle(Paint.Style.FILL);

        indicatorLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        indicatorLinePaint.setColor(Color.parseColor("#22A861"));
        indicatorLinePaint.setStrokeWidth(dpToPx(1.5f));
        indicatorLinePaint.setPathEffect(new DashPathEffect(new float[]{dpToPx(3), dpToPx(3)}, 0));

        tooltipBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        tooltipBgPaint.setColor(Color.parseColor("#18201D")); // Charcoal tooltip box
        tooltipBgPaint.setStyle(Paint.Style.FILL);

        tooltipTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        tooltipTextPaint.setColor(Color.WHITE);
        tooltipTextPaint.setTextSize(spToPx(11.5f));
        tooltipTextPaint.setFakeBoldText(true);
        tooltipTextPaint.setTextAlign(Paint.Align.CENTER);

        tooltipSubtextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        tooltipSubtextPaint.setColor(Color.parseColor("#94A3B8")); // Soft slate
        tooltipSubtextPaint.setTextSize(spToPx(9.5f));
        tooltipSubtextPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(List<SpendingPoint> data) {
        this.points = (data != null) ? new ArrayList<>(data) : new ArrayList<>();
        this.selectedIndex = -1;

        ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(400);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.addUpdateListener(animation -> {
            animationProgress = (float) animation.getAnimatedValue();
            invalidate();
        });
        anim.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int w = getWidth();
        int h = getHeight();

        if (w <= 0 || h <= 0 || points == null || points.isEmpty()) {
            canvas.drawText("No spending activity recorded in this period", w / 2f, h / 2f, textPaint);
            return;
        }

        float paddingLeft = dpToPx(16);
        float paddingRight = dpToPx(16);
        float paddingTop = dpToPx(24);
        float paddingBottom = dpToPx(28);

        float chartW = w - paddingLeft - paddingRight;
        float chartH = h - paddingTop - paddingBottom;

        double maxAmount = 0.0;
        for (SpendingPoint pt : points) {
            if (pt.amount > maxAmount) maxAmount = pt.amount;
        }
        if (maxAmount <= 0) maxAmount = 1000.0;

        // Draw horizontal grid lines
        for (int i = 0; i <= 3; i++) {
            float y = paddingTop + (chartH * i / 3f);
            canvas.drawLine(paddingLeft, y, w - paddingRight, y, gridPaint);
        }

        int n = points.size();
        float[] xCoords = new float[n];
        float[] yCoords = new float[n];

        float stepX = (n > 1) ? chartW / (n - 1) : chartW / 2f;

        for (int i = 0; i < n; i++) {
            xCoords[i] = (n > 1) ? paddingLeft + (i * stepX) : w / 2f;
            float normalized = (float) (points.get(i).amount / maxAmount);
            float targetY = paddingTop + chartH - (normalized * chartH * animationProgress);
            yCoords[i] = Math.min(paddingTop + chartH, Math.max(paddingTop, targetY));
        }

        // Build Smooth Cubic Bézier Curve Path
        curvePath.reset();
        fillPath.reset();

        curvePath.moveTo(xCoords[0], yCoords[0]);
        fillPath.moveTo(xCoords[0], paddingTop + chartH);
        fillPath.lineTo(xCoords[0], yCoords[0]);

        for (int i = 0; i < n - 1; i++) {
            float x1 = xCoords[i];
            float y1 = yCoords[i];
            float x2 = xCoords[i + 1];
            float y2 = yCoords[i + 1];

            // Control points for cubic smoothing
            float cx1 = x1 + (x2 - x1) / 2f;
            float cy1 = y1;
            float cx2 = x1 + (x2 - x1) / 2f;
            float cy2 = y2;

            curvePath.cubicTo(cx1, cy1, cx2, cy2, x2, y2);
            fillPath.cubicTo(cx1, cy1, cx2, cy2, x2, y2);
        }

        fillPath.lineTo(xCoords[n - 1], paddingTop + chartH);
        fillPath.close();

        // Soft Emerald Gradient Fill
        LinearGradient gradient = new LinearGradient(
                0, paddingTop,
                0, paddingTop + chartH,
                new int[]{Color.parseColor("#3322A861"), Color.parseColor("#0522A861")},
                null, Shader.TileMode.CLAMP
        );
        fillPaint.setShader(gradient);
        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(curvePath, curvePaint);

        // Draw baseline date labels
        int labelStride = Math.max(1, n / 6);
        for (int i = 0; i < n; i += labelStride) {
            canvas.drawText(points.get(i).dateLabel, xCoords[i], h - dpToPx(8), textPaint);
        }

        // Draw points or touch highlight
        for (int i = 0; i < n; i++) {
            if (n <= 12 || i == selectedIndex) {
                canvas.drawCircle(xCoords[i], yCoords[i], dpToPx(3.5f), pointDotPaint);
                canvas.drawCircle(xCoords[i], yCoords[i], dpToPx(1.8f), pointHighlightPaint);
            }
        }

        // Draw Interactive Tooltip on Touch Selection
        if (selectedIndex >= 0 && selectedIndex < n) {
            float selX = xCoords[selectedIndex];
            float selY = yCoords[selectedIndex];
            SpendingPoint pt = points.get(selectedIndex);

            // Vertical indicator line
            canvas.drawLine(selX, paddingTop, selX, paddingTop + chartH, indicatorLinePaint);

            // Outer highlight ring
            canvas.drawCircle(selX, selY, dpToPx(6f), pointDotPaint);
            canvas.drawCircle(selX, selY, dpToPx(3.5f), pointHighlightPaint);

            // Tooltip box
            String line1 = CurrencyHelper.formatRupee(pt.amount);
            String line2 = pt.dateLabel + " • " + pt.transactionCount + " txn" + (pt.transactionCount == 1 ? "" : "s");

            float boxW = Math.max(dpToPx(110), tooltipTextPaint.measureText(line1) + dpToPx(24));
            float boxH = dpToPx(44);
            float boxX = Math.max(paddingLeft, Math.min(w - paddingRight - boxW, selX - boxW / 2f));
            float boxY = Math.max(dpToPx(4), selY - boxH - dpToPx(10));

            tooltipRect.set(boxX, boxY, boxX + boxW, boxY + boxH);
            canvas.drawRoundRect(tooltipRect, dpToPx(8), dpToPx(8), tooltipBgPaint);

            canvas.drawText(line1, boxX + boxW / 2f, boxY + dpToPx(18), tooltipTextPaint);
            canvas.drawText(line2, boxX + boxW / 2f, boxY + dpToPx(34), tooltipSubtextPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (points == null || points.isEmpty()) return super.onTouchEvent(event);

        int action = event.getAction();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            float touchX = event.getX();
            int closest = findClosestPointIndex(touchX);
            if (closest != selectedIndex) {
                selectedIndex = closest;
                invalidate();
            }
            getParent().requestDisallowInterceptTouchEvent(true);
            return true;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        }
        return super.onTouchEvent(event);
    }

    private int findClosestPointIndex(float touchX) {
        int n = points.size();
        if (n <= 1) return 0;

        float paddingLeft = dpToPx(16);
        float paddingRight = dpToPx(16);
        float chartW = getWidth() - paddingLeft - paddingRight;
        float stepX = chartW / (n - 1);

        float relativeX = touchX - paddingLeft;
        int idx = Math.round(relativeX / stepX);
        return Math.max(0, Math.min(n - 1, idx));
    }

    private float dpToPx(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }

    private float spToPx(float sp) {
        return sp * getResources().getDisplayMetrics().scaledDensity;
    }
}
