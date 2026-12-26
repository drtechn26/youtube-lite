package com.github.vkay94.dtpv;

import androidx.annotation.Nullable;

public interface DoubleTapPlayerView {
    int getPlayerWidth();

    boolean isDoubleTapEnabled();

    void setDoubleTapEnabled(boolean enabled);

    long getDoubleTapDelay();

    void setDoubleTapDelay(long delay);

    DoubleTapPlayerView controller(@Nullable PlayerDoubleTapListener controller);

    boolean isInDoubleTapMode();

    void keepInDoubleTapMode();

    void cancelInDoubleTapMode();
}
