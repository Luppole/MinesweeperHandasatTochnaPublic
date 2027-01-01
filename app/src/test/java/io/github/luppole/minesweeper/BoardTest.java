package io.github.luppole.minesweeper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;

public class BoardTest {
    private static Board started(Level level, int seed) {
        Board board = new Board(level, seed);
        board.dig(level.columns + 1);
        return board;
    }

    private static int find(Board board, boolean mine) {
        for (int cell = 0; cell < board.level.cells(); cell++) {
            if (!board.isOpen(cell) && !board.isFlagged(cell) && board.isMine(cell) == mine) return cell;
        }
        throw new AssertionError("no such cell");
    }

    @Test
    public void firstDigOpensAnAreaWithTheRightNumberOfMines() {
        for (Level level : Level.values()) {
            Board board = started(level, 5);
            int mines = 0;
            for (int cell = 0; cell < level.cells(); cell++) if (board.isMine(cell)) mines++;
            assertEquals(level.mines, mines);
            assertEquals(0, board.number(level.columns + 1));
            for (int near : board.neighbors(level.columns + 1)) assertTrue(board.isOpen(near));
        }
    }

    @Test
    public void everyBoardCanBeWonWithHintsAlone() {
        for (Level level : Level.values()) {
            for (int seed = 0; seed < 25; seed++) {
                Board board = started(level, seed);
                while (board.state() == Board.State.PLAYING) {
                    Solver.Step step = board.hint();
                    assertNotNull("stuck on " + board.code(), step);
                    for (int cell : step.safe()) {
                        assertFalse(board.isMine(cell));
                        board.dig(cell);
                    }
                }
                assertEquals(Board.State.WON, board.state());
                assertEquals(0, board.minesLeft());
            }
        }
    }

    @Test
    public void hintsStillWorkAfterASuperHintAndAShield() {
        for (int seed = 0; seed < 25; seed++) {
            Board board = started(Level.HARD, seed);
            board.openSafe(5);
            board.raiseShield();
            board.dig(find(board, true));
            assertEquals(Board.State.PLAYING, board.state());
            while (board.state() == Board.State.PLAYING) {
                Solver.Step step = board.hint();
                assertNotNull("stuck on " + board.code(), step);
                for (int cell : step.safe()) board.dig(cell);
            }
            assertEquals(Board.State.WON, board.state());
        }
    }

    @Test
    public void aMineEndsTheGameUnlessTheShieldIsUp() {
        Board board = started(Level.EASY, 1);
        board.raiseShield();
        board.dig(find(board, true));
        assertEquals(Board.State.PLAYING, board.state());
        assertFalse(board.hasShield());
        assertEquals(9, board.minesLeft());
        int mine = find(board, true);
        board.dig(mine);
        assertEquals(Board.State.LOST, board.state());
        assertEquals(mine, board.exploded());
        int safe = find(board, false);
        board.dig(safe);
        assertFalse(board.isOpen(safe));
    }

    @Test
    public void flagsProtectACell() {
        Board board = started(Level.EASY, 2);
        int mine = find(board, true);
        board.toggleFlag(mine);
        assertEquals(9, board.minesLeft());
        board.dig(mine);
        assertEquals(Board.State.PLAYING, board.state());
        board.toggleFlag(mine);
        assertEquals(10, board.minesLeft());
    }

    @Test
    public void diggingANumberWithItsFlagsOpensTheRest() {
        Board board = started(Level.EASY, 3);
        for (int cell = 0; cell < 64; cell++) if (board.isMine(cell)) board.toggleFlag(cell);
        for (int round = 0; round < 64 && board.state() == Board.State.PLAYING; round++) {
            for (int cell = 0; cell < 64; cell++) if (board.isOpen(cell)) board.dig(cell);
        }
        assertEquals(Board.State.WON, board.state());
    }

    @Test
    public void aNumberWithoutEnoughFlagsDoesNothing() {
        Board board = started(Level.EASY, 3);
        String before = board.marks();
        for (int cell = 0; cell < 64; cell++) if (board.isOpen(cell)) board.dig(cell);
        assertEquals(before, board.marks());
    }

    @Test
    public void codesMakeTheSameBoard() {
        for (Level level : Level.values()) {
            Board board = started(level, Code.SEEDS - 1);
            assertTrue(board.code(), board.code().matches("[0-9A-Z]{4}-[0-9A-Z]{4}"));
            Board same = Code.read(" " + board.code().toLowerCase().replace("-", " "));
            assertEquals(board.marks(), same.marks());
            for (int cell = 0; cell < level.cells(); cell++) assertEquals(board.isMine(cell), same.isMine(cell));
        }
    }

    @Test
    public void codesWithMistakesAreRefused() {
        String code = started(Level.MEDIUM, 77).code();
        assertNull(Code.read(""));
        assertNull(Code.read("hello"));
        assertNull(Code.read("****-****"));
        int missed = 0;
        for (int i = 0; i < code.length(); i++) {
            if (code.charAt(i) == '-') continue;
            String wrong = code.substring(0, i) + (code.charAt(i) == '7' ? '8' : '7') + code.substring(i + 1);
            if (Code.read(wrong) != null) missed++;
        }
        assertEquals(0, missed);
    }

    @Test
    public void theDailyBoardIsTheSameForEverybody() {
        LocalDate day = LocalDate.of(2027, 1, 1);
        assertEquals(Code.daily(day).code(), Code.daily(day).code());
        assertNotEquals(Code.daily(day).code(), Code.daily(day.plusDays(1)).code());
    }

    @Test
    public void aGameCanBeContinuedLater() {
        Board board = started(Level.MEDIUM, 9);
        board.toggleFlag(find(board, true));
        board.dig(find(board, false));
        board.raiseShield();
        Board later = Board.restore(board.code(), board.marks(), board.hasShield(), board.moves());
        assertEquals(board.marks(), later.marks());
        assertEquals(Board.State.PLAYING, later.state());
        assertTrue(later.hasShield());
        assertNull(Board.restore("broken", "", false, null));
    }
}
