package io.github.luppole.minesweeper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** One game: where the mines are, what is open and what is flagged. Cells are numbered by rows. */
final class Board {
    enum State { NEW, PLAYING, WON, LOST }

    final Level level;
    /** The same seed and first cell always make the same mines. */
    final int seed;
    private final int[][] neighbors;
    private boolean[] mines;
    private final boolean[] open;
    private final boolean[] flags;
    private State state = State.NEW;
    private int start = -1;
    private int exploded = -1;
    private boolean shield;
    /** Every move since the first cell, for the replay. Null when its beginning isn't known. */
    private StringBuilder moves = new StringBuilder();

    Board(Level level, int seed) {
        this.level = level;
        this.seed = seed;
        open = new boolean[level.cells()];
        flags = new boolean[level.cells()];
        neighbors = new int[level.cells()][];
        for (int cell = 0; cell < neighbors.length; cell++) neighbors[cell] = findNeighbors(cell);
    }

    private int[] findNeighbors(int cell) {
        int row = cell / level.columns;
        int column = cell % level.columns;
        int[] found = new int[8];
        int count = 0;
        for (int r = Math.max(0, row - 1); r <= Math.min(level.rows - 1, row + 1); r++) {
            for (int c = Math.max(0, column - 1); c <= Math.min(level.columns - 1, column + 1); c++) {
                if (r != row || c != column) found[count++] = r * level.columns + c;
            }
        }
        return Arrays.copyOf(found, count);
    }

    /** Places the mines around the first cell, until the board can be finished without a guess. */
    void begin(int first) {
        if (state != State.NEW) return;
        start = first;
        Random random = new Random(seed * 1000L + first);
        List<Integer> free = new ArrayList<>();
        for (int cell = 0; cell < level.cells(); cell++) free.add(cell);
        free.remove((Integer) first);
        for (int near : neighbors[first]) free.remove((Integer) near);
        do {
            Collections.shuffle(free, random);
            mines = new boolean[level.cells()];
            for (int cell : free.subList(0, level.mines)) mines[cell] = true;
        } while (!Solver.canFinish(this, first));
        state = State.PLAYING;
        spread(first, open);
    }

    /** The same mines and first cell with nothing else open. */
    Board fromStart() {
        Board board = new Board(level, seed);
        board.mines = mines;
        board.start = start;
        board.state = State.PLAYING;
        board.spread(start, board.open);
        return board;
    }

    private void record(char kind, Iterable<Integer> cells) {
        if (moves == null) return;
        if (moves.length() > 0) moves.append(' ');
        moves.append(kind);
        String between = "";
        for (int cell : cells) {
            moves.append(between).append(cell);
            between = "+";
        }
    }

    /** The moves as text, such as "d14 f3", or null for a game that an older version began. */
    String moves() {
        return moves == null ? null : moves.toString();
    }

    private int countOpen() {
        int count = 0;
        for (boolean one : open) if (one) count++;
        return count;
    }

    /** Opens a cell. On an open number with enough flags around it, opens the rest around it. */
    void dig(int cell) {
        if (state == State.NEW) {
            begin(cell);
            checkWin();
            return;
        }
        int before = countOpen();
        if (state != State.PLAYING || flags[cell]) return;
        else if (!open[cell]) uncover(cell);
        else if (!mines[cell] && number(cell) > 0 && marked(cell) == number(cell)) {
            for (int near : neighbors[cell]) {
                if (!open[near] && !flags[near] && state == State.PLAYING) uncover(near);
            }
        }
        // Taps that change nothing are left out.
        if (countOpen() > before || state == State.LOST) record('d', List.of(cell));
        checkWin();
    }

    private void uncover(int cell) {
        if (!mines[cell]) spread(cell, open);
        else if (shield) {
            shield = false;
            open[cell] = true;
        } else {
            exploded = cell;
            state = State.LOST;
        }
    }

    /** Opens a safe cell, and everything around it when no mine is near. Flags stay closed. */
    void spread(int from, boolean[] open) {
        ArrayDeque<Integer> waiting = new ArrayDeque<>();
        waiting.add(from);
        while (!waiting.isEmpty()) {
            int cell = waiting.remove();
            if (open[cell] || flags[cell] && cell != from) continue;
            open[cell] = true;
            if (number(cell) == 0) for (int near : neighbors[cell]) waiting.add(near);
        }
    }

