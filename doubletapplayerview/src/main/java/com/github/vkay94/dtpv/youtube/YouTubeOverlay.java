package com.github.vkay94.dtpv.youtube;

import android.content.Context;
import android.content.res.TypedArray;
import android.media.session.PlaybackState;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.DimenRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StyleRes;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import com.github.vkay94.dtpv.DoubleTapPlayerView;
import com.github.vkay94.dtpv.PlayerDoubleTapListener;
import com.github.vkay94.dtpv.R;
import com.github.vkay94.dtpv.SeekListener;
import com.github.vkay94.dtpv.youtube.views.CircleClipTapView;
import com.github.vkay94.dtpv.youtube.views.SecondsView;
import com.google.android.exoplayer2.Player;

/**
 * Pure Java zero-animation sharp-cornered double-tap overlay.
 */
public class YouTubeOverlay extends ConstraintLayout implements PlayerDoubleTapListener {
    private final AttributeSet attrs;
    private final ConstraintLayout rootLayout;
    private final SecondsView secondsView;
    private final CircleClipTapView circleClipTapView;

    private int playerViewRef = -1;
    private DoubleTapPlayerView playerView;
    private Player player;
    private SeekListener seekListener;
    private PerformListener performListener;

    private int seekSeconds = 10;
    private long iconAnimationDuration = 0L;
    @DrawableRes
    private int icon = R.drawable.ic_play_triangle;
    @StyleRes
    private int textAppearance = 0;

    public YouTubeOverlay(@NonNull Context context) {
        this(context, null);
        setVisibility(View.INVISIBLE);
    }

    public YouTubeOverlay(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        this.attrs = attrs;

        LayoutInflater.from(context).inflate(R.layout.yt_overlay, this, true);
        rootLayout = findViewById(R.id.root_constraint_layout);
        secondsView = findViewById(R.id.seconds_view);
        circleClipTapView = findViewById(R.id.circle_clip_tap_view);

        initializeAttributes();
        secondsView.setForward(true);
        changeConstraints(true);

        circleClipTapView.setPerformAtEnd(() -> {
            if (performListener != null) {
                performListener.onAnimationEnd();
            }
            secondsView.setVisibility(View.INVISIBLE);
            secondsView.setSeconds(0);
            secondsView.stop();
        });
    }

