package com.liskovsoft.smartyoutubetv2.tv.phone;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.android.exoplayer2.SimpleExoPlayer;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.List;

/**
 * The music player (songs opened from the Music page), in the style of YouTube Music and Spotify: a background glowing
 * in the colours of the song's artwork, gently pulsing while it plays; the big artwork (swipe it sideways for the next
 * or previous song); title, artist and like; the line being sung, in a coloured pill under the title (tap it: the
 * lyrics take the artwork's place, the line being sung lit up; the little artwork in their corner brings it back); a
 * seek bar; shuffle, previous, play, next and repeat.
 *
 * It's a layer over the video player screen: the same player plays underneath, so the queue, background playback and
 * the mini player (a music pill, see PhoneMusicPill) work as for videos. "Video" (top right) shows the video instead.
 */
final class PhoneMusicPlayer {
    interface Host {
        SimpleExoPlayer exo();

        Video video();

        void togglePlay();

        void next();

        void previous();

        /** Down arrow: the player goes small (the music pill) */
        void minimize();

        /** "Video": back to the video player for this song */
        void showVideo();

        /** Shuffle or repeat was turned on or off */
        void onModesChanged();

        /** The songs that play after this one, in order (shuffle's pick first) */
        List<Video> upNext();

        /** The songs played before this one, oldest first (Cover Flow's left side) */
        List<Video> before();

        /** A song picked in Up next */
        void play(Video video);

        /** Up next put in a new order */
        void reorder(List<Video> upNext);
    }

    private static final long TICK_MS = 200;

    private final Activity mActivity;
    private final Host mHost;
    private final boolean mOffline;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final FrameLayout mRoot;
    private final View mBackground;
    /** The artwork itself, blurred and much bigger, turning slowly behind everything (Android 12 and later) */
    private final ImageView mSkyArt;
    private ValueAnimator mSkyTurn;
    /** Clouds of the song's colours drifting over it */
    private final PhoneMusicFx.Sky mSky;
    /** The play button's glow */
    private final PhoneMusicFx.Halo mPlayHalo;
    /** The coloured glow under the other buttons when pressed */
    private final android.graphics.drawable.RippleDrawable[] mPressGlows = new android.graphics.drawable.RippleDrawable[2];
    /** The song's mood, drawn faintly behind everything (see PhoneMood) */
    private final PhoneMood.Backdrop mMood;
    private final LinearLayout mColumn;
    private final FrameLayout mStage;
    private final FrameLayout mArtFrame;
    private final ImageView mArt;
    /** Behind a music video's thumbnail (shown whole): the same picture, blurred, filling the square */
    private final ImageView mArtFill;
    private final FrameLayout mLyricsPanel;
    private final ScrollView mLyricsScroll;
    private final LinearLayout mLyricsList;
    private final ImageView mBackToArt;
    private final TextView mSource;
    private final TextView mTitle;
    private final TextView mArtist;
    private final LinearLayout mLyricChip;
    private final Bars mChipBars;
    private final TextView mChipLine;
    private final SeekBar mSeek;
    private final TextView mElapsed;
    private final TextView mLeft;
    private final ImageView mPlay;
    private final ImageView mShuffle;
    private final ImageView mRepeat;
    /** Behind the artwork: the song's colours glowing around it */
    private final PhoneMusicFx.Aura mAura;
    /** Over the artwork: a glare sweeping across it when a song starts */
    private final PhoneMusicFx.Glare mGlare = new PhoneMusicFx.Glare();
    /** Under the controls: the next song bar and YT Music-style Up next / Lyrics tabs */
    private final LinearLayout mUpNext;
    private final TextView mUpNextTitle;
    private TextView mTabLyrics;
    private final PhoneMusicQueue mQueue;
    /** Cover Flow: the player in landscape, and over it in portrait from a long press on the artwork */
    private final PhoneMusicFlow mFlow;
    private final ScrollView mScroll;
    private int mUpNextTicks;

    private boolean mShown;
    private boolean mSeeking;
    private boolean mLyricsOpen;
    private String mVideoId;
    private PhoneLyrics.Lyrics mLyrics;
    private int mLyricIndex = -2;
    /** How much later than their own times the lyrics show for this song (set by the user, kept per song) */
    /** timed() when the lines were last drawn: they're redrawn when it changes (the length becomes known) */
    private boolean mDrawnTimed;
    /** Solid flat header above lyrics panel */
    private View mLyricsHeader;
    private int mColor = 0xFF000000;
    /** Playing: the background's turn and the artwork's size follow it */
    private boolean mPulsing;
    /** After a swipe: the side the next artwork comes in from (1 from the right, -1 from the left), 0 none */
    private int mEnterFrom;

    private final Runnable mTick = new Runnable() {
        @Override
        public void run() {
            if (!mShown) {
                return;
            }
            update();
            mHandler.postDelayed(this, TICK_MS);
        }
    };

    PhoneMusicPlayer(Activity activity, Host host) {
        this(activity, host, false);
    }

