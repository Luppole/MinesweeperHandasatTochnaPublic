package io.github.luppole.minesweeper;

import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;

/**
 * Plays by logic alone: it only looks at open numbers and never guesses. Boards are made so that it
 * can finish them, and the hints are its next step.
 */
final class Solver {
    /** Cells that are surely safe, and the numbers that prove it. */
    record Step(Set<Integer> safe, Set<Integer> because) {
    }

    /** "Exactly this many mines are in these cells", and the numbers it comes from. */
    private record Fact(Set<Integer> cells, int mines, Set<Integer> from) {
    }

    private final Board board;
    private final boolean[] open;
    /** For each cell that is surely a mine, the numbers that prove it. */
    private final Set<Integer>[] known;
    /** Closed cells that are surely safe. Only filled when all of them are wanted. */
    private final Set<Integer> clear = new TreeSet<>();

    @SuppressWarnings("unchecked")
    private Solver(Board board, boolean[] open) {
        this.board = board;
        this.open = open;
        known = new Set[open.length];
    }

    /** The next step for a player who sees these open cells, or null when only a guess is left. */
    static Step next(Board board, boolean[] open) {
        return new Solver(board, open).next();
    }

    /** Every closed cell that is surely safe for a player who sees these open cells. */
    static Set<Integer> allSafe(Board board, boolean[] open) {
        Solver solver = new Solver(board, open);
        for (Step step = solver.next(); step != null; step = solver.next()) solver.clear.addAll(step.safe);
        return solver.clear;
    }

    /** Can the board be finished from its first cell without a guess? */
    static boolean canFinish(Board board, int start) {
        boolean[] open = new boolean[board.level.cells()];
        board.spread(start, open);
        Solver solver = new Solver(board, open);
        for (Step step = solver.next(); step != null; step = solver.next()) {
            for (int cell : step.safe) board.spread(cell, open);
        }
        for (int cell = 0; cell < open.length; cell++) {
            if (!open[cell] && !board.isMine(cell)) return false;
        }
        return true;
    }

    private Step next() {
        while (true) {
            Fact[] facts = facts();
            boolean learned = false;
            for (Fact fact : facts) {
                if (fact == null) continue;
                if (fact.mines == 0) return new Step(fact.cells, fact.from);
                learned |= learn(fact);
            }
            if (learned) continue;
            for (int cell = 0; cell < facts.length; cell++) {
                if (facts[cell] == null) continue;
                for (int other : around(cell)) {
                    if (facts[other] == null) continue;
                    Fact rest = subtract(facts[cell], facts[other]);
                    if (rest == null) continue;
                    if (rest.mines == 0) return new Step(rest.cells, rest.from);
                    learned |= learn(rest);
                }
            }
            if (!learned) return whenAllMinesAreKnown();
        }
    }

    private boolean learn(Fact fact) {
        if (fact.mines != fact.cells.size()) return false;
        boolean learned = false;
        for (int cell : fact.cells) {
            if (known[cell] != null) continue;
            known[cell] = fact.from;
            learned = true;
        }
        return learned;
    }

    /** What each open number says about the closed cells around it. */
    private Fact[] facts() {
        Fact[] facts = new Fact[open.length];
        for (int cell = 0; cell < open.length; cell++) {
            if (!open[cell] || board.isMine(cell) || board.number(cell) == 0) continue;
            Set<Integer> cells = new TreeSet<>();
            Set<Integer> from = new TreeSet<>();
            from.add(cell);
            int mines = board.number(cell);
            for (int near : board.neighbors(cell)) {
                // A mine that a shield opened is in plain sight.
                if (open[near] && board.isMine(near)) mines--;
                else if (known[near] != null) {
                    mines--;
                    from.addAll(known[near]);
                } else if (!open[near] && !clear.contains(near)) cells.add(near);
            }
            if (!cells.isEmpty()) facts[cell] = new Fact(cells, mines, from);
        }
        return facts;
    }

    /** When one number sees everything that another sees, the rest holds the difference. */
    private static Fact subtract(Fact big, Fact small) {
        if (big.cells.size() <= small.cells.size() || !big.cells.containsAll(small.cells)) return null;
        Set<Integer> cells = new TreeSet<>(big.cells);
        cells.removeAll(small.cells);
        Set<Integer> from = new TreeSet<>(big.from);
        from.addAll(small.from);
        return new Fact(cells, big.mines - small.mines, from);
    }

    private Step whenAllMinesAreKnown() {
        int mines = 0;
        Set<Integer> safe = new TreeSet<>();
        Set<Integer> because = new TreeSet<>();
        for (int cell = 0; cell < open.length; cell++) {
            if (known[cell] != null) because.addAll(known[cell]);
            if (known[cell] != null || open[cell] && board.isMine(cell)) mines++;
            else if (!open[cell] && !clear.contains(cell)) safe.add(cell);
        }
        return mines == board.level.mines && !safe.isEmpty() ? new Step(safe, because) : null;
    }

    /** Numbers can only share cells when they are at most two cells apart. */
    private int[] around(int cell) {
        int columns = board.level.columns;
        int row = cell / columns;
        int column = cell % columns;
        int[] found = new int[24];
        int count = 0;
        for (int r = Math.max(0, row - 2); r <= Math.min(board.level.rows - 1, row + 2); r++) {
            for (int c = Math.max(0, column - 2); c <= Math.min(columns - 1, column + 2); c++) {
                if (r != row || c != column) found[count++] = r * columns + c;
            }
        }
        return Arrays.copyOf(found, count);
    }
}
