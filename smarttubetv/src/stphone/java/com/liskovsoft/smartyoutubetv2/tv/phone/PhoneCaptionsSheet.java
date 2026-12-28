package com.liskovsoft.smartyoutubetv2.tv.phone;

import android.app.Activity;
import android.text.TextUtils;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers.PlayerUIController;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track.SubtitleTrack;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Sharp flat bottom sheet for captions: Off, default language preset (prefers original track, falls back to
 * auto-translate), available original subtitles, and auto-translate tracks (with Indonesian pinned to the top).
 */
final class PhoneCaptionsSheet {
    private static final String[][] PRESET_LANGS = {
            {"id", "Bahasa Indonesia"},
            {"en", "English"},
            {"ja", "日本語 (Japanese)"},
            {"ko", "한국어 (Korean)"},
            {"ms", "Bahasa Melayu"},
            {"es", "Español"},
            {"ar", "العربية (Arabic)"}
    };

    private PhoneCaptionsSheet() {
    }

    static void show(Activity activity, PhonePlaybackFragment player, Runnable onChanged) {
        if (activity == null || player == null) {
            return;
        }
        PlayerData playerData = PlayerData.instance(activity);
        List<FormatItem> all = player.getSubtitleFormats();
        List<FormatItem> available = new ArrayList<>();
        List<FormatItem> auto = new ArrayList<>();
        FormatItem selected = null;
        if (all != null) {
            for (FormatItem item : all) {
                if (item == null || item.isDefault() || TextUtils.isEmpty(item.getLanguage())) {
                    continue;
                }
                if (item.isSelected()) {
                    selected = item;
                }
                if (SubtitleTrack.isAuto(item.getLanguage())) {
                    auto.add(item);
                } else {
                    available.add(item);
                }
            }
        }

        // Pin Indonesian to the top of auto-translate list
        Collections.sort(auto, (a, b) -> {
            boolean aId = PlayerUIController.matchesSubtitleLanguage(a, "id");
            boolean bId = PlayerUIController.matchesSubtitleLanguage(b, "id");
            if (aId != bId) {
                return aId ? -1 : 1;
            }
            return String.valueOf(a.getLanguage()).compareToIgnoreCase(String.valueOf(b.getLanguage()));
        });

        boolean enabled = playerData.isSubtitlesGloballyEnabled() && selected != null;
        PhonePlayerSheet.Sheet sheet = new PhonePlayerSheet.Sheet(activity, activity.getString(R.string.phone_captions));

        sheet.addRow(0, activity.getString(R.string.phone_captions_off), null, !enabled, () -> {
            sheet.dismiss();
            playerData.setSubtitlesGloballyEnabled(false);
            player.setFormat(FormatItem.SUBTITLE_NONE);
            playerData.setFormat(FormatItem.SUBTITLE_NONE);
            player.setButtonState(R.id.lb_control_closed_captioning,
                    com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI.BUTTON_OFF);
            if (onChanged != null) onChanged.run();
        });

        // Preset default language row
        String prefLang = playerData.getSubtitleLanguage();
        sheet.addRow(R.drawable.ic_phone_tune, activity.getString(R.string.phone_captions_default_lang),
                langLabel(prefLang), false, () -> {
                    sheet.dismiss();
                    showDefaultLanguagePicker(activity, player, onChanged);
                });

        if (available.isEmpty() && auto.isEmpty()) {
            sheet.addRow(0, activity.getString(R.string.phone_captions_none), null, false, sheet::dismiss);
            sheet.show();
            return;
        }

        if (!available.isEmpty()) {
            sheet.addRow(0, activity.getString(R.string.phone_captions_available), null, false, () -> {});
            for (FormatItem item : available) {
                boolean isSel = enabled && item == selected;
                sheet.addRow(0, cleanLabel(item), null, isSel, () -> {
                    sheet.dismiss();
                    selectTrack(player, playerData, item, onChanged);
                });
            }
        }

        if (!auto.isEmpty()) {
            sheet.addRow(0, activity.getString(R.string.phone_captions_auto_translate), null, false, () -> {});
            for (FormatItem item : auto) {
                boolean isSel = enabled && item == selected;
                sheet.addRow(0, cleanLabel(item), "Auto", isSel, () -> {
                    sheet.dismiss();
                    selectTrack(player, playerData, item, onChanged);
                });
            }
        }

        sheet.show();
    }

    private static void showDefaultLanguagePicker(Activity activity, PhonePlaybackFragment player, Runnable onChanged) {
        PlayerData playerData = PlayerData.instance(activity);
        String current = playerData.getSubtitleLanguage();
        PhonePlayerSheet.Sheet sheet = new PhonePlayerSheet.Sheet(activity,
                activity.getString(R.string.phone_captions_default_lang));
        for (String[] entry : PRESET_LANGS) {
            boolean sel = entry[0].equalsIgnoreCase(current) || ("id".equals(entry[0]) && "in".equalsIgnoreCase(current));
            sheet.addRow(0, entry[1], entry[0], sel, () -> {
                sheet.dismiss();
                playerData.setSubtitleLanguage(entry[0]);
                if (playerData.isSubtitlesGloballyEnabled()) {
                    FormatItem best = PlayerUIController.resolveBestSubtitleFormat(player.getSubtitleFormats(), entry[0]);
                    if (best != null) {
                        player.setFormat(best);
                        playerData.setFormat(best);
                        player.setButtonState(R.id.lb_control_closed_captioning,
                                com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI.BUTTON_ON);
                    }
                }
                if (onChanged != null) onChanged.run();
            });
        }
        sheet.show();
    }

    private static void selectTrack(PhonePlaybackFragment player, PlayerData playerData,
                                    FormatItem item, Runnable onChanged) {
        playerData.setSubtitlesGloballyEnabled(true);
        player.setFormat(item);
        playerData.setFormat(item);
        player.setButtonState(R.id.lb_control_closed_captioning,
                com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI.BUTTON_ON);
        if (onChanged != null) {
            onChanged.run();
        }
    }

    private static String cleanLabel(FormatItem item) {
        String lang = item.getLanguage();
        if (lang == null) return "";
        return SubtitleTrack.trimIfAuto(lang);
    }

    private static String langLabel(String code) {
        if (code == null || code.isEmpty()) return "Indonesia";
        if ("in".equalsIgnoreCase(code) || "id".equalsIgnoreCase(code)) return "Indonesia";
        for (String[] entry : PRESET_LANGS) {
            if (entry[0].equalsIgnoreCase(code)) {
                return entry[1];
            }
        }
        return code;
    }
}
