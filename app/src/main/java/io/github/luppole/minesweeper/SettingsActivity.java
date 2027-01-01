package io.github.luppole.minesweeper;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;

public final class SettingsActivity extends Screen {
    private LinearLayout list;
    private MaterialSwitch reminder;
    private ActivityResultLauncher<String> permission;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        permission = registerForActivityResult(new ActivityResultContracts.RequestPermission(), allowed -> {
            if (allowed) return;
            reminder.setChecked(false);
            Snackbar.make(list, R.string.reminder_denied, Snackbar.LENGTH_LONG).show();
        });
        list = showList(R.string.settings);
        add(R.string.music, Options.MUSIC, () -> Music.update(this));
        add(R.string.sounds, Options.SOUNDS, () -> { });
        add(R.string.vibrate, Options.VIBRATE, () -> { });
        reminder = add(R.string.reminder, Options.REMINDER, () -> {
            Reminder.plan(this);
            if (Options.REMINDER.isOn(this)) askPermission();
        });
        add(list, R.style.Words_Soft, getString(R.string.credits)).setPadding(0, pixels(24), 0, 0);
    }

    private MaterialSwitch add(int text, Options option, Runnable changed) {
        MaterialSwitch view = new MaterialSwitch(this);
        view.setText(text);
        view.setTextSize(17);
        view.setMinHeight(pixels(56));
        view.setChecked(option.isOn(this));
        view.setOnCheckedChangeListener((button, on) -> {
            option.set(this, on);
            changed.run();
        });
        list.addView(view, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        return view;
    }

    private void askPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) permission.launch(Manifest.permission.POST_NOTIFICATIONS);
    }
}
