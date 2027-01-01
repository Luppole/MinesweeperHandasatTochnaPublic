package io.github.luppole.minesweeper;

enum Level {
    EASY(8, 8, 10, 1000, 1),
    MEDIUM(10, 14, 23, 2000, 2),
    HARD(12, 20, 45, 3000, 3);

    final int columns;
    final int rows;
    final int mines;
    private final int base;
    private final int times;

    Level(int columns, int rows, int mines, int base, int times) {
        this.columns = columns;
        this.rows = rows;
        this.mines = mines;
        this.base = base;
        this.times = times;
    }

    int cells() {
        return columns * rows;
    }

    /** What a win is worth. Fast wins are worth more. */
    int points(int seconds) {
        return Math.max(0, base - seconds) * times;
    }
}
