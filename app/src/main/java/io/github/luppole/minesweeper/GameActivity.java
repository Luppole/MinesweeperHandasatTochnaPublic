package io.github.luppole.minesweeper;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import io.github.luppole.minesweeper.databinding.ActivityGameBinding;

public final class GameActivity extends Screen implements BoardView.Listener {
    private static final String LEVEL = "level";
    private static final String CODE = "code";
    private static final String DAILY = "daily";
    private static final long DETECTOR_TIME = 2000;

    private final Handler clock = new Handler(Looper.getMainLooper());
    private ActivityGameBinding views;
    private Board board;
    private Player.Kind kind;
    private LocalDate day;
    private boolean helped;
    private boolean flagging;
    /** The time until the last pause, and when the game went on after it. */
    private long played;
    private long since = -1;

    static Intent fresh(Context context, Level level) {
        return new Intent(context, GameActivity.class).putExtra(LEVEL, level.name());
    }

    static Intent daily(Context context) {
        return new Intent(context, GameActivity.class).putExtra(DAILY, true);
    }

    static Intent friend(Context context, String code) {
        return new Intent(context, GameActivity.class).putExtra(CODE, code);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        views = ActivityGameBinding.inflate(getLayoutInflater());
        show(views.getRoot());
        views.home.setOnClickListener(view -> finish());
        views.dig.setOnClickListener(view -> setFlagging(false));
        views.flag.setOnClickListener(view -> setFlagging(true));
        views.items.setOnClickListener(view -> chooseItem());
        views.again.setOnClickListener(view -> startFresh(board.level));
        views.watch.setOnClickListener(view -> startActivity(ReplayActivity.of(this, board.code(), board.moves())));
        views.challenge.setOnClickListener(view -> challenge());
        setFlagging(false);
        arrange(getResources().getConfiguration());

        Player.Saved saved = player().saved();
        String code = getIntent().getStringExtra(CODE);
        String level = getIntent().getStringExtra(LEVEL);
        // After turning the phone the saved game goes on, whatever the screen was opened for.
        if (saved != null && (state != null || getIntent().getExtras() == null)) {
            begin(saved.board(), saved.kind(), saved.seconds(), saved.helped());
        } else if (code != null) begin(Code.read(code), Player.Kind.FRIEND, 0, false);
        else if (getIntent().getBooleanExtra(DAILY, false) && !player().playedDaily(LocalDate.now())) {
            begin(Code.daily(LocalDate.now()), Player.Kind.DAILY, 0, false);
        } else startFresh(level == null ? Level.EASY : Level.valueOf(level));
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration now) {
        super.onConfigurationChanged(now);
        arrange(now);
    }

