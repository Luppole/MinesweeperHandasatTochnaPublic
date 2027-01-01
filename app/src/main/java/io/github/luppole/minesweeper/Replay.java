package io.github.luppole.minesweeper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** A finished game, move by move, with what the numbers proved before each move. */
final class Replay {
    enum Kind { DIG, FLAG, UNFLAG, HINT, SUPER_HINT, SHIELD }

    /**
     * One move. The proven cells are the ones that were surely safe just before it, and are only known
     * for digs.
     */
    record Move(Kind kind, List<Integer> cells, boolean proven, Set<Integer> safe) {
        /** A dig that the numbers didn't prove, although they proved others. */
        boolean isGuess() {
            return kind == Kind.DIG && !proven;
        }
    }

    private final Board start;
    private final String[] texts;
    private final List<Move> moves = new ArrayList<>();

    Replay(Board game, String text) {
        start = game.fromStart();
        texts = text.isEmpty() ? new String[0] : text.split(" ");
        Board board = start.fromStart();
        for (String one : texts) {
            char kind = one.charAt(0);
            List<Integer> cells = cells(one);
            moves.add(describe(board, kind, cells));
            board.repeat(kind, cells);
        }
    }

    private static List<Integer> cells(String move) {
        List<Integer> cells = new ArrayList<>();
        if (move.length() > 1) for (String cell : move.substring(1).split("\\+")) cells.add(Integer.parseInt(cell));
        return cells;
    }

    private static Move describe(Board board, char kind, List<Integer> cells) {
        return switch (kind) {
            case 'd' -> {
                Set<Integer> safe = board.provenSafe();
                yield new Move(Kind.DIG, cells, safe.containsAll(board.targets(cells.get(0))), safe);
            }
            case 'f' -> plain(board.isFlagged(cells.get(0)) ? Kind.UNFLAG : Kind.FLAG, cells);
            case 'h' -> plain(Kind.HINT, cells);
            case 'o' -> plain(Kind.SUPER_HINT, cells);
            case 's' -> plain(Kind.SHIELD, cells);
            default -> throw new IllegalArgumentException("Unknown move " + kind);
        };
    }

    private static Move plain(Kind kind, List<Integer> cells) {
        return new Move(kind, cells, false, new TreeSet<>());
    }

    int size() {
        return moves.size();
    }

    /** A move, counted from 1. */
    Move move(int number) {
        return moves.get(number - 1);
    }

    /** The board after that many moves. */
    Board after(int count) {
        Board board = start.fromStart();
        for (int i = 0; i < count; i++) board.repeat(texts[i].charAt(0), cells(texts[i]));
        return board;
    }

    int guesses() {
        int count = 0;
        for (Move move : moves) if (move.isGuess()) count++;
        return count;
    }
}
