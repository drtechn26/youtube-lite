package com.liskovsoft.smartyoutubetv2.tv.phone;

import android.app.Activity;

/**
 * Floating update banner disabled in Youtube Lite.
 */
final class PhoneUpdateBanner {
    private PhoneUpdateBanner() {
    }

    static int heightOn(Activity activity) {
        return 0;
    }

    static void show(Activity activity, int build) {
    }
}
