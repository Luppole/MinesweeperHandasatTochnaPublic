package io.github.luppole.minesweeper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.time.LocalDate;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
public class PlayerTest {
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 1);
    private final Player player = new Player("Noa");

    private static Board finished(Level level, boolean won) {
        Board board = new Board(level, 4);
        board.begin(0);
        for (int cell = 0; cell < level.cells(); cell++) if (board.isMine(cell) != won) board.dig(cell);
        return board;
    }

    private Player.Result play(Level level, Player.Kind kind, boolean won, int seconds, boolean helped, LocalDate day) {
        return player.finish(finished(level, won), kind, seconds, helped, 0, day);
    }

    @Test
    public void winsBringPointsAndRecords() {
        Player.Result result = play(Level.EASY, Player.Kind.NORMAL, true, 40, false, TODAY);
        assertEquals(960, result.points());
        assertTrue(result.record());
        assertEquals(List.of(Achievement.FIRST_WIN), result.achievements());
        assertFalse(play(Level.EASY, Player.Kind.NORMAL, true, 50, false, TODAY).record());
        assertEquals(40, player.tally(Level.EASY).best);
        assertEquals(3800, play(Level.MEDIUM, Player.Kind.NORMAL, true, 100, false, TODAY).points());
    }

    @Test
    public void itemsHelpButDoNotSetRecords() {
        Player.Result result = play(Level.EASY, Player.Kind.NORMAL, true, 10, true, TODAY);
        assertFalse(result.record());
        assertEquals(990, result.points());
        assertEquals(0, player.tally(Level.EASY).best);
    }

    @Test
    public void aLossEndsTheStreak() {
        play(Level.EASY, Player.Kind.NORMAL, true, 40, false, TODAY);
        play(Level.EASY, Player.Kind.NORMAL, true, 40, false, TODAY);
        assertEquals(0, play(Level.EASY, Player.Kind.NORMAL, false, 5, false, TODAY).points());
        assertEquals(0, player.streak());
        assertEquals(2, player.longestStreak());
        assertEquals(3, player.played());
        assertEquals(2, player.won());
    }

    @Test
    public void boardsOfFriendsBringNoPoints() {
        Player.Result result = play(Level.HARD, Player.Kind.FRIEND, true, 200, false, TODAY);
        assertEquals(0, result.points());
        assertEquals(0, player.played());
        assertEquals(List.of(Achievement.FRIEND_BOARD), result.achievements());
    }

    @Test
    public void dailyWinsInARowAreCounted() {
        play(Level.MEDIUM, Player.Kind.DAILY, true, 90, false, TODAY);
        assertTrue(player.playedDaily(TODAY));
        play(Level.MEDIUM, Player.Kind.DAILY, true, 90, false, TODAY.plusDays(1));
        assertEquals(2, player.dailyStreak(TODAY.plusDays(2)));
        assertEquals(0, player.dailyStreak(TODAY.plusDays(3)));
        play(Level.MEDIUM, Player.Kind.DAILY, false, 90, false, TODAY.plusDays(2));
        assertEquals(0, player.dailyStreak(TODAY.plusDays(2)));
    }

    @Test
    public void itemsCostPoints() {
        assertFalse(player.buy(Item.HINT));
        play(Level.HARD, Player.Kind.NORMAL, true, 0, false, TODAY);
        assertEquals(9000, player.points());
        assertTrue(player.buy(Item.SHIELD));
        assertTrue(player.buy(Item.HINT));
        assertEquals(0, player.points());
        assertTrue(player.use(Item.HINT));
        assertFalse(player.use(Item.HINT));
        assertEquals(1, player.count(Item.SHIELD));
    }

    @Test
    public void everythingIsKept() throws Exception {
        play(Level.HARD, Player.Kind.NORMAL, true, 250, false, TODAY);
        play(Level.MEDIUM, Player.Kind.DAILY, false, 30, false, TODAY);
        player.buy(Item.HINT);
        Board board = new Board(Level.EASY, 12);
        board.dig(20);
        player.save(new Player.Saved(board, Player.Kind.NORMAL, 17, true));
        String json = player.toJson().toString();
        Player same = Player.fromJson(new JSONObject(json));
        assertEquals(json, same.toJson().toString());
        assertEquals(17, same.saved().seconds());
        assertEquals(board.marks(), same.saved().board().marks());
    }
}
