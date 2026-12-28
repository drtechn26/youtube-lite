package com.liskovsoft.smartyoutubetv2.tv.phone;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Settings › App icon and App name: StreamTube's (the default) or YouTube's. Each of the four pairs is a launcher alias
 * of the start screen (see the phone manifest): exactly one is on. The status bar icon and the app's own mark (top
 * bar, sign in, updates, What's new) follow the icon; the top bar's name follows the name.
 */
final class PhoneAppIcon {
    static final int STREAMTUBE = 0;
    static final int YOUTUBE = 1;

    private static final String PREFIX = "com.liskovsoft.smartyoutubetv2.tv.phone.";
    /** [icon][name] */
    private static final String[][] ALIASES = {
            {PREFIX + "LauncherStreamTube", PREFIX + "LauncherStreamTubeNamedYouTube"},
            {PREFIX + "LauncherYouTube", PREFIX + "LauncherYouTubeNamedYouTube"}};

    private PhoneAppIcon() {
    }

    private static boolean enabled(Context context, String alias) {
        try {
            return context.getPackageManager().getComponentEnabledSetting(new ComponentName(context, alias))
                    == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
        } catch (Exception e) {
            return false;
        }
    }

    /** Always YouTube icon and name */
    private static int[] current(Context context) {
        return new int[] {YOUTUBE, YOUTUBE};
    }

    static int get(Context context) {
        return YOUTUBE;
    }

    static int getName(Context context) {
        return YOUTUBE;
    }

    static void set(Context context, int icon) {
        apply(context, YOUTUBE, YOUTUBE);
    }

    static void setName(Context context, int name) {
        apply(context, YOUTUBE, YOUTUBE);
    }

    private static void apply(Context context, int icon, int name) {
        PackageManager pm = context.getPackageManager();
        pm.setComponentEnabledSetting(new ComponentName(context, ALIASES[YOUTUBE][YOUTUBE]),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
        for (int i = 0; i < 2; i++) {
            for (int n = 0; n < 2; n++) {
                if (i != YOUTUBE || n != YOUTUBE) {
                    pm.setComponentEnabledSetting(new ComponentName(context, ALIASES[i][n]),
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
                }
            }
        }
    }

    static int nameRes(int icon) {
        return R.string.phone_app_icon_youtube;
    }

    static int appNameRes(int name) {
        return R.string.phone_app_name_youtube;
    }

    /** The small icon of the app's notifications (status bar) */
    static int notificationIcon(Context context) {
        return R.drawable.ic_phone_notify_yt;
    }

    /** The app's own mark inside the app (top bar, sign in, updates) */
    static int brandRes(Context context) {
        return R.drawable.phone_brand_yt;
    }

    /** A screen's mark and name (views tagged phone_brand / phone_brand_name) follow the choice */
    static void applyTo(View root) {
        if (root == null) {
            return;
        }
        Context context = root.getContext();
        View mark = root.findViewWithTag("phone_brand");
        if (mark instanceof ImageView) {
            ((ImageView) mark).setImageResource(brandRes(context));
        }
        View name = root.findViewWithTag("phone_brand_name");
        if (name instanceof TextView) {
            TextView text = (TextView) name;
            boolean youtube = getName(context) == YOUTUBE;
            text.setText(youtube ? R.string.phone_label_youtube : R.string.phone_brand_name);
            // Named YouTube: sized and spaced as the YouTube app's top bar, measured from it: the gap 9% of the logo's
            // width, the word 59% of it tall and 2.1 times as wide, a hair lower than the logo's middle
            if (text.getTag(R.id.phone_brand_size) == null) {
                text.setTag(R.id.phone_brand_size, new float[] {text.getTextSize(), text.getLetterSpacing()});
            }
            float[] original = (float[]) text.getTag(R.id.phone_brand_size);
            float density = context.getResources().getDisplayMetrics().scaledDensity;
            text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, youtube ? 18f * density : original[0]);
            text.setLetterSpacing(youtube ? -0.01f : original[1]);
            if (text.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams) {
                android.view.ViewGroup.MarginLayoutParams params = (android.view.ViewGroup.MarginLayoutParams) text.getLayoutParams();
                int gap = youtube ? Math.round(2.4f * context.getResources().getDisplayMetrics().density) : 0;
                if (params.getMarginStart() != gap) {
                    params.setMarginStart(gap);
                    text.setLayoutParams(params);
                }
            }
            text.setTranslationY(youtube ? 0.5f * context.getResources().getDisplayMetrics().density : 0f);
        }
    }
}
