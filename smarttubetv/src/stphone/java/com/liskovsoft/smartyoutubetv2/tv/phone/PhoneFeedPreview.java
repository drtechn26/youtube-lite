package com.liskovsoft.smartyoutubetv2.tv.phone;

import android.content.Context;

import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

/**
 * Feed inline auto-preview disabled in Youtube Lite to eliminate secondary ExoPlayer overhead.
 */
final class PhoneFeedPreview {
    interface Host {
        boolean previewsWanted();

        Video previewVideoAt(int position);
    }

    PhoneFeedPreview(Context context, RecyclerView list, Host host) {
    }

    void onResume() {
    }

    void onPause() {
    }

    void onFeedChanged() {
    }

    void stopNow() {
    }

    void onVideoOpened(Video video) {
    }
}
