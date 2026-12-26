package com.github.vkay94.dtpv;

import android.os.Handler;
import android.os.Looper;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.GestureDetectorCompat;

/**
 * Pure Java double-tap gesture adapter.
 */
public class DoubleTapPlayerAdapter implements DoubleTapPlayerView {
    private final View playerView;
    private final GestureDetectorCompat gestureDetector;
    private final DoubleTapGestureListener gestureListener;
    private boolean doubleTapEnabled = true;

    public interface OnSingleTap {
        void onSingleTap(@NonNull MotionEvent event);
    }

    public DoubleTapPlayerAdapter(@NonNull View playerView) {
        this.playerView = playerView;
        this.gestureListener = new DoubleTapGestureListener(playerView);
        this.gestureDetector = new GestureDetectorCompat(playerView.getContext(), gestureListener);
    }

    @Override
    public int getPlayerWidth() {
        return playerView.getWidth();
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
    public DoubleTapPlayerAdapter controller(@Nullable PlayerDoubleTapListener controller) {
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

    public boolean onTouchEvent(@NonNull MotionEvent ev) {
        if (doubleTapEnabled) {
            gestureDetector.onTouchEvent(ev);
            return true;
        }
        return false;
    }

    public DoubleTapPlayerAdapter onSingleTap(@Nullable OnSingleTap singleTap) {
        gestureListener.onSingleTap = singleTap;
        return this;
    }

    static final class DoubleTapGestureListener extends GestureDetector.SimpleOnGestureListener {
        private final View rootView;
        private final Handler mHandler = new Handler(Looper.getMainLooper());
        private final Runnable mRunnable = new Runnable() {
            @Override
            public void run() {
                isDoubleTapping = false;
                if (controls != null) {
                    controls.onDoubleTapFinished();
                }
            }
        };

        PlayerDoubleTapListener controls;
        boolean isDoubleTapping;
        long doubleTapDelay = 650L;
        OnSingleTap onSingleTap;

        DoubleTapGestureListener(View rootView) {
            this.rootView = rootView;
        }

        void keepInDoubleTapMode() {
            isDoubleTapping = true;
            mHandler.removeCallbacks(mRunnable);
            mHandler.postDelayed(mRunnable, doubleTapDelay);
        }

        void cancelInDoubleTapMode() {
            mHandler.removeCallbacks(mRunnable);
            isDoubleTapping = false;
            if (controls != null) {
                controls.onDoubleTapFinished();
            }
        }

        @Override
        public boolean onDown(@NonNull MotionEvent e) {
            if (isDoubleTapping) {
                if (controls != null) {
                    controls.onDoubleTapProgressDown(e.getX(), e.getY());
                }
                return true;
            }
            return super.onDown(e);
        }

        @Override
        public boolean onSingleTapUp(@NonNull MotionEvent e) {
            if (isDoubleTapping) {
                if (controls != null) {
                    controls.onDoubleTapProgressUp(e.getX(), e.getY());
                }
                return true;
            }
            return super.onSingleTapUp(e);
        }

        @Override
        public boolean onSingleTapConfirmed(@NonNull MotionEvent e) {
            if (isDoubleTapping) {
                return true;
            }
            if (onSingleTap != null) {
                onSingleTap.onSingleTap(e);
            }
            return rootView.performClick();
        }

        @Override
        public boolean onDoubleTap(@NonNull MotionEvent e) {
            if (!isDoubleTapping) {
                isDoubleTapping = true;
                keepInDoubleTapMode();
                if (controls != null) {
                    controls.onDoubleTapStarted(e.getX(), e.getY());
                }
            }
            return true;
        }

        @Override
        public boolean onDoubleTapEvent(@NonNull MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_UP && isDoubleTapping) {
                if (controls != null) {
                    controls.onDoubleTapProgressUp(e.getX(), e.getY());
                }
                return true;
            }
            return super.onDoubleTapEvent(e);
        }
    }
}
