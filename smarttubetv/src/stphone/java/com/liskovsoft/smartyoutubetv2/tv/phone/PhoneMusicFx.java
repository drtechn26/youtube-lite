package com.liskovsoft.smartyoutubetv2.tv.phone;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Lightweight flat replacement for PhoneMusicFx (no aura, sky, bokeh, rays, glare, or halo animations).
 */
final class PhoneMusicFx {
    private static final int[] FLAT_PALETTE = {0xFF1A1A1A, 0xFF121212, 0xFF282828};

    private PhoneMusicFx() {
    }

    static int[] palette(Bitmap bitmap) {
        return FLAT_PALETTE;
    }

    static final class Aura extends View {
        Aura(Context context) {
            super(context);
            setVisibility(GONE);
        }

        void setColors(int[] colors) {
        }

        void setPlaying(boolean playing) {
        }
    }

    static final class Glare extends Drawable {
        void sweep() {
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSPARENT;
        }
    }

    static final class Sky extends View {
        Sky(Context context) {
            super(context);
            setBackgroundColor(0xFF0A0A0A);
        }

        void setColors(int[] colors) {
        }

        void setPlaying(boolean playing) {
        }
    }

    static final class Halo extends View {
        Halo(Context context) {
            super(context);
            setVisibility(GONE);
        }

        void setColor(int color) {
        }

        void setPlaying(boolean playing) {
        }
    }
}
