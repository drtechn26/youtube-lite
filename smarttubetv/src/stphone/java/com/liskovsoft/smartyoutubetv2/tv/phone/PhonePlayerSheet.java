package com.liskovsoft.smartyoutubetv2.tv.phone;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The player's gear, as in the YouTube app: a bottom sheet with Quality, Playback speed, Captions and More settings
 * (SmartTube's full list). Quality is its own sheet: "Auto (recommended)" and the video's resolutions, the chosen one
 * ticked.
 */
final class PhonePlayerSheet {
    interface Host {
        PhonePlaybackFragment player();

        /** The resolution playing now, e.g. "1080p60", or null */
        String playingQuality();

        void openSpeed();

        void openCaptions();

        void openMoreSettings();

        void saveMoment(PhoneMoments.Moment moment);

        /** The video can float in Android's picture in picture window now (a regular video, allowed by Android) */
        boolean canFloat();

        /** Float the video over the app (it stays floating when the app is left), as in NewTube's menu */
        void floatVideo();

        /** Autoplay (the next video plays by itself): its value, and switching it */
        String autoplayLabel();

        void toggleAutoplay();

        /** Playback mode (play next, repeat, shuffle...): its value, and its list */
        String modeLabel();

        void openMode();

        /** Sleep timer: Off, "23 min left" or "End of video" */
        String sleepLabel();

        /** The video playing now (for "end of video") */
        String videoId();
    }

    private PhonePlayerSheet() {
    }

    static void show(Activity activity, PhoneMoments.Moment moment, Runnable download, Host host) {
        Sheet sheet = new Sheet(activity, null);
        PhonePlaybackFragment player = host.player();
        String quality = qualityLabel(activity, host);
        sheet.addRow(R.drawable.ic_phone_tune, activity.getString(R.string.phone_quality), quality, false, () -> {
            sheet.dismiss();
            showQuality(activity, host);
        });
        float speed = player != null ? player.getSpeed() : 1f;
        sheet.addRow(R.drawable.ic_phone_speed, activity.getString(R.string.phone_playback_speed), speedLabel(speed), false, () -> {
            sheet.dismiss();
            host.openSpeed();
        });
        sheet.addRow(R.drawable.ic_phone_cc, activity.getString(R.string.phone_captions), null, false, () -> {
            sheet.dismiss();
            host.openCaptions();
        });
        // (these were buttons on the video; the top bar keeps only cast, captions and this gear, as YouTube's)
        sheet.addRow(R.drawable.ic_phone_autoplay_on, activity.getString(R.string.phone_autoplay), host.autoplayLabel(), false, () -> {
            sheet.dismiss();
            host.toggleAutoplay();
        });
        sheet.addRow(R.drawable.ic_phone_mode_repeat, activity.getString(R.string.phone_playback_mode), host.modeLabel(), false, () -> {
            sheet.dismiss();
            host.openMode();
        });
        sheet.addRow(R.drawable.ic_phone_sleep, activity.getString(R.string.phone_sleep_timer), host.sleepLabel(), false, () -> {
            sheet.dismiss();
            showSleepTimer(activity, host.videoId());
        });
        if (moment != null) {
            sheet.addRow(R.drawable.ic_phone_bookmark, activity.getString(R.string.phone_moment_save), moment.time(), false, () -> {
                sheet.dismiss();
                host.saveMoment(moment);
            });
        }
        if (download != null) {
            sheet.addRow(R.drawable.ic_phone_download, activity.getString(R.string.phone_download), null, false, () -> {
                sheet.dismiss();
                download.run();
            });
        }
        if (host.canFloat()) {
            sheet.addRow(R.drawable.ic_phone_pip, activity.getString(R.string.phone_pip), null, false, () -> {
                sheet.dismiss();
                host.floatVideo();
            });
        }
        sheet.show();
    }

    /** Sleep timer choices: off, minutes, or the end of this video (the one chosen has the check) */
    static void showSleepTimer(Activity activity, String videoId) {
        Sheet sheet = new Sheet(activity, activity.getString(R.string.phone_sleep_timer));
        boolean on = PhoneSleepTimer.isOn();
        int choice = PhoneSleepTimer.choice();
        sheet.addRow(0, activity.getString(R.string.phone_off), null, !on, () -> {
            sheet.dismiss();
            if (PhoneSleepTimer.isOn()) {
                PhoneSleepTimer.stop();
                android.widget.Toast.makeText(activity, R.string.phone_sleep_off, android.widget.Toast.LENGTH_SHORT).show();
            }
        });
        for (int minutes : PhoneSleepTimer.MINUTES) {
            sheet.addRow(0, PhoneSleepTimer.choiceName(activity, minutes), null, on && choice == minutes, () -> {
                sheet.dismiss();
                PhoneSleepTimer.startMinutes(activity, minutes);
                android.widget.Toast.makeText(activity, activity.getString(R.string.phone_sleep_set, PhoneSleepTimer.label(activity)),
                        android.widget.Toast.LENGTH_SHORT).show();
            });
        }
        if (videoId != null) {
            // with what's left of it, as the YouTube app
            sheet.addRow(0, activity.getString(R.string.phone_sleep_end_of_video), PhoneSleepTimer.videoLeft(activity), null,
                    on && choice == -1, () -> {
                sheet.dismiss();
                PhoneSleepTimer.startEndOfVideo(activity, videoId);
                android.widget.Toast.makeText(activity, activity.getString(R.string.phone_sleep_set, PhoneSleepTimer.label(activity)),
                        android.widget.Toast.LENGTH_SHORT).show();
            });
        }
        sheet.show();
    }

    /** Currently playing/chosen resolution and encoding, e.g. "1080p60 · VP9" */
    private static String qualityLabel(Activity activity, Host host) {
        FormatItem chosen = chosenFormat(activity, host.player());
        if (chosen != null) {
            return label(chosen);
        }
        return host.playingQuality();
    }

    static void showQuality(Activity activity, Host host) {
        PhonePlaybackFragment player = host.player();
        List<FormatItem> formats = player != null ? player.getVideoFormats() : null;
        Sheet sheet = new Sheet(activity, activity.getString(R.string.phone_quality));

        FormatItem chosen = chosenFormat(activity, player);
        List<FormatItem> available = new ArrayList<>();
        if (formats != null) {
            for (FormatItem format : formats) {
                if (format == null || format.isDefault() || format.getHeight() <= 0) {
                    continue; // Skip disabled video ("default") entry
                }
                available.add(format);
            }
        }
        Collections.sort(available, (a, b) -> {
            int byHeight = Integer.compare(b.getHeight(), a.getHeight());
            if (byHeight != 0) {
                return byHeight;
            }
            int byFps = Float.compare(b.getFrameRate(), a.getFrameRate());
            if (byFps != 0) {
                return byFps;
            }
            int byCodec = Integer.compare(codecOrder(a), codecOrder(b));
            if (byCodec != 0) {
                return byCodec;
            }
            return Integer.compare(bitrateOf(b), bitrateOf(a));
        });

        for (FormatItem format : available) {
            boolean selected = chosen != null && (chosen == format || chosen.equals(format));
            sheet.addRow(0, label(format), bitrateLabel(format), selected, () -> {
                sheet.dismiss();
                apply(activity, player, format);
            });
        }
        sheet.show();
    }

    private static int codecOrder(FormatItem format) {
        String codec = codecName(format);
        if ("AV1".equals(codec)) return 0;
        if ("VP9".equals(codec)) return 1;
        if ("AVC".equals(codec)) return 2;
        return 3;
    }

    private static int bitrateOf(FormatItem format) {
        if (format == null || format.getTrack() == null || format.getTrack().format == null) {
            return -1;
        }
        return format.getTrack().format.bitrate;
    }

    private static String codecName(FormatItem format) {
        if (format == null || format.getTrack() == null || format.getTrack().format == null) {
            return "";
        }
        String shortName = com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.TrackSelectorUtil
                .codecNameShort(format.getTrack().format.codecs);
        return shortName != null ? shortName.toUpperCase(java.util.Locale.US) : "";
    }

    private static String bitrateLabel(FormatItem format) {
        int bitrate = bitrateOf(format);
        if (bitrate <= 0) {
            return null;
        }
        if (bitrate >= 1_000_000) {
            return String.format(java.util.Locale.US, "%.1f Mbps", bitrate / 1_000_000f);
        }
        return Math.round(bitrate / 1_000f) + " kbps";
    }

    /** The resolution/encoding currently selected, or null */
    private static FormatItem chosenFormat(Activity activity, PhonePlaybackFragment player) {
        List<FormatItem> formats = player != null ? player.getVideoFormats() : null;
        if (formats == null) {
            return null;
        }
        for (FormatItem format : formats) {
            if (format != null && format.isSelected()) {
                return format.isDefault() || format.getHeight() <= 0 ? null : format;
            }
        }
        return null;
    }

    private static void apply(Activity activity, PhonePlaybackFragment player, FormatItem format) {
        if (player == null || format == null) {
            return;
        }
        player.setFormat(format);
        PlayerData.instance(activity).setFormat(format); // Remember chosen quality for next videos
        if (!player.containsMedia()) {
            player.reloadPlayback();
        }
    }

    /** e.g. "1080p60 · VP9", "2160p60 · AV1 HDR", "720p · AVC" */
    static String label(FormatItem format) {
        int fps = Math.round(format.getFrameRate());
        String base = format.getHeight() + "p" + (fps >= 48 ? String.valueOf(fps) : "");
        String codec = codecName(format);
        boolean hdr = format.getTrack() != null && format.getTrack().format != null
                && com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.TrackSelectorUtil.isHdrFormat(format.getTrack().format);
        boolean highBitrate = format.getTrack() != null && format.getTrack().format != null
                && com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.TrackSelectorUtil.isHighBitrateFormat(format.getTrack().format);
        StringBuilder sb = new StringBuilder(base);
        if (!TextUtils.isEmpty(codec)) {
            sb.append(" · ").append(codec);
        }
        if (hdr) {
            sb.append(" HDR");
        }
        if (highBitrate) {
            sb.append(" HQ");
        }
        return sb.toString();
    }

    private static String speedLabel(float speed) {
        if (Math.abs(speed - 1f) < 0.01f) {
            return "Normal";
        }
        String text = String.valueOf(speed);
        return (text.endsWith(".0") ? text.substring(0, text.length() - 2) : text) + "x";
    }

    /** A bottom sheet: a handle, an optional title, rows */
    static final class Sheet {
        private final Activity mActivity;
        private final Dialog mDialog;
        private final LinearLayout mRows;
        private final float mDensity;

        Sheet(Activity activity, String title) {
            mActivity = activity;
            mDensity = PhoneSheetLayout.screen().density; // the phone's own (see PhoneSheetLayout.screen)
            mDialog = new Dialog(activity);
            mDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

            PhoneSheetLayout root = new PhoneSheetLayout(activity);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundResource(R.drawable.phone_sheet_bg);
            root.setPadding(0, dp(8), 0, dp(10));
            root.setClickable(true);
            root.setOnDismiss(mDialog::dismiss); // swiped down: closed

            View handle = new View(activity);
            handle.setBackgroundResource(R.drawable.phone_handle);
            LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams(dp(40), dp(4));
            handleParams.gravity = Gravity.CENTER_HORIZONTAL;
            handleParams.bottomMargin = dp(8);
            root.addView(handle, handleParams);

            if (!TextUtils.isEmpty(title)) {
                TextView heading = new TextView(activity);
                heading.setText(title);
                heading.setTextColor(color(R.color.phone_text));
                heading.setTextSize(TypedValue.COMPLEX_UNIT_PX, PhoneSheetLayout.sp(16));
                heading.setPadding(dp(24), dp(6), dp(24), dp(10));
                root.addView(heading);
                View divider = new View(activity);
                divider.setBackgroundColor(color(R.color.phone_divider));
                root.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
            }

            mRows = new LinearLayout(activity);
            mRows.setOrientation(LinearLayout.VERTICAL);
            ScrollView scroll = new ScrollView(activity);
            scroll.addView(mRows);
            root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            // Around the sheet (its sides in landscape): a tap there closes it
            android.widget.FrameLayout frame = new android.widget.FrameLayout(activity);
            frame.setOnClickListener(v -> mDialog.dismiss());
            frame.addView(root, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
            mDialog.setContentView(frame);
            mDialog.setCanceledOnTouchOutside(true);
            PhoneSheetLayout.configureDialog(mActivity, mDialog, frame, root);
        }

        /** icon 0: the tick column (ticked when selected); value: shown on the right */
        void addRow(int icon, String text, String value, boolean selected, Runnable onClick) {
            addRow(icon, text, null, value, selected, onClick);
        }

        /** subtitle: a second, smaller line under the text */
        void addRow(int icon, String text, String subtitle, String value, boolean selected, Runnable onClick) {
            LinearLayout row = new LinearLayout(mActivity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(48));
            row.setPadding(dp(24), 0, dp(24), 0);
            row.setBackgroundResource(R.drawable.phone_ripple);
            row.setOnClickListener(v -> onClick.run());

            ImageView image = new ImageView(mActivity);
            image.setImageResource(icon != 0 ? icon : R.drawable.ic_phone_check);
            image.setImageTintList(ColorStateList.valueOf(color(R.color.phone_text)));
            image.setVisibility(icon != 0 || selected ? View.VISIBLE : View.INVISIBLE);
            row.addView(image, new LinearLayout.LayoutParams(dp(24), dp(24)));

            TextView label = new TextView(mActivity);
            label.setText(text);
            label.setTextColor(color(R.color.phone_text));
            label.setTextSize(TypedValue.COMPLEX_UNIT_PX, PhoneSheetLayout.sp(15));
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            labelParams.setMarginStart(dp(32));
            if (TextUtils.isEmpty(subtitle)) {
                row.addView(label, labelParams);
            } else {
                LinearLayout texts = new LinearLayout(mActivity);
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.setPadding(0, dp(8), 0, dp(8));
                texts.addView(label);
                TextView second = new TextView(mActivity);
                second.setText(subtitle);
                second.setTextColor(color(R.color.phone_text_2));
                second.setTextSize(TypedValue.COMPLEX_UNIT_PX, PhoneSheetLayout.sp(13));
                texts.addView(second);
                row.addView(texts, labelParams);
            }

            if (!TextUtils.isEmpty(value)) {
                TextView right = new TextView(mActivity);
                right.setText(value);
                right.setTextColor(color(R.color.phone_text_2));
                right.setTextSize(TypedValue.COMPLEX_UNIT_PX, PhoneSheetLayout.sp(14));
                LinearLayout.LayoutParams rightParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rightParams.setMarginStart(dp(12));
                row.addView(right, rightParams);
            }
            mRows.addView(row);
        }

        /** Anything else, in the rows' column */
        void addView(View view) {
            mRows.addView(view);
        }

        void setOnDismiss(Runnable onDismiss) {
            mDialog.setOnDismissListener(d -> onDismiss.run());
        }

        void show() {
            if (!mActivity.isFinishing() && !mActivity.isDestroyed()) {
                mDialog.show();
            }
        }

        void dismiss() {
            mDialog.dismiss();
        }

        private int color(int res) {
            return mActivity.getResources().getColor(res);
        }

        int dp(float value) {
            return Math.round(value * mDensity);
        }
    }
}
