package io.github.luppole.minesweeper;

import android.content.Context;
import android.content.SharedPreferences;

/** What is turned on in the settings. */
enum Options {
    MUSIC(true), SOUNDS(true), VIBRATE(true), REMINDER(false);

    private final boolean usual;

    Options(boolean usual) {
        this.usual = usual;
    }

    private static SharedPreferences file(Context context) {
        return context.getSharedPreferences("options", Context.MODE_PRIVATE);
    }

    boolean isOn(Context context) {
        return file(context).getBoolean(name(), usual);
    }

    void set(Context context, boolean on) {
        file(context).edit().putBoolean(name(), on).apply();
    }
}
