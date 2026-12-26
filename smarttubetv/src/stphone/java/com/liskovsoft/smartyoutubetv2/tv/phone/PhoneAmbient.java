package com.liskovsoft.smartyoutubetv2.tv.phone;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.View;

/**
 * Ambient glow disabled in Youtube Lite for maximum speed and minimal GPU/battery usage.
 */
final class PhoneAmbient {
    PhoneAmbient(Context context, View root, View videoBox, View details, int background) {
    }

    static boolean isDark(int background) {
        return false;
    }

    void setStrength(float strength) {
    }

    void setCinema(boolean cinema) {
    }

    boolean isCinema() {
        return false;
    }

    void setSide(boolean side) {
    }

    void keepAttached() {
    }

    boolean isActive() {
        return false;
    }

    void setActive(boolean active) {
    }

    void show(Bitmap frame) {
    }
}
