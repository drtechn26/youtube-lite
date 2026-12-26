package com.github.vkay94.dtpv.youtube.views;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.github.vkay94.dtpv.R;

/**
 * Pure Java zero-animation seek seconds indicator.
 */
public class SecondsView extends ConstraintLayout {
    private final LinearLayout trianglesContainer;
    private final TextView secondsTextView;
    private final ImageView icon1;
    private final ImageView icon2;
    private final ImageView icon3;

    private long cycleDuration = 0L;
    private int seconds = 0;
    private boolean isForward = true;
    @DrawableRes
    private int icon = R.drawable.ic_play_triangle;

    public SecondsView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        LayoutInflater.from(context).inflate(R.layout.yt_seconds_view, this, true);
        trianglesContainer = findViewById(R.id.triangle_container);
        secondsTextView = findViewById(R.id.tv_seconds);
        icon1 = findViewById(R.id.icon_1);
        icon2 = findViewById(R.id.icon_2);
        icon3 = findViewById(R.id.icon_3);
    }

    public long getCycleDuration() {
        return cycleDuration;
    }

    public void setCycleDuration(long duration) {
        this.cycleDuration = 0L;
    }

    public int getSeconds() {
        return seconds;
    }

    public void setSeconds(int value) {
        this.seconds = value;
        secondsTextView.setText(getContext().getResources().getQuantityString(
                R.plurals.quick_seek_x_second, value, value
        ));
    }

    public boolean isForward() {
        return isForward;
    }

    public void setForward(boolean forward) {
        this.isForward = forward;
        trianglesContainer.setRotation(forward ? 0f : 180f);
    }

    public TextView getTextView() {
        return secondsTextView;
    }

    @DrawableRes
    public int getIcon() {
        return icon;
    }

    public void setIcon(@DrawableRes int value) {
        this.icon = value;
        if (value > 0) {
            icon1.setImageResource(value);
            icon2.setImageResource(value);
            icon3.setImageResource(value);
        }
    }

    public void start() {
        icon1.setAlpha(1f);
        icon2.setAlpha(1f);
        icon3.setAlpha(1f);
    }

    public void stop() {
        icon1.setAlpha(0f);
        icon2.setAlpha(0f);
        icon3.setAlpha(0f);
    }
}
