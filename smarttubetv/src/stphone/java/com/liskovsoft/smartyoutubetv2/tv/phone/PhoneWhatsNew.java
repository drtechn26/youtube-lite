package com.liskovsoft.smartyoutubetv2.tv.phone;

import android.app.Activity;
import android.content.Context;
import android.view.View;

/**
 * What's New popup disabled in Youtube Lite.
 */
final class PhoneWhatsNew {
    static final class Feature {
        final int icon;
        final String title;
        final String text;

        Feature(int icon, String title, String text) {
            this.icon = icon;
            this.title = title;
            this.text = text;
        }
    }

    private static final Feature[] EMPTY = new Feature[0];

    private PhoneWhatsNew() {
    }

    static Feature[] latestFeatures() {
        return EMPTY;
    }

    static boolean hasUnread(Context context) {
        return false;
    }

    static void markRead(Context context) {
    }

    static void showAfterUpdate(Activity activity) {
    }

    static View featureRow(Context context, Feature feature, float d, int text, int text2) {
        return new View(context);
    }
}
