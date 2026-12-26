package com.github.vkay94.dtpv;

public interface SeekListener {
    default void onVideoStartReached() {
    }

    default void onVideoEndReached() {
    }
}