    PhoneMusicPlayer(Activity activity, Host host, boolean offline) {
        mOffline = offline;
        mActivity = activity;
        mHost = host;
        Context context = activity;

        mRoot = new FrameLayout(context);
        mRoot.setClickable(true); // touches stay here
        mRoot.setVisibility(View.GONE);
        mRoot.setBackgroundColor(Color.BLACK);

        mBackground = new View(context);
        mBackground.setBackgroundColor(Color.BLACK);
        mRoot.addView(mBackground, match());

        // Keep views initialized for compatibility but hidden (zero blur, zero gradients)
        mSkyArt = new ImageView(context);
        mSkyArt.setVisibility(View.GONE);
        mRoot.addView(mSkyArt, new FrameLayout.LayoutParams(1, 1));
        mSky = new PhoneMusicFx.Sky(context);
        mSky.setVisibility(View.GONE);
        mRoot.addView(mSky, match());
        mMood = new PhoneMood.Backdrop(context);
        mMood.setVisibility(View.GONE);
        mRoot.addView(mMood, match());

        ScrollView scroll = new ScrollView(context);
        mScroll = scroll;
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        mRoot.addView(scroll, match());
        mColumn = new LinearLayout(context);
        mColumn.setOrientation(LinearLayout.VERTICAL);
        mColumn.setPadding(dp(24), 0, dp(24), dp(24));
        scroll.addView(mColumn, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Top: down arrow, "Playing from …", Video
        LinearLayout top = new LinearLayout(context);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(0, dp(8), 0, dp(8));
        ImageView down = icon(context, R.drawable.ic_phone_collapse, 26);
        down.setOnClickListener(v -> mHost.minimize());
        down.setContentDescription(context.getString(R.string.phone_music_minimize));
        top.addView(down, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout playing = new LinearLayout(context);
        playing.setOrientation(LinearLayout.VERTICAL);
        playing.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView playingFrom = text(context, 11, 0xB3FFFFFF, false);
        playingFrom.setText(R.string.phone_music_playing_from);
        playingFrom.setLetterSpacing(0.12f);
        playingFrom.setAllCaps(true);
        playing.addView(playingFrom);
        mSource = text(context, 14, Color.WHITE, true);
        mSource.setSingleLine(true);
        mSource.setEllipsize(TextUtils.TruncateAt.END);
        playing.addView(mSource);
        top.addView(playing, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView video = text(context, 13, Color.WHITE, true);
        video.setText(R.string.phone_music_video);
        video.setGravity(Gravity.CENTER);
        video.setPadding(dp(14), 0, dp(14), 0);
        GradientDrawable videoBg = new GradientDrawable();
        videoBg.setCornerRadius(0f);
        videoBg.setColor(0xFF1F1F1F);
        videoBg.setStroke(Math.max(1, dp(1)), 0xFF333333);
        video.setBackground(videoBg);
        video.setOnClickListener(v -> mHost.showVideo());
        if (offline) video.setVisibility(View.GONE);
        top.addView(video, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(32)));
        mColumn.addView(top);

        // The stage: the artwork, or the lyrics in its place (flat sharp square)
        int stageSize = context.getResources().getDisplayMetrics().widthPixels - dp(48);
        mStage = new FrameLayout(context);
        mStage.setClipChildren(true);
        LinearLayout.LayoutParams stageParams = new LinearLayout.LayoutParams(stageSize, stageSize);
        stageParams.topMargin = dp(16);
        stageParams.gravity = Gravity.CENTER_HORIZONTAL;
        mColumn.addView(mStage, stageParams);
        mColumn.setClipChildren(true);
        mColumn.setClipToPadding(true);
        mAura = new PhoneMusicFx.Aura(context);
        mAura.setVisibility(View.GONE);
        mStage.addView(mAura, new FrameLayout.LayoutParams(1, 1));

        mArtFrame = new FrameLayout(context);
        mArtFrame.setElevation(0f);
        mArtFrame.setBackgroundColor(0xFF111111);
        mArtFill = new ImageView(context);
        mArtFill.setVisibility(View.GONE);
        mArtFrame.addView(mArtFill, match());
        mArt = new ImageView(context);
        mArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mArtFrame.addView(mArt, match());
        mStage.addView(mArtFrame, match());
        mArtFrame.setForeground(mGlare);
        mArtFrame.setContentDescription(context.getString(R.string.phone_music_artwork));
        setupArtSwipe(scroll);

        // YouTube Music-style flat sharp lyrics panel
        mLyricsPanel = new FrameLayout(context);
        mLyricsPanel.setVisibility(View.GONE);
        mLyricsPanel.setElevation(0f);
        GradientDrawable lyricsBg = new GradientDrawable();
        lyricsBg.setColor(0xFF0A0A0A);
        lyricsBg.setCornerRadius(0f);
        lyricsBg.setStroke(Math.max(1, dp(1)), 0xFF262626);
        mLyricsPanel.setBackground(lyricsBg);
        mLyricsScroll = new ScrollView(context);
        mLyricsScroll.setVerticalScrollBarEnabled(false);
        mLyricsScroll.setVerticalFadingEdgeEnabled(false);
        mLyricsList = new LinearLayout(context);
        mLyricsList.setOrientation(LinearLayout.VERTICAL);
        mLyricsList.setPadding(dp(20), dp(64), dp(20), dp(80));
        mLyricsScroll.addView(mLyricsList);
        mLyricsPanel.addView(mLyricsScroll, match());

        LinearLayout lyricsHeader = new LinearLayout(context);
        lyricsHeader.setGravity(Gravity.CENTER_VERTICAL);
        lyricsHeader.setBackgroundColor(0xFF0A0A0A);
        lyricsHeader.setPadding(dp(20), dp(10), dp(10), dp(10));
        TextView lyricsTitle = text(context, 13, 0xB3FFFFFF, true);
        lyricsTitle.setText(R.string.phone_music_tab_lyrics);
        lyricsTitle.setAllCaps(true);
        lyricsTitle.setLetterSpacing(0.1f);
        lyricsHeader.addView(lyricsTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mBackToArt = new ImageView(context);
        mBackToArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mBackToArt.setOnClickListener(v -> showLyrics(false));
        mBackToArt.setContentDescription(context.getString(R.string.phone_music_artwork));
        lyricsHeader.addView(mBackToArt, new LinearLayout.LayoutParams(dp(36), dp(36)));
        mLyricsHeader = lyricsHeader;
        mLyricsPanel.addView(lyricsHeader, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56), Gravity.TOP));
        View headerDivider = new View(context);
        headerDivider.setBackgroundColor(0xFF262626);
        FrameLayout.LayoutParams divParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)), Gravity.TOP);
        divParams.topMargin = dp(56);
        mLyricsPanel.addView(headerDivider, divParams);
        mStage.addView(mLyricsPanel, match());

        // Title and artist
        LinearLayout titleRow = new LinearLayout(context);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setPadding(dp(2), dp(28), 0, 0);
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        mTitle = text(context, 22, Color.WHITE, true);
        mTitle.setMaxLines(2);
        mTitle.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(mTitle);
        mArtist = text(context, 15, 0xB3FFFFFF, false);
        mArtist.setSingleLine(true);
        mArtist.setEllipsize(TextUtils.TruncateAt.END);
        mArtist.setPadding(0, dp(2), 0, 0);
        words.addView(mArtist);
        titleRow.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView download = icon(context, R.drawable.ic_phone_download, 22);
        download.setContentDescription(context.getString(R.string.phone_download_audio));
        download.setOnClickListener(v -> PhoneDownloads.showOptions(activity, mHost.video(), false, true));
        LinearLayout.LayoutParams downloadParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        downloadParams.setMarginStart(dp(8));
        if (offline) download.setVisibility(View.GONE);
        titleRow.addView(download, downloadParams);
        mColumn.addView(titleRow);

        // The line being sung: a coloured pill with little moving bars (tap: all the lyrics)
        mLyricChip = new LinearLayout(context);
        mLyricChip.setGravity(Gravity.CENTER_VERTICAL);
        mLyricChip.setPadding(dp(2), dp(6), 0, dp(6));
        mLyricChip.setVisibility(View.GONE);
        mLyricChip.setOnClickListener(v -> showLyrics(!mLyricsOpen));
        mLyricChip.setContentDescription(context.getString(R.string.phone_music_lyrics));
        mChipBars = new Bars(context);
        mLyricChip.addView(mChipBars, new LinearLayout.LayoutParams(dp(16), dp(16)));
        mChipLine = text(context, 14, Color.WHITE, false);
        mChipLine.setSingleLine(true);
        mChipLine.setEllipsize(TextUtils.TruncateAt.END);
        mChipLine.setPadding(dp(10), 0, 0, 0);
        mLyricChip.addView(mChipLine, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipParams.topMargin = dp(4);
        mColumn.addView(mLyricChip, chipParams);

        // Seek bar and times (sharp 0dp track and square white thumb)
        mSeek = new SeekBar(context);
        mSeek.setMax(1000);
        mSeek.setPadding(dp(6), dp(16), dp(6), dp(8));
        mSeek.setProgressDrawable(context.getDrawable(R.drawable.phone_music_seek_track));
        mSeek.setThumb(context.getDrawable(R.drawable.phone_seek_thumb_white));
        mSeek.setSplitTrack(false);
        mSeek.setThumbOffset(dp(6));
        mSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    SimpleExoPlayer exo = mHost.exo();
                    if (exo != null && exo.getDuration() > 0) {
                        long position = exo.getDuration() * progress / 1000;
                        mElapsed.setText(time(position));
                        mLeft.setText("-" + time(exo.getDuration() - position));
                    }
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                mSeeking = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                mSeeking = false;
                SimpleExoPlayer exo = mHost.exo();
                if (exo != null && exo.getDuration() > 0) {
                    exo.seekTo(exo.getDuration() * seekBar.getProgress() / 1000);
                }
            }
        });
        mColumn.addView(mSeek, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));
        FrameLayout times = new FrameLayout(context);
        times.setPadding(dp(4), 0, dp(4), 0);
        mElapsed = text(context, 12, 0xB3FFFFFF, false);
        times.addView(mElapsed, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START));
        mLeft = text(context, 12, 0xB3FFFFFF, false);
        times.addView(mLeft, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END));
        mColumn.addView(times);

        // Shuffle, previous, play, next, repeat
        LinearLayout controls = new LinearLayout(context);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        controls.setPadding(0, dp(10), 0, dp(6));
        mShuffle = icon(context, R.drawable.ic_phone_mode_shuffle, 24);
        mShuffle.setContentDescription(context.getString(R.string.phone_music_shuffle));
        mShuffle.setOnClickListener(v -> toggleMode(PlayerConstants.PLAYBACK_MODE_SHUFFLE));
        ImageView previous = icon(context, R.drawable.ic_phone_prev, 36);
        previous.setOnClickListener(v -> change(-1));
        mPlay = new ImageView(context);
        mPlay.setScaleType(ImageView.ScaleType.CENTER);
        mPlay.setBackgroundColor(Color.WHITE);
        mPlay.setImageTintList(android.content.res.ColorStateList.valueOf(Color.BLACK));
        mPlay.setElevation(0f);
        mPlay.setOnClickListener(v -> {
            mHost.togglePlay();
            mHandler.postDelayed(this::update, 50);
        });
        ImageView next = icon(context, R.drawable.ic_phone_next, 36);
        next.setOnClickListener(v -> change(1));
        ImageView[] skips = {previous, next};
        for (int i = 0; i < 2; i++) {
            mPressGlows[i] = new android.graphics.drawable.RippleDrawable(
                    android.content.res.ColorStateList.valueOf(0x33FFFFFF), null, null);
            skips[i].setBackground(mPressGlows[i]);
        }
        mRepeat = icon(context, R.drawable.ic_phone_mode_repeat_one, 24);
        mRepeat.setContentDescription(context.getString(R.string.phone_music_repeat_one));
        mRepeat.setOnClickListener(v -> toggleMode(PlayerConstants.PLAYBACK_MODE_ONE));
        controls.addView(mShuffle, new LinearLayout.LayoutParams(0, dp(48), 1f));
        controls.addView(previous, new LinearLayout.LayoutParams(0, dp(56), 1f));
        FrameLayout playHolder = new FrameLayout(context);
        mPlayHalo = new PhoneMusicFx.Halo(context);
        mPlayHalo.setVisibility(View.GONE);
        playHolder.addView(mPlayHalo, new FrameLayout.LayoutParams(1, 1));
        playHolder.addView(mPlay, new FrameLayout.LayoutParams(dp(64), dp(64), Gravity.CENTER));
        LinearLayout.LayoutParams playParams = new LinearLayout.LayoutParams(dp(64), dp(64));
        playParams.setMargins(dp(8), 0, dp(8), 0);
        controls.addView(playHolder, playParams);
        controls.addView(next, new LinearLayout.LayoutParams(0, dp(56), 1f));
        controls.addView(mRepeat, new LinearLayout.LayoutParams(0, dp(48), 1f));
        mColumn.addView(controls);

        // Next song compact preview strip (sharp flat)
        mUpNext = new LinearLayout(context);
        mUpNext.setGravity(Gravity.CENTER_VERTICAL);
        mUpNext.setPadding(dp(12), dp(8), dp(12), dp(8));
        mUpNext.setClickable(true);
        mUpNext.setForeground(context.getDrawable(R.drawable.phone_ripple));
        mUpNext.setBackgroundColor(0xFF141414);
        ImageView queueIcon = new ImageView(context);
        queueIcon.setImageResource(R.drawable.ic_phone_playlist);
        queueIcon.setImageTintList(android.content.res.ColorStateList.valueOf(0xB3FFFFFF));
        mUpNext.addView(queueIcon, new LinearLayout.LayoutParams(dp(18), dp(18)));
        LinearLayout upWords = new LinearLayout(context);
        upWords.setOrientation(LinearLayout.VERTICAL);
        TextView upLabel = text(context, 10, 0x80FFFFFF, true);
        upLabel.setText(R.string.phone_music_up_next);
        upLabel.setAllCaps(true);
        upLabel.setLetterSpacing(0.1f);
        upWords.addView(upLabel);
        mUpNextTitle = text(context, 13, Color.WHITE, false);
        mUpNextTitle.setSingleLine(true);
        mUpNextTitle.setEllipsize(TextUtils.TruncateAt.END);
        upWords.addView(mUpNextTitle);
        LinearLayout.LayoutParams upWordsParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        upWordsParams.setMarginStart(dp(10));
        mUpNext.addView(upWords, upWordsParams);
        mUpNext.setOnClickListener(v -> openQueue());
        LinearLayout.LayoutParams upNextParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        upNextParams.topMargin = dp(10);
        mColumn.addView(mUpNext, upNextParams);

        // YouTube Music-style bottom tab bar: UP NEXT | LYRICS (sharp 0dp, zero gradient)
        View tabTopDivider = new View(context);
        tabTopDivider.setBackgroundColor(0xFF262626);
        LinearLayout.LayoutParams divP = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        divP.topMargin = dp(8);
        mColumn.addView(tabTopDivider, divP);

        LinearLayout tabBar = new LinearLayout(context);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        TextView tabUpNext = text(context, 13, 0xB3FFFFFF, true);
        tabUpNext.setText(R.string.phone_music_tab_up_next);
        tabUpNext.setAllCaps(true);
        tabUpNext.setGravity(Gravity.CENTER);
        tabUpNext.setPadding(0, dp(12), 0, dp(12));
        tabUpNext.setBackgroundResource(R.drawable.phone_ripple);
        tabUpNext.setOnClickListener(v -> openQueue());
        tabBar.addView(tabUpNext, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        View midDivider = new View(context);
        midDivider.setBackgroundColor(0xFF262626);
        tabBar.addView(midDivider, new LinearLayout.LayoutParams(Math.max(1, dp(1)), ViewGroup.LayoutParams.MATCH_PARENT));

        mTabLyrics = text(context, 13, 0xB3FFFFFF, true);
        mTabLyrics.setText(R.string.phone_music_tab_lyrics);
        mTabLyrics.setAllCaps(true);
        mTabLyrics.setGravity(Gravity.CENTER);
        mTabLyrics.setPadding(0, dp(12), 0, dp(12));
        mTabLyrics.setBackgroundResource(R.drawable.phone_ripple);
        mTabLyrics.setOnClickListener(v -> showLyrics(!mLyricsOpen));
        tabBar.addView(mTabLyrics, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mColumn.addView(tabBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        mFlow = new PhoneMusicFlow(activity, mRoot, new PhoneMusicFlow.Host() {
            @Override
            public Video playing() {
                return mHost.video();
            }

            @Override
            public List<Video> before() {
                return mHost.before();
            }

            @Override
            public List<Video> upNext() {
                return mHost.upNext();
            }

            @Override
            public void play(Video video) {
                mHost.play(video);
            }

            @Override
            public SimpleExoPlayer exo() {
                return mHost.exo();
            }

            @Override
            public void togglePlay() {
                mHost.togglePlay();
                mHandler.postDelayed(PhoneMusicPlayer.this::update, 50);
            }

            @Override
            public void next() {
                mHost.next();
            }

            @Override
            public void previous() {
                mHost.previous();
            }

            @Override
            public void toggleShuffle() {
                toggleMode(PlayerConstants.PLAYBACK_MODE_SHUFFLE);
            }

            @Override
            public boolean shuffle() {
                return PlayerData.instance(mActivity).getPlaybackMode() == PlayerConstants.PLAYBACK_MODE_SHUFFLE;
            }

            @Override
            public void minimize() {
                mHost.minimize();
            }
        });
        mFlow.setOnHide(this::flowClosed);
        // Turned sideways: Cover Flow is the player
        mRoot.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) {
                v.post(this::applyOrientation);
            }
        });

        mQueue = new PhoneMusicQueue(activity, mRoot, new PhoneMusicQueue.Source() {
            @Override
            public Video playing() {
                return mHost.video();
            }

            @Override
            public List<Video> upNext() {
                return mHost.upNext();
            }

            @Override
            public void play(Video video) {
                mHost.play(video);
                mHandler.postDelayed(PhoneMusicPlayer.this::refreshUpNext, 600);
            }

            @Override
            public void reorder(List<Video> upNext) {
                mHost.reorder(upNext);
                refreshUpNext();
            }
        });

        mRoot.setOnApplyWindowInsetsListener((v, insets) -> {
            mColumn.setPadding(dp(24), insets.getSystemWindowInsetTop(), dp(24), dp(24) + insets.getSystemWindowInsetBottom());
            return insets;
        });

        ViewGroup content = activity.findViewById(android.R.id.content);
        content.addView(mRoot, match());
        applyColor(mColor);
    }

    // region Showing

    boolean isShown() {
        return mShown;
    }

    void show(boolean show) {
        if (show == mShown) {
            if (show) {
                bindVideo();
            }
            return;
        }
        mShown = show;
        if (show) {
            mRoot.animate().cancel();
            mRoot.setTranslationY(0);
            mRoot.setAlpha(0f);
            mRoot.setVisibility(View.VISIBLE);
            mRoot.animate().alpha(1f).setDuration(0).start();
            mRoot.requestApplyInsets();
            bindVideo();
            mHandler.removeCallbacks(mTick);
            mHandler.post(mTick);
            mRoot.post(this::applyOrientation);
        } else {
            mRoot.animate().cancel();
            mQueue.close();
            mFlow.hide();
            mScroll.setVisibility(View.VISIBLE);
            mRoot.setVisibility(View.GONE);
            stopPulse();
            mHandler.removeCallbacks(mTick);
        }
    }

    /** Down arrow: the whole screen slides down, then the pill takes over */
    void slideAway(Runnable done) {
        mRoot.animate().cancel();
        mRoot.animate().translationY(mRoot.getHeight()).setDuration(0)
                .setInterpolator(new android.view.animation.AccelerateInterpolator(1.2f))
                .withEndAction(() -> {
                    show(false);
                    mRoot.setTranslationY(0);
                    done.run();
                }).start();
    }

    void release() {
        show(false);
        ViewGroup parent = (ViewGroup) mRoot.getParent();
        if (parent != null) {
            parent.removeView(mRoot);
        }
    }

    /** Back pressed: the lyrics give the artwork its place back first */
    boolean onBack() {
        if (mShown && mFlow.isShown() && !mFlow.isLandscape()) {
            mFlow.hide();
            return true;
        }
        if (mShown && mQueue.isOpen()) {
            mQueue.close();
            return true;
        }
        if (mShown && mLyricsOpen) {
            showLyrics(false);
            return true;
        }
        return false;
    }

    // endregion

    // region Cover Flow

    /** Landscape: Cover Flow is the player (the portrait one hides); portrait: the usual player */
    private void applyOrientation() {
        if (!mShown || mRoot.getWidth() == 0) {
            return;
        }
        boolean wide = mRoot.getWidth() > mRoot.getHeight();
        if (wide && !mFlow.isLandscape()) {
            mQueue.close();
            mFlow.show(true);
            mFlow.setColor(mColor);
            mScroll.setVisibility(View.INVISIBLE);
        } else if (!wide && mFlow.isLandscape()) {
            mFlow.hide();
            mScroll.setVisibility(View.VISIBLE);
        }
    }

    /** A long press on the artwork: Cover Flow over the player, to pick a song */
    private void openFlow() {
        if (mFlow.isShown()) {
            return;
        }
        mArtFrame.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
        mFlow.show(false);
        mFlow.setColor(mColor);
        // The player's artwork, words and buttons fade away; its background and animation stay, behind the covers
        mScroll.animate().alpha(0f).setDuration(0).start();
    }

    /** Cover Flow closed: the player comes back */
    private void flowClosed() {
        mScroll.animate().alpha(1f).setDuration(0).start();
    }

    // endregion

    // region Up next

    private void openQueue() {
        SimpleExoPlayer exo = mHost.exo();
        mQueue.open(mColor, exo != null && exo.getPlayWhenReady());
    }

    private void refreshUpNext() {
        List<Video> next = mHost.upNext();
        if (next.isEmpty()) {
            mUpNextTitle.setText(R.string.phone_music_up_next_none);
            mUpNextTitle.setAlpha(0.6f);
            return;
        }
        Video first = next.get(0);
        String title = PhoneLyrics.displayTitle(first.getTitle());
        String artist = PhoneLyrics.cleanArtist(first.getAuthor());
        String text = !TextUtils.isEmpty(artist) ? title + "  ·  " + artist : title;
        if (!text.contentEquals(mUpNextTitle.getText())) {
            mUpNextTitle.setText(text);
            mUpNextTitle.setAlpha(0f);
            mUpNextTitle.animate().alpha(1f).setDuration(0).start();
        }
    }

    // endregion

    // region The song

    private void bindVideo() {
        Video video = mHost.video();
        if (video == null || video.videoId == null || video.videoId.equals(mVideoId)) {
            return;
        }
        mVideoId = video.videoId;
        String source = mOffline ? mActivity.getString(R.string.phone_downloads) : PhoneMusic.source();
        mSource.setText(!TextUtils.isEmpty(source) ? source : mActivity.getString(R.string.phone_music_title));
        mTitle.setText(PhoneLyrics.displayTitle(video.getTitle()));
        String artist = PhoneLyrics.cleanArtist(video.getAuthor());
        mArtist.setText(artist != null ? artist : "");
        mLyrics = null;
        mLyricIndex = -2;
        mLyricsList.removeAllViews();
        mLyricChip.setVisibility(View.GONE);
        if (mLyricsOpen) {
            showLyrics(false);
        }
        mMood.setScene(PhoneMood.sceneFor(video.videoId)); // each song its own scene
        mUpNextTicks = 0; // the queue changes with the song: read again soon

        if (mOffline) {
            android.net.Uri uri = android.net.Uri.parse(video.videoId);
            PhoneDownloadArt.bind(mArt, uri);
            PhoneDownloadArt.bind(mSkyArt, uri);
            PhoneDownloadArt.bind(mArtFill, uri);
            mArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
            mArtFill.setVisibility(View.GONE);
            java.io.File cover = PhoneDownloadArt.file(mActivity, uri);
            loadPalette(video.videoId, cover.isFile() ? cover : R.drawable.phone_download_record);
            enterArt();
            return;
        }

        if (PhoneUi.isAlive(mActivity)) {
            String id = video.videoId;
            mArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
            mArtFill.setVisibility(View.GONE);
            Glide.with(mActivity)
                    .load("https://i.ytimg.com/vi/" + id + "/maxresdefault.jpg")
                    .error(Glide.with(mActivity).load("https://i.ytimg.com/vi/" + id + "/hq720.jpg")
                            .error(Glide.with(mActivity).load("https://i.ytimg.com/vi/" + id + "/hqdefault.jpg").dontAnimate().centerCrop()))
                    .dontAnimate()
                    .into(mArt);
            Glide.with(mActivity).load("https://i.ytimg.com/vi/" + id + "/mqdefault.jpg").dontAnimate().centerCrop().into(mBackToArt);
        }
        enterArt();

        SimpleExoPlayer exo = mHost.exo();
        long duration = exo != null && exo.getDuration() > 0 ? exo.getDuration() : video.getDurationMs();
        PhoneLyrics.load(video.videoId, video.getTitle(), video.getAuthor(), duration, (videoId, lyrics) -> {
            if (videoId.equals(mVideoId)) {
                mLyrics = lyrics;
                mLyricIndex = -2;
                fillLyrics();
                updateLyrics(true);
            }
        });
    }

    /** "Song (Official Video) | Film | Label" → "Song" */
    private static String cleanTitle(String title) {
        if (TextUtils.isEmpty(title)) {
            return "";
        }
        List<String> names = PhoneLyrics.trackNames(title);
        String last = names.isEmpty() ? title : names.get(names.size() - 1); // the whole first part, tidied
        return last.isEmpty() ? title : last;
    }

    private void loadPalette(String id, Object model) {
        // No thumbnail color gradients: always pure black background with neutral white/grey controls
        applyColor(Color.BLACK);
    }

    private void update() {
        SimpleExoPlayer exo = mHost.exo();
        if (exo == null) {
            return;
        }
        bindVideo();
        boolean playing = exo.getPlayWhenReady();
        mPlay.setImageResource(playing ? R.drawable.ic_phone_pause : R.drawable.ic_phone_play);
        long duration = exo.getDuration();
        long position = exo.getCurrentPosition();
        if (!mSeeking && duration > 0) {
            mSeek.setProgress((int) (position * 1000 / duration));
            mSeek.setSecondaryProgress((int) (exo.getBufferedPosition() * 1000 / duration));
            mElapsed.setText(time(position));
            mLeft.setText("-" + time(Math.max(0, duration - position)));
        }
        boolean moving = playing && exo.getPlaybackState() == com.google.android.exoplayer2.Player.STATE_READY;
        if (moving) {
            startPulse();
        } else {
            stopPulse();
        }
        mChipBars.setPlaying(moving);
        mAura.setPlaying(moving);
        mSky.setPlaying(moving);
        mPlayHalo.setPlaying(moving);
        mQueue.setPlaying(moving);
        // Up next: read now and then (the suggestions come in after the song starts; shuffle picks)
        if (mUpNextTicks-- <= 0) {
            mUpNextTicks = 10;
            refreshUpNext();
            mFlow.refresh(false);
        }
        mFlow.update(playing, moving);
        updateModes();
        updateLyrics(false);
    }

    // endregion

    // region Swipe the artwork: next and previous song

    /** Next (1) or previous (-1) song: the artwork slides off that way, the next one comes in when the song changes */
    private void change(int direction) {
        if (mOffline && (direction > 0 ? mHost.upNext() : mHost.before()).isEmpty()) {
            if (direction < 0) mHost.previous();
            return;
        }
        int width = mStage.getWidth() > 0 ? mStage.getWidth() : dp(300);
        mArtFrame.animate().cancel();
        mArtFrame.animate()
                .translationX(-direction * width * 1.15f)
                .rotation(-direction * 6f)
                .alpha(0f)
                .setDuration(0)
                .setInterpolator(new android.view.animation.AccelerateInterpolator(1.3f))
                .start();
        mEnterFrom = direction;
        // Safety net: the song may not change (the start of a list): the artwork comes back
        mHandler.postDelayed(() -> {
            if (mEnterFrom == direction) {
                mEnterFrom = -direction;
                enterArt();
            }
        }, 2_500);
        if (direction > 0) {
            mHost.next();
        } else {
            mHost.previous();
        }
    }

    /** A new song (or none after all): its artwork slides in from the side it was swiped to */
    private void enterArt() {
        int from = mEnterFrom;
        mEnterFrom = 0;
        mArtFrame.animate().cancel();
        if (from == 0) {
            mArtFrame.setTranslationX(0);
            mArtFrame.setRotation(0);
            mArtFrame.setAlpha(1f);
            return;
        }
        int width = mStage.getWidth() > 0 ? mStage.getWidth() : dp(300);
        mArtFrame.setTranslationX(from * width * 0.9f);
        mArtFrame.setRotation(from * 5f);
        mArtFrame.setAlpha(0f);
        mArtFrame.animate().translationX(0).rotation(0).alpha(1f).setDuration(0)
                .setInterpolator(new DecelerateInterpolator(1.8f)).start();
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupArtSwipe(ScrollView scroll) {
        float[] down = new float[2];
        boolean[] dragging = {false};
        android.view.VelocityTracker[] velocity = {null};
        int slop = android.view.ViewConfiguration.get(mActivity).getScaledTouchSlop();
        boolean[] held = {false};
        Runnable longPress = () -> {
            if (!dragging[0]) {
                held[0] = true;
                mArtFrame.animate().scaleX(1f).scaleY(1f).setDuration(0).start();
                openFlow();
            }
        };
        mArtFrame.setOnTouchListener((v, event) -> {
            int width = mStage.getWidth() > 0 ? mStage.getWidth() : dp(300);
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    down[0] = event.getRawX();
                    down[1] = event.getRawY();
                    dragging[0] = false;
                    held[0] = false;
                    if (velocity[0] != null) {
                        velocity[0].recycle();
                    }
                    velocity[0] = android.view.VelocityTracker.obtain();
                    velocity[0].addMovement(event);
                    mArtFrame.animate().cancel();
                    // Held: it sinks in a little, then Cover Flow opens
                    mArtFrame.animate().scaleX(0.97f).scaleY(0.97f).setStartDelay(0).setDuration(0).start();
                    mHandler.postDelayed(longPress, android.view.ViewConfiguration.getLongPressTimeout());
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    velocity[0].addMovement(event);
                    float dx = event.getRawX() - down[0];
                    float dy = event.getRawY() - down[1];
                    if (held[0]) {
                        return true; // Cover Flow is open: this touch is done
                    }
                    if (Math.abs(dx) > slop || Math.abs(dy) > slop) {
                        mHandler.removeCallbacks(longPress);
                    }
                    if (!dragging[0] && Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy)) {
                        dragging[0] = true;
                        mArtFrame.animate().cancel();
                        scroll.requestDisallowInterceptTouchEvent(true);
                    }
                    if (dragging[0]) {
                        float f = Math.min(1f, Math.abs(dx) / width);
                        mArtFrame.setTranslationX(dx);
                        mArtFrame.setRotation(dx / width * 8f);
                        mArtFrame.setAlpha(1f - f * 0.5f);
                        float scale = 1f - f * 0.06f;
                        mArtFrame.setScaleX(scale);
                        mArtFrame.setScaleY(scale);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    mHandler.removeCallbacks(longPress);
                    if (held[0]) {
                        held[0] = false;
                        return true;
                    }
                    float dx = event.getRawX() - down[0];
                    velocity[0].addMovement(event);
                    velocity[0].computeCurrentVelocity(1000);
                    float vx = velocity[0].getXVelocity();
                    boolean fling = Math.abs(vx) > dp(900) && Math.signum(vx) == Math.signum(dx);
                    mArtFrame.animate().setStartDelay(0).scaleX(1f).scaleY(1f).setDuration(0).start();
                    if (dragging[0] && event.getActionMasked() == MotionEvent.ACTION_UP
                            && (Math.abs(dx) > width * 0.28f || fling)) {
                        change(dx < 0 ? 1 : -1); // swiped left: the next song
                    } else {
                        mArtFrame.animate().translationX(0).rotation(0).alpha(1f).scaleX(1f).scaleY(1f)
                                .setDuration(0).setInterpolator(new DecelerateInterpolator(1.6f)).start();
                    }
                    dragging[0] = false;
                    return true;
                }
                default:
                    return true;
            }
        });
    }

    // endregion

    // region Shuffle and repeat (the app's playback mode)

    private void toggleMode(int target) {
        PlayerData data = PlayerData.instance(mActivity);
        int mode = data.getPlaybackMode();
        int now = mode == target ? PlayerConstants.PLAYBACK_MODE_ALL : target;
        data.setPlaybackMode(now);
        android.util.Log.d("PhoneMusic", "mode: " + (now == PlayerConstants.PLAYBACK_MODE_SHUFFLE ? "shuffle"
                : now == PlayerConstants.PLAYBACK_MODE_ONE ? "repeat one" : "in order"));
        updateModes();
        mHost.onModesChanged();
    }

    private void updateModes() {
        int mode = PlayerData.instance(mActivity).getPlaybackMode();
        boolean shuffle = mode == PlayerConstants.PLAYBACK_MODE_SHUFFLE;
        boolean one = mode == PlayerConstants.PLAYBACK_MODE_ONE;
        showMode(mShuffle, shuffle);
        showMode(mRepeat, one);
    }

    /**
     * On: the icon bright in the song's light colour, a soft circle of it behind and a dot under it (as music apps
     * show it). Off: a dim white icon, nothing behind.
     */
    private void showMode(ImageView button, boolean on) {
        int light = lighten(mColor);
        button.setAlpha(on ? 1f : 0.5f);
        button.setImageTintList(android.content.res.ColorStateList.valueOf(on ? light : Color.WHITE));
        button.setBackground(on ? new ModeMark(light, dp(17), dp(2)) : null);
        button.setSelected(on);
    }

    /** The "on" mark of Shuffle and Repeat: a circle of the colour behind the icon and a dot under it */
    private static final class ModeMark extends Drawable {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int mColor;
        private final float mRadius;
        private final float mDot;

        ModeMark(int color, float radius, float dot) {
            mColor = color;
            mRadius = radius;
            mDot = dot;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            float cx = getBounds().exactCenterX();
            float cy = getBounds().exactCenterY();
            mPaint.setShader(null);
            mPaint.setColor((mColor & 0x00FFFFFF) | 0x2E000000);
            canvas.drawRect(cx - mRadius, cy - mRadius, cx + mRadius, cy + mRadius, mPaint);
            mPaint.setColor(mColor);
            float dotTop = cy + mRadius + mDot * 0.5f;
            canvas.drawRect(cx - mDot, dotTop, cx + mDot, dotTop + mDot * 2f, mPaint);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(@Nullable android.graphics.ColorFilter filter) {
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    // endregion

    // region Lyrics

    /** For the lock screen: the words to show now (null: none), and how long until they change */
    static final class Lyric {
        final String text;
        final long waitMs;

        Lyric(String text, long waitMs) {
            this.text = text;
            this.waitMs = waitMs;
        }
    }

    /** Lock screen lyrics: no longer than this, so they never scroll; longer lines go in pieces */
    private static final int LOCK_LINE_CHARS = 30;

    /**
     * The words being sung now, for the lock screen and the media controls: only for the song on screen, only when
     * the lyrics are in time with it. A long line comes in short pieces, one after another through the line (each
     * piece's share of the time by its length), so each fits and pops in whole. With it, how long until the words
     * change, so the next ones can be shown right on time.
     */
    Lyric lyricNow() {
        Video video = mHost.video();
        SimpleExoPlayer exo = mHost.exo();
        if (mLyrics == null || mLyrics.isEmpty() || video == null || video.videoId == null
                || !video.videoId.equals(mVideoId) || !timed() || exo == null) {
            return null;
        }
        float speed = Math.max(0.25f, exo.getPlaybackParameters().speed);
        long position = exo.getCurrentPosition() - offset();
        List<PhoneLyrics.Line> lines = mLyrics.lines;
        int index = mLyrics.indexAt(position);
        if (index < 0) {
            // Before the first line: nothing yet, back when it starts
            return new Lyric(null, wait(lines.get(0).timeMs - 250 - position, speed));
        }
        long start = lines.get(index).timeMs - 250;
        long end = index + 1 < lines.size() ? lines.get(index + 1).timeMs - 250 : start + 5_000;
        String text = lines.get(index).text != null ? lines.get(index).text.trim() : "";
        if (text.isEmpty()) {
            return new Lyric(null, wait(end - position, speed)); // an instrumental bit
        }
        List<String> pieces = pieces(text);
        int chars = 0;
        for (String piece : pieces) {
            chars += piece.length();
        }
        long span = Math.max(1, end - start);
        long from = start;
        for (int i = 0; i < pieces.size(); i++) {
            long to = i == pieces.size() - 1 ? end : from + span * pieces.get(i).length() / Math.max(1, chars);
            if (position < to || i == pieces.size() - 1) {
                return new Lyric(pieces.get(i), wait(to - position, speed));
            }
            from = to;
        }
        return null;
    }

    /** The line in pieces of whole words, each no longer than LOCK_LINE_CHARS */
    private static List<String> pieces(String text) {
        List<String> pieces = new java.util.ArrayList<>();
        StringBuilder piece = new StringBuilder();
        for (String word : text.split("\\s+")) {
            if (piece.length() > 0 && piece.length() + 1 + word.length() > LOCK_LINE_CHARS) {
                pieces.add(piece.toString());
                piece.setLength(0);
            }
            if (piece.length() > 0) {
                piece.append(' ');
            }
            piece.append(word);
        }
        if (piece.length() > 0) {
            pieces.add(piece.toString());
        }
        // A short last piece goes with the one before (no one word alone)
        if (pieces.size() > 1 && pieces.get(pieces.size() - 1).length() < 8
                && pieces.get(pieces.size() - 2).length() + 1 + pieces.get(pieces.size() - 1).length() <= LOCK_LINE_CHARS + 8) {
            String last = pieces.remove(pieces.size() - 1);
            pieces.set(pieces.size() - 1, pieces.get(pieces.size() - 1) + " " + last);
        }
        return pieces;
    }

    private static long wait(long ms, float speed) {
        return Math.max(60, Math.min(2_000, Math.round(ms / speed)));
    }

    private void updateLyrics(boolean force) {
        if (mLyrics == null || mLyrics.isEmpty()) {
            mLyricChip.setVisibility(View.GONE);
            return;
        }
        SimpleExoPlayer exo = mHost.exo();
        long position = exo != null ? exo.getCurrentPosition() : 0;
        if (mDrawnTimed != timed()) {
            fillLyrics(); // the playing length is known now: the lines light up, or don't
            android.util.Log.d("PhoneLyrics", "playing " + playingMs() / 1000 + " s, lyrics timed to "
                    + mLyrics.lengthMs / 1000 + " s: " + (fits() ? "in time" : introMs() > 0 ? "after an intro of "
                    + introMs() + " ms" : "not in time"));
            force = true;
        }
        int index = timed() ? mLyrics.indexAt(position - offset()) : 0;
        if (index == mLyricIndex && !force) {
            return;
        }
        mLyricIndex = index;
        // The pill: the line being sung (before the first line, the first one to come; unsynced, the first line)
        String line = mLyrics.lines.get(Math.max(0, Math.min(index, mLyrics.lines.size() - 1))).text;
        if (index < 0 && timed()) {
            line = "♪";
        }
        boolean appearing = mLyricChip.getVisibility() != View.VISIBLE;
        mLyricChip.setVisibility(mLyricsOpen ? View.INVISIBLE : View.VISIBLE);
        if (!TextUtils.equals(mChipLine.getText(), line)) {
            String text = line;
            if (appearing) {
                mChipLine.setText(text);
            } else {
                // The new line rises in
                mChipLine.animate().cancel();
                mChipLine.animate().alpha(0f).translationY(-dp(6)).setDuration(0).withEndAction(() -> {
                    mChipLine.setText(text);
                    mChipLine.setTranslationY(dp(6));
                    mChipLine.animate().alpha(1f).translationY(0).setDuration(0).start();
                }).start();
            }
        }
        highlightLyrics(index);
    }

    private void fillLyrics() {
        mLyricsList.removeAllViews();
        mDrawnTimed = timed();
        if (mLyrics == null || mLyrics.isEmpty()) {
            TextView empty = text(mActivity, 15, 0x80FFFFFF, false);
            empty.setText(R.string.phone_music_no_lyrics);
            empty.setPadding(0, dp(24), 0, dp(24));
            mLyricsList.addView(empty);
            return;
        }
        for (int i = 0; i < mLyrics.lines.size(); i++) {
            PhoneLyrics.Line line = mLyrics.lines.get(i);
            TextView view = text(mActivity, 20, Color.WHITE, false);
            view.setText(line.text);
            view.setPadding(0, dp(8), 0, dp(8));
            view.setAlpha(timed() ? 0.45f : 0.95f);
            view.setLineSpacing(dp(3), 1f);
            if (mLyrics.synced) {
                view.setOnClickListener(v -> {
                    SimpleExoPlayer exo = mHost.exo();
                    if (exo != null) {
                        exo.seekTo(Math.max(0, line.timeMs + offset()));
                    }
                });
            }
            mLyricsList.addView(view);
        }
    }

    private void highlightLyrics(int index) {
        if (mLyrics == null || !timed() || mLyricsList.getChildCount() == 0) {
            return;
        }
        for (int i = 0; i < mLyricsList.getChildCount(); i++) {
            View child = mLyricsList.getChildAt(i);
            if (!(child instanceof TextView)) {
                continue;
            }
            TextView view = (TextView) child;
            boolean active = i == index;
            view.setAlpha(active ? 1f : 0.42f);
            view.setTypeface(active ? PhoneUi.medium(mActivity) : PhoneUi.regular(mActivity));
            view.setTextSize(TypedValue.COMPLEX_UNIT_SP, active ? 22f : 19f);
        }
        if (mLyricsOpen && index >= 0 && index < mLyricsList.getChildCount()) {
            View line = mLyricsList.getChildAt(index);
            int target = line.getTop() - mLyricsScroll.getHeight() / 3;
            mLyricsScroll.scrollTo(0, Math.max(0, target));
        }
    }

    /**
     * The lines light up as they're sung: timed lyrics whose timing is what's playing (see PhoneLyrics.onThisVideo),
     * or moved past a music video's intro
     */
    private boolean timed() {
        return mLyrics != null && mLyrics.synced && (fits() || introMs() > 0);
    }

    /** How far the lines are moved: past a music video's intro (see introMs) */
    private long offset() {
        return introMs();
    }

    /** The playing length, or 0 while not known */
    private long playingMs() {
        SimpleExoPlayer exo = mHost.exo();
        long duration = exo != null ? exo.getDuration() : 0;
        return duration > 0 ? duration : 0;
    }

    /**
     * The lyrics are timed to what's playing: as long as it (within 3 s), checked against what really plays (the
     * recording or the music video), or, while its length isn't known, as PhoneLyrics judged.
     */
    private boolean fits() {
        long playing = playingMs();
        if (mLyrics == null || mLyrics.lengthMs <= 0 || playing <= 0) {
            return mLyrics != null && mLyrics.trusted;
        }
        return Math.abs(playing - mLyrics.lengthMs) <= 3_000;
    }

    /**
     * A music video longer than the recording by up to 45 s: an intro (a film scene, a title card) before the song,
     * the way music videos mostly are; the lines start that much later. 0 when it fits or isn't that.
     */
    private long introMs() {
        long playing = playingMs();
        if (mLyrics == null || !mLyrics.synced || mLyrics.lengthMs <= 0 || playing <= 0 || fits()) {
            return 0;
        }
        long extra = playing - mLyrics.lengthMs;
        return extra > 3_000 && extra <= 45_000 ? extra : 0;
    }

    /** The lyrics take the artwork's place instantly (YT Music-style panel) */
    private void showLyrics(boolean show) {
        mLyricsOpen = show;
        if (show) {
            fillLyrics();
        }
        mArtFrame.setVisibility(show ? View.GONE : View.VISIBLE);
        mLyricsPanel.setVisibility(show ? View.VISIBLE : View.GONE);
        mLyricChip.setVisibility(show ? View.GONE : (mLyrics != null && !mLyrics.isEmpty() ? View.VISIBLE : View.GONE));
        if (mTabLyrics != null) {
            mTabLyrics.setTextColor(show ? Color.WHITE : 0xB3FFFFFF);
            mTabLyrics.setBackgroundColor(show ? 0xFF1F1F1F : Color.TRANSPARENT);
        }
        if (show) {
            mLyricsPanel.post(() -> highlightLyrics(mLyricIndex));
        }
    }

    // endregion

    // region Colour (flat pure black, zero gradients)

    private void animateColor(int to) {
        applyColor(Color.BLACK);
    }

    private void applyColor(int color) {
        mColor = Color.BLACK;
        mBackground.setBackgroundColor(Color.BLACK);
        mPlay.setImageTintList(android.content.res.ColorStateList.valueOf(Color.BLACK));
        mTitle.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT);
        if (mLyricsHeader != null) {
            mLyricsHeader.setBackgroundColor(0xFF0A0A0A);
        }
        mLyricChip.setBackground(null);
        mChipLine.setTextColor(0xFFE5E5E5);
        mChipBars.setColor(Color.WHITE);
        updateModes();
    }

    /** While the song plays the blurred artwork behind turns slowly (a turn in two minutes); paused, it rests */
    private void startPulse() {
        mMood.setRunning(true);
        if (mPulsing) {
            return;
        }
        mPulsing = true;
        mStage.setScaleX(1f);
        mStage.setScaleY(1f);
    }

    private void stopPulse() {
        mMood.setRunning(false);
        mPulsing = false;
        if (mSkyTurn != null) {
            mSkyTurn.cancel();
            mSkyTurn = null;
        }
        mStage.setScaleX(1f);
        mStage.setScaleY(1f);
    }

    /**
     * How the artwork sits in its square: a song's cover (a square picture padded out to 16:9 with plain sides) fills
     * it; a music video's thumbnail is shown whole, over a blurred copy of itself filling the rest
     */
    private void frameArt(Bitmap small) {
        boolean cover = plainSides(small);
        mArt.setScaleType(cover ? ImageView.ScaleType.CENTER_CROP : ImageView.ScaleType.FIT_CENTER);
        mArtFill.setVisibility(cover ? View.GONE : View.VISIBLE);
    }

    /** The outer eighths of the picture are (nearly) one colour each: padding around a square cover */
    private static boolean plainSides(Bitmap bitmap) {
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        if (w < 8 || h < 4 || w < h * 1.3f) {
            return true; // already square-ish: fill
        }
        int strip = Math.max(1, w / 8);
        return spread(bitmap, 0, strip, h) < 18 && spread(bitmap, w - strip, w, h) < 18;
    }

    /** How much the colours vary in columns [from, to): the standard deviation of their brightness */
    private static double spread(Bitmap bitmap, int from, int to, int h) {
        double sum = 0;
        double squares = 0;
        int n = 0;
        for (int x = from; x < to; x++) {
            for (int y = 0; y < h; y++) {
                int c = bitmap.getPixel(x, y);
                double v = 0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c);
                sum += v;
                squares += v * v;
                n++;
            }
        }
        double mean = sum / n;
        return Math.sqrt(Math.max(0, squares / n - mean * mean));
    }

    /** The most colourful bright-enough tone of the artwork */
    static int vibrant(Bitmap bitmap) {
        float[] hsv = new float[3];
        double r = 0, g = 0, b = 0, weight = 0;
        double ar = 0, ag = 0, ab = 0;
        int count = 0;
        for (int x = 0; x < bitmap.getWidth(); x++) {
            for (int y = 0; y < bitmap.getHeight(); y++) {
                int pixel = bitmap.getPixel(x, y);
                Color.colorToHSV(pixel, hsv);
                ar += Color.red(pixel);
                ag += Color.green(pixel);
                ab += Color.blue(pixel);
                count++;
                if (hsv[2] < 0.25f || hsv[2] > 0.97f) {
                    continue;
                }
                double w = Math.pow(hsv[1], 2) * hsv[2];
                r += Color.red(pixel) * w;
                g += Color.green(pixel) * w;
                b += Color.blue(pixel) * w;
                weight += w;
            }
        }
        int color = weight > 0.5 ? Color.rgb((int) (r / weight), (int) (g / weight), (int) (b / weight))
                : Color.rgb((int) (ar / Math.max(1, count)), (int) (ag / Math.max(1, count)), (int) (ab / Math.max(1, count)));
        Color.colorToHSV(color, hsv);
        hsv[1] = Math.min(1f, hsv[1] * 1.25f + 0.05f); // a little richer
        hsv[2] = Math.max(0.55f, Math.min(0.9f, hsv[2]));
        return Color.HSVToColor(hsv);
    }

    static int darken(int color, float amount) {
        return blend(color, Color.BLACK, amount);
    }

    static int lighten(int color) {
        return blend(color, Color.WHITE, 0.35f);
    }

    static int blend(int from, int to, float t) {
        return Color.rgb(
                Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * t),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * t),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t));
    }

    // endregion

    /** Three little bars moving like a level meter while the song plays: "this is what's being sung" */
    static final class Bars extends View {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF mRect = new RectF();
        private ValueAnimator mAnimator;
        private float mPhase;

        Bars(Context context) {
            super(context);
            mPaint.setColor(Color.WHITE);
        }

        void setColor(int color) {
            mPaint.setColor(color);
            invalidate();
        }

        void setPlaying(boolean playing) {
            mPhase = playing ? 1f : 0f;
            invalidate();
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            if (mAnimator != null) {
                mAnimator.cancel();
                mAnimator = null;
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float bar = w / 5f;
            for (int i = 0; i < 3; i++) {
                float level = mPhase > 0f ? (i == 1 ? 0.9f : i == 0 ? 0.55f : 0.7f) : (i == 1 ? 0.6f : 0.35f);
                float left = i * bar * 2f;
                mRect.set(left, h * (1f - level), left + bar, h);
                canvas.drawRect(mRect, mPaint);
            }
        }
    }

    // region Helpers

    private static void rounded(View view, int radius) {
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), 0f);
            }
        });
        view.setClipToOutline(true);
    }

    private static String time(long ms) {
        long seconds = Math.max(0, ms / 1000);
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        return hours > 0 ? String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds % 60)
                : String.format(java.util.Locale.US, "%d:%02d", minutes, seconds % 60);
    }

    private TextView text(Context context, int sp, int color, boolean medium) {
        TextView view = new TextView(context);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTextColor(color);
        view.setTypeface(medium ? PhoneUi.medium(context) : PhoneUi.regular(context));
        return view;
    }

    private ImageView icon(Context context, int drawable, int sizeDp) {
        ImageView view = new ImageView(context);
        view.setImageResource(drawable);
        view.setImageTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int pad = Math.max(0, (dp(44) - dp(sizeDp)) / 2);
        view.setPadding(pad, pad, pad, pad);
        TypedValue ripple = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true);
        view.setBackgroundResource(ripple.resourceId);
        return view;
    }

    private static FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    private int dp(int value) {
        return Math.round(value * mActivity.getResources().getDisplayMetrics().density);
    }

    // endregion
}
