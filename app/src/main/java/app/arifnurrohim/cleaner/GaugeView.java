package app.arifnurrohim.cleaner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.format.Formatter;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

public final class GaugeView extends View {

    private static final float START_ANGLE = 135f;
    private static final float SWEEP_ANGLE = 270f;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint captionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();

    private long cacheBytes;
    private long usedBytes;
    private long totalBytes;
    private int accentColor = Color.WHITE;

    public GaugeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        float density = getResources().getDisplayMetrics().density;
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(dp(18));
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(0xFF262636);

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(dp(18));
        progressPaint.setStrokeCap(Paint.Cap.ROUND);

        valuePaint.setColor(0xFFF3F1FF);
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        valuePaint.setTextSize(dp(44));

        unitPaint.setColor(0xFFF3F1FF);
        unitPaint.setTextAlign(Paint.Align.CENTER);
        unitPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        unitPaint.setTextSize(dp(16));

        captionPaint.setColor(0xFF9A96B0);
        captionPaint.setTextAlign(Paint.Align.CENTER);
        captionPaint.setTextSize(dp(12));

        labelPaint.setColor(0xFF9A96B0);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(dp(11));

        TypedValue value = new TypedValue();
        if (context.getTheme().resolveAttribute(android.R.attr.colorAccent, value, true)) {
            accentColor = value.data;
        }
        progressPaint.setColor(accentColor);
    }

    public void setData(long cacheBytes, long usedBytes, long totalBytes) {
        this.cacheBytes = Math.max(0L, cacheBytes);
        this.usedBytes = Math.max(0L, usedBytes);
        this.totalBytes = Math.max(0L, totalBytes);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        float stroke = dp(18);
        float radius = Math.min(getWidth(), getHeight()) / 2f - stroke - dp(18);
        arcRect.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius);

        canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE, false, trackPaint);

        float ratio = totalBytes <= 0L ? 0f : (float) usedBytes / (float) totalBytes;
        ratio = Math.max(0f, Math.min(1f, ratio));
        if (ratio > 0f) {
            canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE * ratio, false, progressPaint);
        }

        String[] parts = formatParts(cacheBytes);
        float centerTextY = centerY - dp(4);
        canvas.drawText(parts[0], centerX, centerTextY, valuePaint);
        canvas.drawText(parts[1], centerX, centerTextY + dp(24), unitPaint);
        canvas.drawText(getContext().getString(R.string.can_be_cleared),
                centerX, centerTextY + dp(50), captionPaint);

        int percent = Math.round(ratio * 100f);
        float labelRadius = radius + dp(2);
        float leftX = centerX - labelRadius * 0.72f;
        float leftY = centerY + labelRadius * 0.72f + dp(16);
        float rightX = centerX + labelRadius * 0.72f;
        float rightY = centerY + labelRadius * 0.72f + dp(16);
        canvas.drawText(percent + "%", leftX, leftY, labelPaint);
        canvas.drawText("100%", rightX, rightY, labelPaint);
    }

    private String[] formatParts(long bytes) {
        String formatted = Formatter.formatShortFileSize(getContext(), bytes);
        int space = formatted.indexOf(' ');
        if (space <= 0) {
            return new String[]{formatted, ""};
        }
        return new String[]{formatted.substring(0, space), formatted.substring(space + 1)};
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