    private int marked(int cell) {
        int count = 0;
        for (int near : neighbors[cell]) if (flags[near] || open[near] && mines[near]) count++;
        return count;
    }

    private void checkWin() {
        if (state != State.PLAYING) return;
        for (int cell = 0; cell < open.length; cell++) if (!open[cell] && !mines[cell]) return;
        state = State.WON;
        for (int cell = 0; cell < open.length; cell++) flags[cell] = mines[cell] && !open[cell];
    }

    void toggleFlag(int cell) {
        if (state != State.PLAYING || open[cell]) return;
        flags[cell] = !flags[cell];
        record('f', List.of(cell));
    }

    /** A cell that is surely safe and the numbers that prove it. It takes wrong flags away. */
    Solver.Step hint() {
        if (state != State.PLAYING) return null;
        Solver.Step step = Solver.next(this, open);
        if (step != null) {
            for (int cell : step.safe()) flags[cell] = false;
            record('h', step.safe());
        }
        return step;
    }

    /** The cells that an open number could be opening when it is tapped, or the closed cell itself. */
    List<Integer> targets(int cell) {
        if (!open[cell]) return List.of(cell);
        List<Integer> found = new ArrayList<>();
        for (int near : neighbors[cell]) if (!open[near] && !flags[near]) found.add(near);
        return found;
    }

    /** Every closed cell that the open numbers prove to be safe. */
    Set<Integer> provenSafe() {
        return Solver.allSafe(this, open);
    }

    /** Opens some safe cells that are still closed. */
    void openSafe(int count) {
        if (state != State.PLAYING) return;
        List<Integer> safe = new ArrayList<>();
        for (int cell = 0; cell < open.length; cell++) if (!open[cell] && !mines[cell]) safe.add(cell);
        Collections.shuffle(safe);
        openSafe(safe.subList(0, Math.min(count, safe.size())));
    }

    private void openSafe(List<Integer> cells) {
        for (int cell : cells) {
            flags[cell] = false;
            spread(cell, open);
        }
        record('o', cells);
        checkWin();
    }

    /** Does one move of a replay again. */
    void repeat(char kind, List<Integer> cells) {
        switch (kind) {
            case 'd' -> dig(cells.get(0));
            case 'f' -> toggleFlag(cells.get(0));
            case 'h' -> {
                for (int cell : cells) flags[cell] = false;
            }
            case 'o' -> openSafe(cells);
            case 's' -> raiseShield();
            default -> throw new IllegalArgumentException("Unknown move " + kind);
        }
    }

    void raiseShield() {
        shield = true;
        record('s', List.of());
    }

    boolean hasShield() {
        return shield;
    }

    State state() {
        return state;
    }

    int exploded() {
        return exploded;
    }

    int[] neighbors(int cell) {
        return neighbors[cell];
    }

    boolean isMine(int cell) {
        return mines != null && mines[cell];
    }

    boolean isOpen(int cell) {
        return open[cell];
    }

    boolean isFlagged(int cell) {
        return flags[cell];
    }

    /** How many mines are around a cell. */
    int number(int cell) {
        int count = 0;
        for (int near : neighbors[cell]) if (mines[near]) count++;
        return count;
    }

    int minesLeft() {
        int left = level.mines;
        for (int cell = 0; cell < flags.length; cell++) if (flags[cell] || open[cell] && mines[cell]) left--;
        return left;
    }

    /** The code for a friend, who then gets the same mines and the same first cell. */
    String code() {
        return Code.write(level, seed, start);
    }

    /** The marks of a game that is still going, one letter for each cell. */
    String marks() {
        StringBuilder text = new StringBuilder();
        for (int cell = 0; cell < open.length; cell++) text.append(open[cell] ? 'o' : flags[cell] ? 'f' : '.');
        return text.toString();
    }

    /** The moves are null in a game that an older version saved. */
    static Board restore(String code, String marks, boolean shield, String moves) {
        Board board = Code.read(code);
        if (board == null || marks.length() != board.open.length) return null;
        for (int cell = 0; cell < board.open.length; cell++) {
            board.open[cell] = marks.charAt(cell) == 'o';
            board.flags[cell] = marks.charAt(cell) == 'f';
        }
        board.shield = shield;
        board.moves = moves == null ? null : new StringBuilder(moves);
        return board;
    }
}
