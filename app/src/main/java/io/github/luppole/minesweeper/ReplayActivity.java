package io.github.luppole.minesweeper;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;

import androidx.annotation.NonNull;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import io.github.luppole.minesweeper.databinding.ActivityReplayBinding;

/** Shows a finished game again, move by move, and says which moves were guesses. */
public final class ReplayActivity extends Screen implements BoardView.Listener {
    private static final String CODE = "code";
    private static final String MOVES = "moves";
    private static final String STEP = "step";
    private static final long MOVE_TIME = 700;

    private final Handler clock = new Handler(Looper.getMainLooper());
    private ActivityReplayBinding views;
    private Replay replay;
    private int step;
    private boolean playing;

    static Intent of(Context context, String code, String moves) {
        return new Intent(context, ReplayActivity.class).putExtra(CODE, code).putExtra(MOVES, moves);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        views = ActivityReplayBinding.inflate(getLayoutInflater());
        show(views.getRoot());
        arrange();
        replay = new Replay(Code.read(getIntent().getStringExtra(CODE)), getIntent().getStringExtra(MOVES));
        views.header.title.setText(R.string.replay);
        views.header.back.setOnClickListener(view -> finish());
        views.previous.setOnClickListener(view -> jump(step - 1));
        views.next.setOnClickListener(view -> jump(step + 1));
        views.guess.setOnClickListener(view -> jump(nextGuess()));
        views.guess.setVisibility(replay.guesses() > 0 ? View.VISIBLE : View.GONE);
        views.play.setOnClickListener(view -> {
            if (playing) stop();
            else play();
        });
        views.place.setMax(replay.size());
        views.place.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int place, boolean fromUser) {
                if (fromUser) jump(place);
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
                stop();
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });
        goTo(state == null ? 0 : state.getInt(STEP));
    }

    /** The buttons are beside the board when the phone lies on its side. */
    private void arrange() {
        if (getResources().getConfiguration().orientation != Configuration.ORIENTATION_LANDSCAPE) return;
        int fill = LinearLayout.LayoutParams.MATCH_PARENT;
        views.body.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams board = new LinearLayout.LayoutParams(0, fill, 1);
        board.setMargins(pixels(12), 0, pixels(12), pixels(12));
        views.board.setLayoutParams(board);
        views.side.setLayoutParams(new LinearLayout.LayoutParams(pixels(340), fill));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(STEP, step);
    }

    @Override
    protected void onPause() {
        super.onPause();
        stop();
    }

    private void play() {
        playing = true;
        views.play.setText(R.string.replay_pause);
        if (step == replay.size()) goTo(0);
        clock.postDelayed(this::playOn, MOVE_TIME);
    }

    private void playOn() {
        goTo(step + 1);
        if (step == replay.size()) stop();
        else clock.postDelayed(this::playOn, MOVE_TIME);
    }

    private void stop() {
        playing = false;
        clock.removeCallbacksAndMessages(null);
        views.play.setText(R.string.play);
    }

    private void jump(int to) {
        stop();
        goTo(to);
    }

    /** The next guess after this move. After the last one it starts over. */
    private int nextGuess() {
        for (int i = 1; i <= replay.size(); i++) {
            int place = (step + i - 1) % replay.size() + 1;
            if (replay.move(place).isGuess()) return place;
        }
        return step;
    }

    private void goTo(int to) {
        step = Math.max(0, Math.min(replay.size(), to));
        Board board = replay.after(step);
        Replay.Move move = step == 0 ? null : replay.move(step);
        views.board.show(board, this);
        if (move != null) {
            views.board.showMarked(move.cells());
            if (move.isGuess()) views.board.showHint(new Solver.Step(stillClosed(board, move.safe()), Set.of()));
        }
        views.place.setProgress(step);
        views.count.setText(getString(R.string.replay_move, step, replay.size()));
        views.guesses.setText(replay.guesses() == 0 ? getString(R.string.guesses_none)
                : getResources().getQuantityString(R.plurals.guesses, replay.guesses(), replay.guesses()));
        views.message.setText(move == null ? getString(R.string.replay_start) : describe(board, move));
        views.previous.setEnabled(step > 0);
        views.next.setEnabled(step < replay.size());
        views.previous.setAlpha(step > 0 ? 1 : 0.5f);
        views.next.setAlpha(step < replay.size() ? 1 : 0.5f);
    }

    private static Set<Integer> stillClosed(Board board, Set<Integer> safe) {
        Set<Integer> closed = new TreeSet<>();
        for (int cell : safe) if (!board.isOpen(cell)) closed.add(cell);
        return closed;
    }

    private String describe(Board board, Replay.Move move) {
        String text = getString(switch (move.kind()) {
            case DIG -> !move.isGuess() ? R.string.replay_proven
                    : stillClosed(board, move.safe()).isEmpty() ? R.string.replay_guess : R.string.replay_guess_safe;
            case FLAG -> R.string.replay_flag;
            case UNFLAG -> R.string.replay_unflag;
            case HINT -> R.string.replay_hint;
            case SUPER_HINT -> R.string.replay_super_hint;
            case SHIELD -> R.string.replay_shield;
        });
        return board.state() == Board.State.LOST ? getString(R.string.replay_boom, text) : text;
    }

    /** The board can only be looked at here. */
    @Override
    public void onTap(int cell) {
    }

    @Override
    public void onHold(int cell) {
    }
}
