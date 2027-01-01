package io.github.luppole.minesweeper;

import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.function.Consumer;

import io.github.luppole.minesweeper.databinding.DialogFieldBinding;

/** Who plays, with their numbers, achievements and last games. */
public final class PlayerActivity extends Screen {
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        list = showList(R.string.profile);
        fill();
    }

    private void fill() {
        list.removeAllViews();
        Player player = player();
        add(list, R.style.Words, player.name).setTextSize(24);
        add(list, R.style.Words_Soft, getString(R.string.won_points, number(player.points())));

        LinearLayout buttons = new LinearLayout(this);
        list.addView(buttons);
        addButton(buttons, R.string.player_rename, view -> askName(R.string.player_rename, player.name, name -> {
            player.name = name;
            players.save();
        }));
        if (players.all().size() > 1) addButton(buttons, R.string.player_remove, view -> remove(player));

        add(list, R.style.Words_Heading, getString(R.string.players));
        for (Player one : players.all()) {
            if (one == player) continue;
            add(list, R.style.Tile, one.name).setOnClickListener(view -> {
                players.choose(one);
                fill();
            });
        }
        add(list, R.style.Tile, getString(R.string.player_add))
                .setOnClickListener(view -> askName(R.string.player_add, "", players::add));

        add(list, R.style.Words_Heading, getString(R.string.numbers));
        int games = player.played();
        long seconds = 0;
        for (Level level : Level.values()) seconds += player.tally(level).seconds;
        addRow(list, getString(R.string.stat_games), null, number(games));
        addRow(list, getString(R.string.stat_won), null, number(player.won()));
        addRow(list, getString(R.string.stat_rate), null,
                getString(R.string.percent, games == 0 ? 0 : Math.round(100f * player.won() / games)));
        addRow(list, getString(R.string.stat_average), null,
                getString(R.string.seconds, games == 0 ? 0 : seconds / games));
        addRow(list, getString(R.string.stat_streak), null, number(player.streak()));
        addRow(list, getString(R.string.stat_longest), null, number(player.longestStreak()));

        add(list, R.style.Words_Heading, getString(R.string.achievements));
        for (Achievement one : Achievement.values()) {
            int progress = one.progress(player);
            addRow(list, getString(one.title), null, progress == one.goal ? getString(R.string.done)
                    : getString(R.string.progress, progress, one.goal));
        }

        add(list, R.style.Words_Heading, getString(R.string.history));
        if (player.games().isEmpty()) add(list, R.style.Words_Soft, getString(R.string.history_none));
        for (Player.Game game : player.games()) {
            CharSequence when = DateUtils.getRelativeDateTimeString(this, game.at(), DateUtils.MINUTE_IN_MILLIS,
                    DateUtils.WEEK_IN_MILLIS, 0);
            String about = switch (game.kind()) {
                case NORMAL -> when.toString();
                case DAILY -> getString(R.string.history_daily, when);
                case FRIEND -> getString(R.string.history_friend, when);
            };
            View row = addRow(list, getString(game.won() ? R.string.history_won : R.string.history_lost, name(game.level()),
                    game.seconds()), about, game.moves() == null ? null : getString(R.string.watch));
            if (game.moves() == null) continue;
            row.setOnClickListener(view -> startActivity(ReplayActivity.of(this, game.code(), game.moves())));
        }
    }

    private void addButton(LinearLayout row, int text, View.OnClickListener action) {
        TextView button = new TextView(this, null, 0, R.style.Tile);
        button.setText(text);
        button.setOnClickListener(action);
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        place.topMargin = pixels(8);
        if (row.getChildCount() > 0) place.setMarginStart(pixels(8));
        row.addView(button, place);
    }

    private void askName(int title, String now, Consumer<String> save) {
        DialogFieldBinding field = DialogFieldBinding.inflate(getLayoutInflater());
        field.field.setHint(R.string.player_name);
        field.text.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        field.text.setFilters(new InputFilter[]{new InputFilter.LengthFilter(20)});
        field.text.setText(now);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this).setTitle(title).setView(field.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (view, button) -> {
                    String name = String.valueOf(field.text.getText()).trim();
                    if (name.isEmpty()) return;
                    save.accept(name);
                    fill();
                }).create();
        dialog.show();
    }

    private void remove(Player player) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.player_remove_title, player.name))
                .setMessage(R.string.player_remove_text)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.player_remove, (dialog, button) -> {
                    players.remove(player);
                    fill();
                }).show();
    }
}
