package com.example.compass;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/**
 * Compass dial. The dial turns opposite to the phone's heading,
 * so the "N" always points to real north. The red pointer at the
 * top shows the direction the phone is facing.
 */
public class CompassView extends View {

    /** Heading in degrees, 0 = North, 90 = East. */
    private float azimuth = 0f;

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bigTickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint northPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path pointerPath = new Path();

    public CompassView(Context context) {
        this(context, null);
    }

    public CompassView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public CompassView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(8f);
        ringPaint.setColor(Color.parseColor("#37474F"));

        tickPaint.setStrokeWidth(4f);
        tickPaint.setColor(Color.parseColor("#78909C"));

        bigTickPaint.setStrokeWidth(8f);
        bigTickPaint.setColor(Color.parseColor("#263238"));

        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(64f);
        labelPaint.setFakeBoldText(true);
        labelPaint.setColor(Color.parseColor("#263238"));

        northPaint.setTextAlign(Paint.Align.CENTER);
        northPaint.setTextSize(72f);
        northPaint.setFakeBoldText(true);
        northPaint.setColor(Color.parseColor("#D32F2F"));

        pointerPaint.setStyle(Paint.Style.FILL);
        pointerPaint.setColor(Color.parseColor("#D32F2F"));
    }

    public void setAzimuth(float azimuth) {
        this.azimuth = azimuth;
        invalidate();
    }

    public float getAzimuth() {
        return azimuth;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float r = Math.min(getWidth(), getHeight()) / 2f * 0.85f;

        canvas.drawCircle(cx, cy, r, ringPaint);

        // Dial: ticks and N/E/S/W, rotated against the heading.
        canvas.save();
        canvas.rotate(-azimuth, cx, cy);

        for (int deg = 0; deg < 360; deg += 10) {
            boolean big = deg % 90 == 0;
            float len = big ? 40f : 22f;
            canvas.save();
            canvas.rotate(deg, cx, cy);
            canvas.drawLine(cx, cy - r, cx, cy - r + len, big ? bigTickPaint : tickPaint);
            canvas.restore();
        }

        String[] labels = {"N", "E", "S", "W"};
        for (int i = 0; i < labels.length; i++) {
            canvas.save();
            canvas.rotate(i * 90f, cx, cy);
            Paint paint = (i == 0) ? northPaint : labelPaint;
            canvas.drawText(labels[i], cx, cy - r + 120f, paint);
            canvas.restore();
        }

        canvas.restore();

        // Fixed pointer at the top: the direction the phone faces.
        pointerPath.reset();
        pointerPath.moveTo(cx, cy - r + 8f);
        pointerPath.lineTo(cx - 24f, cy - r - 36f);
        pointerPath.lineTo(cx + 24f, cy - r - 36f);
        pointerPath.close();
        canvas.drawPath(pointerPath, pointerPaint);
    }
}