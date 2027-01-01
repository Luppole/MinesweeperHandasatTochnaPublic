package io.github.luppole.minesweeper;

import java.time.LocalDate;
import java.util.Locale;

/** Short codes such as K7QM-2PXA that stand for one exact board. */
final class Code {
    /** No I, L, O or U, because they look like other letters. */
    private static final String LETTERS = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
    static final int SEEDS = 1 << 25;

    private Code() {
    }

    static String write(Level level, int seed, int start) {
        long value = ((long) level.ordinal() << 33) | ((long) start << 25) | seed;
        value = (value << 5) | check(value);
        StringBuilder text = new StringBuilder();
        for (int i = 7; i >= 0; i--) {
            text.append(LETTERS.charAt((int) (value >> (i * 5)) & 31));
            if (i == 4) text.append('-');
        }
        return text.toString();
    }

    /** The board of a code with its first cell open, or null when the code has a mistake. */
    static Board read(String text) {
        String clean = text.toUpperCase(Locale.ROOT).replaceAll("[\\s-]", "")
                .replace('O', '0').replace('I', '1').replace('L', '1');
        if (clean.length() != 8) return null;
        long value = 0;
        for (char letter : clean.toCharArray()) {
            int digit = LETTERS.indexOf(letter);
            if (digit < 0) return null;
            value = (value << 5) | digit;
        }
        long rest = value >> 5;
        int level = (int) (rest >> 33);
        int start = (int) (rest >> 25) & 255;
        if (check(rest) != (value & 31) || level >= Level.values().length) return null;
        if (start >= Level.values()[level].cells()) return null;
        Board board = new Board(Level.values()[level], (int) (rest & (SEEDS - 1)));
        board.begin(start);
        return board;
    }

    private static long check(long value) {
        long sum = 7;
        for (long rest = value; rest > 0; rest >>= 5) sum = (sum * 3 + (rest & 31)) % 31;
        return sum;
    }

    /** Everybody gets the same board on the same day. */
    static Board daily(LocalDate day) {
        Board board = new Board(Level.MEDIUM, (int) Math.floorMod(day.toEpochDay() * 7919L, (long) SEEDS));
        board.begin(Level.MEDIUM.cells() / 2 + Level.MEDIUM.columns / 2);
        return board;
    }
}