    private void initializeAttributes() {
        Context context = getContext();
        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.YouTubeOverlay, 0, 0);
            try {
                playerViewRef = a.getResourceId(R.styleable.YouTubeOverlay_yt_playerView, -1);
                circleClipTapView.setAnimationDuration(a.getInt(R.styleable.YouTubeOverlay_yt_animationDuration, 450));
                seekSeconds = a.getInt(R.styleable.YouTubeOverlay_yt_seekSeconds, 10);
                setIconAnimationDuration(a.getInt(R.styleable.YouTubeOverlay_yt_iconAnimationDuration, 0));
                circleClipTapView.setArcSize(0f);
                circleClipTapView.setCircleColor(a.getColor(
                        R.styleable.YouTubeOverlay_yt_tapCircleColor,
                        ContextCompat.getColor(context, R.color.dtpv_yt_tap_circle_color)
                ));
                circleClipTapView.setCircleBackgroundColor(a.getColor(
                        R.styleable.YouTubeOverlay_yt_backgroundCircleColor,
                        ContextCompat.getColor(context, R.color.dtpv_yt_background_circle_color)
                ));
                setTextAppearance(a.getResourceId(
                        R.styleable.YouTubeOverlay_yt_textAppearance,
                        R.style.YTOSecondsTextAppearance
                ));
                setIcon(a.getResourceId(
                        R.styleable.YouTubeOverlay_yt_icon,
                        R.drawable.ic_play_triangle
                ));
            } finally {
                a.recycle();
            }
        } else {
            circleClipTapView.setArcSize(0f);
            circleClipTapView.setCircleColor(ContextCompat.getColor(context, R.color.dtpv_yt_tap_circle_color));
            circleClipTapView.setCircleBackgroundColor(ContextCompat.getColor(context, R.color.dtpv_yt_background_circle_color));
            circleClipTapView.setAnimationDuration(450L);
            setIconAnimationDuration(0L);
            seekSeconds = 10;
            setTextAppearance(R.style.YTOSecondsTextAppearance);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (playerViewRef != -1 && getParent() instanceof View) {
            View v = ((View) getParent()).findViewById(playerViewRef);
            if (v instanceof DoubleTapPlayerView) {
                playerView((DoubleTapPlayerView) v);
            }
        }
    }

    public YouTubeOverlay playerView(@Nullable DoubleTapPlayerView playerView) {
        this.playerView = playerView;
        return this;
    }

    public YouTubeOverlay player(@Nullable Player player) {
        this.player = player;
        return this;
    }

    public YouTubeOverlay seekListener(@Nullable SeekListener listener) {
        this.seekListener = listener;
        return this;
    }

    public YouTubeOverlay performListener(@Nullable PerformListener listener) {
        this.performListener = listener;
        return this;
    }

    public int getSeekSeconds() {
        return seekSeconds;
    }

    public YouTubeOverlay seekSeconds(int seconds) {
        this.seekSeconds = seconds;
        return this;
    }

    public int getTapCircleColor() {
        return circleClipTapView.getCircleColor();
    }

    public YouTubeOverlay tapCircleColorRes(@ColorRes int resId) {
        circleClipTapView.setCircleColor(ContextCompat.getColor(getContext(), resId));
        return this;
    }

    public YouTubeOverlay tapCircleColorInt(@ColorInt int color) {
        circleClipTapView.setCircleColor(color);
        return this;
    }

    public int getCircleBackgroundColor() {
        return circleClipTapView.getCircleBackgroundColor();
    }

    public YouTubeOverlay circleBackgroundColorRes(@ColorRes int resId) {
        circleClipTapView.setCircleBackgroundColor(ContextCompat.getColor(getContext(), resId));
        return this;
    }

    public YouTubeOverlay circleBackgroundColorInt(@ColorInt int color) {
        circleClipTapView.setCircleBackgroundColor(color);
        return this;
    }

    public long getAnimationDuration() {
        return circleClipTapView.getAnimationDuration();
    }

    public YouTubeOverlay animationDuration(long duration) {
        circleClipTapView.setAnimationDuration(duration);
        return this;
    }

    public float getArcSize() {
        return 0f;
    }

    public YouTubeOverlay arcSize(@DimenRes int resId) {
        circleClipTapView.setArcSize(0f);
        return this;
    }

    public YouTubeOverlay arcSize(float px) {
        circleClipTapView.setArcSize(0f);
        return this;
    }

    public long getIconAnimationDuration() {
        return iconAnimationDuration;
    }

    private void setIconAnimationDuration(long duration) {
        this.iconAnimationDuration = 0L;
        secondsView.setCycleDuration(0L);
    }

    public YouTubeOverlay iconAnimationDuration(long duration) {
        setIconAnimationDuration(duration);
        return this;
    }

    @DrawableRes
    public int getIcon() {
        return secondsView.getIcon();
    }

    private void setIcon(@DrawableRes int resId) {
        secondsView.stop();
        secondsView.setIcon(resId);
        this.icon = resId;
    }

    public YouTubeOverlay icon(@DrawableRes int resId) {
        setIcon(resId);
        return this;
    }

    @StyleRes
    public int getTextAppearance() {
        return textAppearance;
    }

    private void setTextAppearance(@StyleRes int resId) {
        TextViewCompat.setTextAppearance(secondsView.getTextView(), resId);
        this.textAppearance = resId;
    }

    public YouTubeOverlay textAppearance(@StyleRes int resId) {
        setTextAppearance(resId);
        return this;
    }

    public TextView getSecondsTextView() {
        return secondsView.getTextView();
    }

    @Override
    public void onDoubleTapStarted(float posX, float posY) {
        if (player == null || playerView == null || performListener == null) {
            return;
        }
        performListener.shouldForward(player, playerView, posX);
    }

    @Override
    public void onDoubleTapProgressUp(float posX, float posY) {
        if (player == null || playerView == null) {
            return;
        }

        Boolean shouldForward = performListener != null
                ? performListener.shouldForward(player, playerView, posX)
                : null;

        if (getVisibility() != View.VISIBLE) {
            if (shouldForward != null) {
                if (performListener != null) {
                    performListener.onAnimationStart();
                }
                secondsView.setVisibility(View.VISIBLE);
                secondsView.start();
            } else {
                return;
            }
        }

        if (Boolean.FALSE.equals(shouldForward)) {
            if (secondsView.isForward()) {
                changeConstraints(false);
                secondsView.setForward(false);
                secondsView.setSeconds(0);
            }
            circleClipTapView.resetAnimation(() -> circleClipTapView.updatePosition(posX, posY));
            rewinding();
        } else if (Boolean.TRUE.equals(shouldForward)) {
            if (!secondsView.isForward()) {
                changeConstraints(true);
                secondsView.setForward(true);
                secondsView.setSeconds(0);
            }
            circleClipTapView.resetAnimation(() -> circleClipTapView.updatePosition(posX, posY));
            forwarding();
        }
    }

    private void seekToPosition(@Nullable Long newPosition) {
        if (newPosition == null || player == null) {
            return;
        }
        if (newPosition <= 0) {
            player.seekTo(0);
            if (seekListener != null) {
                seekListener.onVideoStartReached();
            }
            return;
        }
        long total = player.getDuration();
        if (total > 0 && newPosition >= total) {
            player.seekTo(total);
            if (seekListener != null) {
                seekListener.onVideoEndReached();
            }
            return;
        }
        if (playerView != null) {
            playerView.keepInDoubleTapMode();
        }
        player.seekTo(newPosition);
    }

    private void forwarding() {
        secondsView.setSeconds(secondsView.getSeconds() + seekSeconds);
        if (player != null) {
            seekToPosition(player.getCurrentPosition() + seekSeconds * 1000L);
        }
    }

    private void rewinding() {
        secondsView.setSeconds(secondsView.getSeconds() + seekSeconds);
        if (player != null) {
            seekToPosition(player.getCurrentPosition() - seekSeconds * 1000L);
        }
    }

    private void changeConstraints(boolean forward) {
        ConstraintSet constraintSet = new ConstraintSet();
        constraintSet.clone(rootLayout);
        if (forward) {
            constraintSet.clear(secondsView.getId(), ConstraintSet.START);
            constraintSet.connect(secondsView.getId(), ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END);
        } else {
            constraintSet.clear(secondsView.getId(), ConstraintSet.END);
            constraintSet.connect(secondsView.getId(), ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START);
        }
        secondsView.start();
        constraintSet.applyTo(rootLayout);
    }

    public interface PerformListener {
        void onAnimationStart();

        void onAnimationEnd();

        @Nullable
        default Boolean shouldForward(@NonNull Player player, @NonNull DoubleTapPlayerView playerView, float posX) {
            if (player.getPlaybackState() == PlaybackState.STATE_ERROR
                    || player.getPlaybackState() == PlaybackState.STATE_NONE
                    || player.getPlaybackState() == PlaybackState.STATE_STOPPED) {
                playerView.cancelInDoubleTapMode();
                return null;
            }
            if (player.getCurrentPosition() > 500 && posX < playerView.getPlayerWidth() * 0.35f) {
                return false;
            }
            if (player.getCurrentPosition() < player.getDuration() && posX > playerView.getPlayerWidth() * 0.65f) {
                return true;
            }
            return null;
        }
    }
}
