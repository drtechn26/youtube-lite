package com.liskovsoft.smartyoutubetv2.tv.phone;

import android.content.Context;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Lightweight zero-animation loading placeholder (no shimmer, no rounded corners).
 */
final class PhoneSkeleton extends LinearLayout {
    PhoneSkeleton(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setBackgroundColor(getResources().getColor(R.color.phone_bg));
        setVisibility(GONE);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void start() {
        setVisibility(GONE);
    }

    void stop() {
        setVisibility(GONE);
    }

    boolean isShowing() {
        return false;
    }

    static FrameLayout.LayoutParams layoutParams() {
        return new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        );
    }
}
