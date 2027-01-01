package io.github.luppole.minesweeper;

import android.content.Context;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;

/** The music plays while any screen of the game is open, and stops when the last one closes. */
final class Music {
    private static final Handler LATER = new Handler(Looper.getMainLooper());
    private static MediaPlayer music;
    private static int screens;

    private Music() {
    }

    static void enter(Context context) {
        screens++;
        LATER.removeCallbacksAndMessages(null);
        update(context);
    }

    static void leave() {
        screens--;
        // Between two screens there is a moment without any.
        if (screens == 0) LATER.postDelayed(Music::stop, 300);
    }

    static void update(Context context) {
        if (!Options.MUSIC.isOn(context)) {
            stop();
            return;
        }
        if (music == null) {
            music = MediaPlayer.create(context.getApplicationContext(), R.raw.background_music);
            if (music == null) return;
            music.setLooping(true);
            music.setVolume(0.5f, 0.5f);
        }
        music.start();
    }

    private static void stop() {
        if (music != null) music.release();
        music = null;
    }

    static void explode(Context context) {
        if (!Options.SOUNDS.isOn(context)) return;
        MediaPlayer sound = MediaPlayer.create(context.getApplicationContext(), R.raw.explosion);
        if (sound == null) return;
        sound.setOnCompletionListener(MediaPlayer::release);
        sound.start();
    }
}
