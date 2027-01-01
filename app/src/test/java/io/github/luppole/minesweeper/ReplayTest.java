package io.github.luppole.minesweeper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.time.LocalDate;
import java.util.Random;

@RunWith(RobolectricTestRunner.class)
public class ReplayTest {
    private static Board started(Level level, int seed) {
        Board board = new Board(level, seed);
        board.begin(level.columns + 1);
        return board;
    }

    private static void playByLogic(Board board) {
        while (board.state() == Board.State.PLAYING) board.dig(board.provenSafe().iterator().next());
    }

    @Test
    public void everyReplayEndsLikeItsGame() {
        Random random = new Random(1);
        for (int seed = 0; seed < 60; seed++) {
            Board board = started(Level.values()[seed % 3], seed);
            for (int i = 0; i < 400 && board.state() == Board.State.PLAYING; i++) {
                int cell = random.nextInt(board.level.cells());
                switch (random.nextInt(40)) {
                    case 0 -> board.hint();
                    case 1 -> board.openSafe(5);
                    case 2 -> board.raiseShield();
                    case 3, 4, 5 -> board.toggleFlag(cell);
                    default -> board.dig(board.provenSafe().stream().findAny().orElse(cell));
                }
                if (i % 9 == 0) board.dig(cell);
            }
            Replay replay = new Replay(Code.read(board.code()), board.moves());
            Board last = replay.after(replay.size());
            assertEquals(board.marks(), last.marks());
            assertEquals(board.state(), last.state());
            assertEquals(board.exploded(), last.exploded());
        }
    }

    @Test
    public void everythingThatIsProvenIsSafe() {
        for (Level level : Level.values()) {
            for (int seed = 0; seed < 20; seed++) {
                Board board = started(level, seed);
                while (board.state() == Board.State.PLAYING) {
                    assertFalse("stuck on " + board.code(), board.provenSafe().isEmpty());
                    for (int cell : board.provenSafe()) assertFalse(board.isMine(cell));
                    board.dig(board.provenSafe().iterator().next());
                }
            }
        }
    }

    @Test
    public void onlyUnprovenDigsAreGuesses() {
        Board board = started(Level.EASY, 3);
        playByLogic(board);
        assertEquals(0, new Replay(board, board.moves()).guesses());

        Board lost = started(Level.EASY, 3);
        int mine = 0;
        while (!lost.isMine(mine)) mine++;
        lost.toggleFlag(mine);
        lost.toggleFlag(mine);
        lost.dig(mine);
        Replay replay = new Replay(lost, lost.moves());
        assertEquals(3, replay.size());
        assertEquals(Replay.Kind.FLAG, replay.move(1).kind());
        assertEquals(Replay.Kind.UNFLAG, replay.move(2).kind());
        assertTrue(replay.move(3).isGuess());
        assertFalse(replay.move(3).safe().isEmpty());
        assertEquals(Board.State.PLAYING, replay.after(2).state());
    }

    @Test
    public void openingAroundANumberCountsAsOneMove() {
        Board board = started(Level.EASY, 3);
        for (int cell = 0; cell < 64; cell++) if (board.isMine(cell)) board.toggleFlag(cell);
        int number = 0;
        while (!board.isOpen(number) || board.number(number) == 0 || board.targets(number).isEmpty()) number++;
        board.dig(number);
        board.dig(number);
        Replay replay = new Replay(board, board.moves());
        assertEquals("The second tap changes nothing", Level.EASY.mines + 1, replay.size());
        assertEquals(Replay.Kind.DIG, replay.move(replay.size()).kind());
    }

    @Test
    public void movesAreSavedWithTheGameAndOnlyKeptForTheLastOnes() throws Exception {
        Player player = new Player("Noa");
        for (int i = 0; i < Player.REPLAYS_KEPT + 2; i++) {
            Board board = started(Level.EASY, i);
            playByLogic(board);
            player.finish(board, Player.Kind.NORMAL, 10, false, i, LocalDate.of(2027, 1, 1));
        }
        Board going = started(Level.HARD, 9);
        going.dig(going.provenSafe().iterator().next());
        player.save(new Player.Saved(going, Player.Kind.NORMAL, 5, false));

        Player later = Player.fromJson(new JSONObject(player.toJson().toString()));
        assertEquals(player.games(), later.games());
        assertNotNull(later.games().get(Player.REPLAYS_KEPT - 1).moves());
        assertNull(later.games().get(Player.REPLAYS_KEPT).moves());
        Board again = later.saved().board();
        playByLogic(again);
        Replay replay = new Replay(again, again.moves());
        assertEquals(again.marks(), replay.after(replay.size()).marks());
    }

    @Test
    public void aGameFromAnOlderVersionHasNoReplay() {
        Board board = started(Level.EASY, 3);
        Board older = Board.restore(board.code(), board.marks(), false, null);
        playByLogic(older);
        assertEquals(Board.State.WON, older.state());
        assertNull(older.moves());
    }
}
