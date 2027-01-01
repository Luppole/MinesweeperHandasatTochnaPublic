package io.github.luppole.minesweeper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

enum Achievement {
    FIRST_WIN(R.string.first_win, 1, Player::won),
    HUNDRED_GAMES(R.string.hundred_games, 100, Player::played),
    FIFTY_WINS(R.string.fifty_wins, 50, Player::won),
    TEN_IN_A_ROW(R.string.ten_in_a_row, 10, Player::longestStreak),
    HARD_WIN(R.string.hard_win, 1, player -> player.tally(Level.HARD).won),
    FAST_EASY(R.string.fast_easy, 1, player -> faster(player, Level.EASY, 30)),
    FAST_HARD(R.string.fast_hard, 1, player -> faster(player, Level.HARD, 300)),
    FRIEND_BOARD(R.string.friend_board, 1, Player::friendWins),
    TEN_ITEMS(R.string.ten_items, 10, Player::bought);

    final int title;
    final int goal;
    private final ToIntFunction<Player> progress;

    Achievement(int title, int goal, ToIntFunction<Player> progress) {
        this.title = title;
        this.goal = goal;
        this.progress = progress;
    }

    private static int faster(Player player, Level level, int seconds) {
        int best = player.tally(level).best;
        return best > 0 && best < seconds ? 1 : 0;
    }

    int progress(Player player) {
        return Math.min(goal, progress.applyAsInt(player));
    }

    static List<Achievement> reached(Player player) {
        List<Achievement> reached = new ArrayList<>();
        for (Achievement one : values()) if (one.progress(player) == one.goal) reached.add(one);
        return reached;
    }
}
