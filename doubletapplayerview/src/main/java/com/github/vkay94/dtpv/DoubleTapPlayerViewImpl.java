package com.github.vkay94.dtpv;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.GestureDetectorCompat;

import com.google.android.exoplayer2.ui.PlayerView;

/**
 * Pure Java PlayerView with double-tap gesture support.
 */
public class DoubleTapPlayerViewImpl extends PlayerView implements DoubleTapPlayerView {
    private final GestureDetectorCompat gestureDetector;
    private final DoubleTapPlayerAdapter.DoubleTapGestureListener gestureListener;
    private boolean doubleTapEnabled = true;
    private int controllerRef = -1;

    public DoubleTapPlayerViewImpl(@NonNull Context context) {
        this(context, null, 0);
    }

    public DoubleTapPlayerViewImpl(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public DoubleTapPlayerViewImpl(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        gestureListener = new DoubleTapPlayerAdapter.DoubleTapGestureListener(getRootView());
        gestureDetector = new GestureDetectorCompat(context, gestureListener);

        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.DoubleTapPlayerView, 0, 0);
            try {
                controllerRef = a.getResourceId(R.styleable.DoubleTapPlayerView_dtpv_controller, -1);
            } finally {
                a.recycle();
            }
        }
    }

    @Override
    public int getPlayerWidth() {
        return getWidth();
    }

    @Override
    public boolean isDoubleTapEnabled() {
        return doubleTapEnabled;
    }

    @Override
    public void setDoubleTapEnabled(boolean enabled) {
        this.doubleTapEnabled = enabled;
    }

    @Override
    public long getDoubleTapDelay() {
        return gestureListener.doubleTapDelay;
    }

    @Override
    public void setDoubleTapDelay(long delay) {
        gestureListener.doubleTapDelay = delay;
    }

    @Override
    public DoubleTapPlayerViewImpl controller(@Nullable PlayerDoubleTapListener controller) {
        gestureListener.controls = controller;
        return this;
    }

    @Override
    public boolean isInDoubleTapMode() {
        return gestureListener.isDoubleTapping;
    }

    @Override
    public void keepInDoubleTapMode() {
        gestureListener.keepInDoubleTapMode();
    }

    @Override
    public void cancelInDoubleTapMode() {
        gestureListener.cancelInDoubleTapMode();
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(@NonNull MotionEvent ev) {
        if (doubleTapEnabled) {
            gestureDetector.onTouchEvent(ev);
            return true;
        }
        return super.onTouchEvent(ev);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (controllerRef != -1 && getParent() instanceof View) {
            View view = ((View) getParent()).findViewById(controllerRef);
            if (view instanceof PlayerDoubleTapListener) {
                controller((PlayerDoubleTapListener) view);
            }
        }
    }
}
