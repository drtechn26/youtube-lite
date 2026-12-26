package com.github.vkay94.dtpv.youtube.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.github.vkay94.dtpv.R;

/**
 * Lightweight sharp-cornered instant tap overlay (replaces animated circular clip view).
 */
public class CircleClipTapView extends View {
    private final Paint backgroundPaint = new Paint();
    private final Paint circlePaint = new Paint();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int widthPx;
    private int heightPx;
    private boolean isLeft = true;
    private float arcSize = 0f;
    private long animationDuration = 450L;
    private Runnable performAtEnd;

    private final Runnable endRunnable = () -> {
        setVisibility(INVISIBLE);
        if (performAtEnd != null) {
            performAtEnd.run();
        }
    };

    public CircleClipTapView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        backgroundPaint.setStyle(Paint.Style.FILL);
        backgroundPaint.setColor(ContextCompat.getColor(context, R.color.dtpv_yt_background_circle_color));
        circlePaint.setStyle(Paint.Style.FILL);
        circlePaint.setColor(ContextCompat.getColor(context, R.color.dtpv_yt_tap_circle_color));
        widthPx = context.getResources().getDisplayMetrics().widthPixels;
        heightPx = context.getResources().getDisplayMetrics().heightPixels;
    }

    public void setPerformAtEnd(@Nullable Runnable callback) {
        this.performAtEnd = callback;
    }

    public float getArcSize() {
        return arcSize;
    }

    public void setArcSize(float arcSize) {
        this.arcSize = arcSize;
    }

    public int getCircleBackgroundColor() {
        return backgroundPaint.getColor();
    }

    public void setCircleBackgroundColor(int color) {
        backgroundPaint.setColor(color);
        invalidate();
    }

    public int getCircleColor() {
        return circlePaint.getColor();
    }

    public void setCircleColor(int color) {
        circlePaint.setColor(color);
    }

    public long getAnimationDuration() {
        return animationDuration;
    }

    public void setAnimationDuration(long duration) {
        this.animationDuration = Math.max(0L, duration);
    }

    public void updatePosition(float x, float y) {
        boolean newIsLeft = x <= getResources().getDisplayMetrics().widthPixels / 2f;
        if (isLeft != newIsLeft) {
            isLeft = newIsLeft;
            invalidate();
        }
    }

    public void resetAnimation(@Nullable Runnable body) {
        handler.removeCallbacks(endRunnable);
        if (body != null) {
            body.run();
        }
        setVisibility(VISIBLE);
        invalidate();
        handler.postDelayed(endRunnable, animationDuration);
    }

    public void endAnimation() {
        handler.removeCallbacks(endRunnable);
        endRunnable.run();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        handler.removeCallbacks(endRunnable);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        widthPx = w;
        heightPx = h;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float halfWidth = widthPx * 0.5f;
        if (isLeft) {
            canvas.drawRect(0f, 0f, halfWidth, heightPx, backgroundPaint);
        } else {
            canvas.drawRect(halfWidth, 0f, widthPx, heightPx, backgroundPaint);
        }
    }
}
