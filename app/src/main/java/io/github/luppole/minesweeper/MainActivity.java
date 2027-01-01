package io.github.luppole.minesweeper;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDate;

import io.github.luppole.minesweeper.databinding.ActivityMainBinding;
import io.github.luppole.minesweeper.databinding.DialogFieldBinding;

public final class MainActivity extends Screen {
    private ActivityMainBinding views;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        views = ActivityMainBinding.inflate(getLayoutInflater());
        show(views.getRoot());
        views.goOn.setOnClickListener(view -> startActivity(new Intent(this, GameActivity.class)));
        views.easy.setOnClickListener(view -> start(GameActivity.fresh(this, Level.EASY)));
        views.medium.setOnClickListener(view -> start(GameActivity.fresh(this, Level.MEDIUM)));
        views.hard.setOnClickListener(view -> start(GameActivity.fresh(this, Level.HARD)));
        views.daily.setOnClickListener(view -> start(GameActivity.daily(this)));
        views.friend.setOnClickListener(view -> askForCode());
        open(views.shop, ShopActivity.class);
        open(views.records, RecordsActivity.class);
        open(views.profile, PlayerActivity.class);
        open(views.rules, RulesActivity.class);
        open(views.settings, SettingsActivity.class);
        Reminder.plan(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Player player = player();
        LocalDate today = LocalDate.now();
        views.who.setText(getString(R.string.player_points, player.name, number(player.points())));
        views.goOn.setVisibility(player.saved() == null ? View.GONE : View.VISIBLE);
        showBest(views.easyBest, Level.EASY);
        showBest(views.mediumBest, Level.MEDIUM);
        showBest(views.hardBest, Level.HARD);
        int streak = player.dailyStreak(today);
        boolean played = player.playedDaily(today);
        views.daily.setEnabled(!played);
        views.daily.setAlpha(played ? 0.6f : 1);
        if (streak > 0) {
            views.dailyAbout.setText(getResources().getQuantityString(R.plurals.daily_streak, streak, streak));
        } else views.dailyAbout.setText(played ? R.string.daily_done : R.string.daily_new);
    }

    private void showBest(TextView view, Level level) {
        int best = player().tally(level).best;
        view.setText(best == 0 ? getString(R.string.size, level.mines)
                : getString(R.string.best, getString(R.string.seconds, best)));
    }

    private void open(View button, Class<?> screen) {
        button.setOnClickListener(view -> startActivity(new Intent(this, screen)));
    }

    private void start(Intent game) {
        if (player().saved() == null) {
            startActivity(game);
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.replace_title)
                .setMessage(R.string.replace_text)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.replace_yes, (dialog, button) -> startActivity(game))
                .show();
    }

    private void askForCode() {
        DialogFieldBinding field = DialogFieldBinding.inflate(getLayoutInflater());
        field.field.setHint(R.string.friend_code);
        field.text.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.friend)
                .setMessage(R.string.friend_about)
                .setView(field.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.play, null)
                .show();
        // Set here, so that a wrong code doesn't close the dialog.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String code = String.valueOf(field.text.getText());
            if (Code.read(code) == null) field.field.setError(getString(R.string.friend_wrong));
            else {
                dialog.dismiss();
                start(GameActivity.friend(this, code));
            }
        });
    }
}