    /** The buttons are below the board, or beside it when the phone lies on its side. */
    private void arrange(Configuration now) {
        boolean wide = now.orientation == Configuration.ORIENTATION_LANDSCAPE;
        int fill = LinearLayout.LayoutParams.MATCH_PARENT;
        int wrap = LinearLayout.LayoutParams.WRAP_CONTENT;
        views.body.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        LinearLayout.LayoutParams board = new LinearLayout.LayoutParams(wide ? 0 : fill, wide ? fill : 0, 1);
        board.setMargins(pixels(12), 0, pixels(12), wide ? pixels(12) : 0);
        views.board.setLayoutParams(board);
        views.side.setLayoutParams(new LinearLayout.LayoutParams(wide ? pixels(220) : fill, wide ? fill : wrap));
        for (LinearLayout buttons : new LinearLayout[]{views.tools, views.resultButtons}) {
            buttons.setOrientation(wide ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
            for (int i = 0; i < buttons.getChildCount(); i++) {
                LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(wide ? fill : 0, wrap, wide ? 0 : 1);
                place.topMargin = pixels(8);
                if (!wide && i > 0) place.setMarginStart(pixels(8));
                buttons.getChildAt(i).setLayoutParams(place);
            }
        }
    }

    private void startFresh(Level level) {
        begin(new Board(level, new Random().nextInt(Code.SEEDS)), Player.Kind.NORMAL, 0, false);
    }

    private void begin(Board next, Player.Kind nextKind, int seconds, boolean wasHelped) {
        board = next;
        kind = nextKind;
        // A daily board can still be open after midnight.
        LocalDate today = LocalDate.now();
        boolean fromToday = kind != Player.Kind.DAILY || board.code().equals(Code.daily(today).code());
        day = fromToday ? today : today.minusDays(1);
        helped = wasHelped;
        played = seconds * 1000L;
        since = -1;
        views.board.show(board, this);
        views.result.setVisibility(View.GONE);
        views.tools.setVisibility(View.VISIBLE);
        views.message.setText("");
        update();
    }

    @Override
    protected void onResume() {
        super.onResume();
        update();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopClock();
        if (board.state() == Board.State.PLAYING) {
            player().save(new Player.Saved(board, kind, seconds(), helped));
            players.save();
        }
    }

    private int seconds() {
        long time = since < 0 ? played : played + SystemClock.elapsedRealtime() - since;
        return (int) (time / 1000);
    }

    private void stopClock() {
        clock.removeCallbacksAndMessages(null);
        if (since >= 0) played += SystemClock.elapsedRealtime() - since;
        since = -1;
    }

    private void tick() {
        views.time.setText(getString(R.string.time, seconds()));
        clock.postDelayed(this::tick, 250);
    }

    /** Shows the game as it is now, and lets the clock run while it goes on. */
    private void update() {
        views.board.changed();
        views.mines.setText(getString(R.string.mines_left, board.minesLeft()));
        views.time.setText(getString(R.string.time, seconds()));
        views.shield.setVisibility(board.hasShield() ? View.VISIBLE : View.INVISIBLE);
        if (board.state() == Board.State.PLAYING && since < 0) {
            since = SystemClock.elapsedRealtime();
            tick();
        }
    }

    private void setFlagging(boolean on) {
        flagging = on;
        views.flag.setSelected(on);
        views.dig.setSelected(!on);
        views.flag.setBackgroundResource(on ? R.drawable.tile_gold : R.drawable.tile);
        views.dig.setBackgroundResource(on ? R.drawable.tile : R.drawable.tile_gold);
    }

    @Override
    public void onTap(int cell) {
        if (flagging && board.state() == Board.State.PLAYING && !board.isOpen(cell)) flag(cell);
        else dig(cell);
    }

    /** Holding a tile does what the other button does. */
    @Override
    public void onHold(int cell) {
        if (flagging || board.state() == Board.State.NEW) dig(cell);
        else flag(cell);
    }

    private void flag(int cell) {
        if (board.state() != Board.State.PLAYING || board.isOpen(cell)) return;
        board.toggleFlag(cell);
        if (Options.VIBRATE.isOn(this)) views.board.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        update();
    }

    private void dig(int cell) {
        if (board.state() == Board.State.WON || board.state() == Board.State.LOST) return;
        boolean hadShield = board.hasShield();
        board.dig(cell);
        views.board.showHint(null);
        views.message.setText(hadShield && !board.hasShield() ? getString(R.string.shield_used) : "");
        update();
        endIfOver();
    }

    private void endIfOver() {
        if (board.state() == Board.State.PLAYING) return;
        stopClock();
        boolean won = board.state() == Board.State.WON;
        if (!won) Music.explode(this);
        Player.Result result = player().finish(board, kind, seconds(), helped, System.currentTimeMillis(), day);
        players.save();
        views.message.setText("");
        views.board.showHint(null);
        views.board.showMines(false);
        views.tools.setVisibility(View.GONE);
        views.result.setVisibility(View.VISIBLE);
        views.resultTitle.setText(won ? getString(R.string.won, seconds()) : getString(R.string.lost));
        List<String> lines = new ArrayList<>();
        if (result.points() > 0) lines.add(getString(R.string.won_points, number(result.points())));
        if (result.record()) lines.add(getString(R.string.won_record));
        for (Achievement one : result.achievements()) {
            lines.add(getString(R.string.won_achievement, getString(one.title)));
        }
        if (!won) lines.add(getString(R.string.lost_text));
        views.watch.setVisibility(board.moves() == null ? View.GONE : View.VISIBLE);
        if (board.moves() != null) {
            int guesses = new Replay(board, board.moves()).guesses();
            lines.add(guesses == 0 ? getString(R.string.guesses_none)
                    : getResources().getQuantityString(R.plurals.guesses, guesses, guesses));
        }
        views.resultText.setText(String.join("\n", lines));
        views.resultText.setVisibility(lines.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void challenge() {
        String text = board.state() == Board.State.WON ? getString(R.string.challenge_won, seconds(), board.code())
                : getString(R.string.challenge_lost, board.code());
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, getString(R.string.challenge)));
    }

    private void chooseItem() {
        if (board.state() == Board.State.NEW) {
            views.message.setText(R.string.first_dig);
            return;
        }
        List<Item> items = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (Item item : Item.values()) {
            if (player().count(item) == 0) continue;
            items.add(item);
            names.add(getString(R.string.item_count, getString(item.name), player().count(item)));
        }
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this).setTitle(R.string.items)
                .setNegativeButton(R.string.back, null);
        if (items.isEmpty()) dialog.setMessage(R.string.no_items);
        else dialog.setItems(names.toArray(new String[0]), (view, chosen) -> use(items.get(chosen)));
        dialog.show();
    }

    void use(Item item) {
        if (board.state() != Board.State.PLAYING) return;
        // Nothing is spent on a second shield.
        if (item == Item.SHIELD && board.hasShield()) return;
        Solver.Step step = item == Item.HINT ? board.hint() : null;
        if (item == Item.HINT && step == null || !player().use(item)) return;
        helped = true;
        views.message.setText("");
        switch (item) {
            case HINT -> {
                views.board.showHint(step);
                views.message.setText(R.string.hint_shown);
            }
            case SUPER_HINT -> board.openSafe(5);
            case SHIELD -> board.raiseShield();
            case DETECTOR -> {
                views.board.showMines(true);
                views.board.postDelayed(() -> views.board.showMines(false), DETECTOR_TIME);
            }
        }
        player().save(new Player.Saved(board, kind, seconds(), helped));
        players.save();
        update();
        endIfOver();
    }
}
