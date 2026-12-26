package com.liskovsoft.smartyoutubetv2.tv.phone;

import android.content.Context;
import android.view.View;

/**
 * Animated mood particle backgrounds disabled in Youtube Lite.
 */
final class PhoneMood {
    enum Scene { FLAT }

    private PhoneMood() {
    }

    static Scene sceneFor(String videoId) {
        return Scene.FLAT;
    }

    static final class Backdrop extends View {
        Backdrop(Context context) {
            super(context);
            setVisibility(GONE);
        }

        void setScene(Scene scene) {
        }

        void setColor(int color) {
        }

        void setRunning(boolean running) {
        }
    }
}
