package app.arifnurrohim.cleaner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.text.format.Formatter;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

public final class CacheChartView extends View {

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private long[] values = new long[7];

    public CacheChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(dp(1));
        gridPaint.setColor(0xFF2A2A3A);
        gridPaint.setPathEffect(new DashPathEffect(new float[]{dp(4), dp(6)}, 0));

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(dp(2));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        dotPaint.setStyle(Paint.Style.FILL);

        labelPaint.setColor(0xFF9A96B0);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(dp(9));
        labelPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));

        TypedValue value = new TypedValue();
        int accent = Color.WHITE;
        if (context.getTheme().resolveAttribute(android.R.attr.colorAccent, value, true)) {
            accent = value.data;
        }
        linePaint.setColor(accent);
        dotPaint.setColor(accent);
    }

    public void setValues(long[] newValues) {
        values = new long[7];
        if (newValues != null) {
            int start = Math.max(0, newValues.length - 7);
            int count = Math.min(7, newValues.length);
            System.arraycopy(newValues, start, values, 7 - count, count);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float left = dp(14);
        float right = getWidth() - dp(14);
        float top = dp(18);
        float bottom = getHeight() - dp(30);
        float width = right - left;

        for (int i = 0; i < 3; i++) {
            float y = top + (bottom - top) * (i / 2f);
            canvas.drawLine(left, y, right, y, gridPaint);
        }

        long max = 0L;
        for (long value : values) {
            max = Math.max(max, value);
        }

        float step = width / 6f;
        path.reset();
        float[] xs = new float[7];
        float[] ys = new float[7];
        for (int i = 0; i < 7; i++) {
            xs[i] = left + step * i;
            float ratio = max <= 0L ? 0f : (float) values[i] / (float) max;
            ys[i] = bottom - (bottom - top) * ratio;
            if (i == 0) {
                path.moveTo(xs[i], ys[i]);
            } else {
                path.lineTo(xs[i], ys[i]);
            }
        }

        canvas.drawPath(path, linePaint);
        for (int i = 0; i < 7; i++) {
            canvas.drawCircle(xs[i], ys[i], dp(4), dotPaint);
            canvas.drawText(label(values[i]), xs[i], getHeight() - dp(10), labelPaint);
        }
    }

    private String label(long bytes) {
        if (bytes <= 0L) {
            return "0 KB";
        }
        return Formatter.formatShortFileSize(getContext(), bytes);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
