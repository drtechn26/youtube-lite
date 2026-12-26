package com.liskovsoft.smartyoutubetv2.tv.phone;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.AttributeSet;
import android.view.View;

/**
 * Seasonal decorations disabled in Youtube Lite.
 */
public class PhoneSeasonalDecor extends View {
    static final class Config {
        String sleighUrl;
    }

    public PhoneSeasonalDecor(Context context) {
        this(context, null);
    }

    public PhoneSeasonalDecor(Context context, AttributeSet attrs) {
        super(context, attrs);
        setVisibility(GONE);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void setSleigh(Bitmap sleigh) {
    }

    void setConfig(Config config) {
        setVisibility(GONE);
    }

    void setTopInset(float insetPx) {
    }
}
