package io.github.luppole.minesweeper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZonedDateTime;

/**
 * Plays on the real screens. With -Dscreenshots=folder it also saves pictures of them, which are the
 * ones in the README.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreensTest {
    private final Context context = RuntimeEnvironment.getApplication();
    private Board sample;

    @Before
    public void prepare() {
        Players.forget();
        for (Options option : new Options[]{Options.MUSIC, Options.SOUNDS}) option.set(context, false);
        sample = new Board(Level.EASY, 21);
        sample.begin(27);
    }

    private static void wait(int milliseconds) {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(milliseconds));
    }

    private static <T extends Activity> T open(Class<T> screen, Intent intent) {
        T activity = Robolectric.buildActivity(screen, intent).setup().get();
        wait(50);
        return activity;
    }

    private GameActivity play(Board board) {
        return open(GameActivity.class, GameActivity.friend(context, board.code()));
    }

    private static String text(Activity activity, int id) {
        return ((TextView) activity.findViewById(id)).getText().toString();
    }

    private static String all(View view) {
        if (view.getVisibility() != View.VISIBLE) return "";
        if (view instanceof TextView text) return text.getText() + "\n";
        StringBuilder found = new StringBuilder();
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) found.append(all(group.getChildAt(i)));
        }
        return found.toString();
    }

    private static String all(Activity activity) {
        return all(activity.getWindow().getDecorView());
    }

    private static void picture(Activity activity, String name) throws IOException {
        wait(50);
        String folder = System.getProperty("screenshots", "");
        if (folder.isEmpty()) return;
        View view = activity.getWindow().getDecorView();
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        try (FileOutputStream out = new FileOutputStream(new File(folder, name + ".png"))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    /** A real touch in the middle of a cell. */
    private static void touch(GameActivity activity, Board board, int cell, int milliseconds) {
        BoardView view = activity.findViewById(R.id.board);
        for (float y = 1; y < view.getHeight(); y += 4) {
            for (float x = 1; x < view.getWidth(); x += 4) {
                if (view.cellAt(x, y) != cell) continue;
                long now = android.os.SystemClock.uptimeMillis();
                view.onTouchEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x + 6, y + 6, 0));
                wait(milliseconds);
                view.onTouchEvent(MotionEvent.obtain(now, now + milliseconds, MotionEvent.ACTION_UP, x + 6, y + 6, 0));
                return;
            }
        }
        throw new AssertionError("no cell " + cell);
    }

    private static int closed(Board board, boolean mine) {
        for (int cell = 0; cell < board.level.cells(); cell++) {
            if (!board.isOpen(cell) && board.isMine(cell) == mine) return cell;
        }
        throw new AssertionError();
    }

    private static void winBy(GameActivity activity, Board board) {
        for (int cell = 0; cell < board.level.cells(); cell++) if (!board.isMine(cell)) activity.onTap(cell);
    }

    private Player rich() {
        Player player = Players.get(context).current();
        Board hard = new Board(Level.HARD, 1);
        hard.begin(50);
        for (int cell = 0; cell < hard.level.cells(); cell++) if (!hard.isMine(cell)) hard.dig(cell);
        for (int i = 0; i < 3; i++) {
            player.finish(hard, Player.Kind.NORMAL, 212 + i, false, System.currentTimeMillis(), LocalDate.now());
        }
        return player;
    }

    @Test
    public void homeShowsThePlayer() throws Exception {
        rich();
        MainActivity home = open(MainActivity.class, null);
        assertEquals("Player 1, 25,083 points".replace("25,083", Screen.number(2788 * 3 + 2787 * 3 + 2786 * 3)),
                text(home, R.id.who));
        assertEquals("Best: 212 s", text(home, R.id.hard_best));
        assertEquals("Mines: 10", text(home, R.id.easy_best));
        assertEquals(View.GONE, home.findViewById(R.id.go_on).getVisibility());
        picture(home, "home");
        home.findViewById(R.id.medium).performClick();
        assertEquals(GameActivity.class.getName(),
                Shadows.shadowOf(home).getNextStartedActivity().getComponent().getClassName());
    }

    @Test
    public void touchingOpensAndHoldingFlags() {
        GameActivity game = play(sample);
        int mine = closed(sample, true);
        touch(game, sample, mine, 900);
        assertEquals("Mines 9", text(game, R.id.mines));
        touch(game, sample, mine, 20);
        assertEquals("A flag protects the tile", View.GONE, game.findViewById(R.id.result).getVisibility());
        game.findViewById(R.id.flag).performClick();
        touch(game, sample, mine, 20);
        assertEquals("Mines 10", text(game, R.id.mines));
        game.findViewById(R.id.dig).performClick();
        touch(game, sample, mine, 20);
        assertTrue(all(game), all(game).contains("Boom!"));
    }

    @Test
    public void aWinShowsTheResultAndCanBeSent() throws Exception {
        GameActivity game = play(sample);
        wait(12_000);
        assertEquals("Time 12", text(game, R.id.time));
        winBy(game, sample);
        assertEquals("You won in 12 s!", text(game, R.id.result_title));
        assertTrue(text(game, R.id.result_text).contains("Win a friend's board"));
        picture(game, "won");
        game.findViewById(R.id.challenge).performClick();
        Intent send = Shadows.shadowOf(game).getNextStartedActivity().getParcelableExtra(Intent.EXTRA_INTENT, Intent.class);
        assertTrue(send.getStringExtra(Intent.EXTRA_TEXT).contains("in 12 s"));
        assertTrue(send.getStringExtra(Intent.EXTRA_TEXT).contains(sample.code()));
        game.findViewById(R.id.again).performClick();
        assertEquals("Time 0", text(game, R.id.time));
        assertEquals(View.GONE, game.findViewById(R.id.result).getVisibility());
    }

    @Test
    public void aLostGameCanBeWatchedAgain() throws Exception {
        Board board = new Board(Level.MEDIUM, 3);
        board.begin(75);
        GameActivity game = play(board);
        for (int i = 0; i < 12; i++) {
            int safe = board.provenSafe().iterator().next();
            board.dig(safe);
            game.onTap(safe);
            int mine = closed(board, true);
            if (i % 4 == 0 && !board.isFlagged(mine)) {
                board.toggleFlag(mine);
                game.onHold(mine);
            }
        }
        int mine = 0;
        while (!board.isMine(mine) || board.isFlagged(mine)) mine++;
        game.onTap(mine);
        assertTrue(text(game, R.id.result_text).endsWith("1 guess"));
        picture(game, "lost");
        game.findViewById(R.id.watch).performClick();
        ReplayActivity replay = open(ReplayActivity.class, Shadows.shadowOf(game).getNextStartedActivity());
        int moves = ((SeekBar) replay.findViewById(R.id.place)).getMax();
        assertEquals("Move 0 of " + moves, text(replay, R.id.count));
        replay.findViewById(R.id.next).performClick();
        assertEquals("The numbers proved that this was safe.", text(replay, R.id.message));
        replay.findViewById(R.id.guess).performClick();
        assertEquals("Move " + moves + " of " + moves, text(replay, R.id.count));
        assertEquals("Boom! A guess. The numbers proved that the green tiles were safe.", text(replay, R.id.message));
        picture(replay, "replay");
        replay.findViewById(R.id.play).performClick();
        wait(1_500);
        assertEquals("Move 2 of " + moves, text(replay, R.id.count));
        wait(700 * moves);
        assertEquals("Move " + moves + " of " + moves, text(replay, R.id.count));
        assertEquals("Play", text(replay, R.id.play));
        assertTrue(all(open(PlayerActivity.class, null)).contains("Watch"));
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land-xhdpi")
    public void theReplayFitsALyingPhone() throws Exception {
        sample.dig(closed(sample, true));
        ReplayActivity replay = open(ReplayActivity.class,
                ReplayActivity.of(context, sample.code(), sample.moves()));
        replay.findViewById(R.id.next).performClick();
        picture(replay, "replay_wide");
    }

    @Test
    public void aGameWaitsWhileTheScreenIsClosed() {
        ActivityController<GameActivity> first = Robolectric.buildActivity(GameActivity.class,
                GameActivity.friend(context, sample.code())).setup();
        wait(5_000);
        touch(first.get(), sample, closed(sample, true), 900);
        int seconds = Integer.parseInt(text(first.get(), R.id.time).replace("Time ", ""));
        first.pause().stop().destroy();
        wait(60_000);
        Players.forget();
        MainActivity home = open(MainActivity.class, null);
        assertEquals(View.VISIBLE, home.findViewById(R.id.go_on).getVisibility());
        GameActivity again = open(GameActivity.class, new Intent(context, GameActivity.class));
        assertEquals("Time " + seconds, text(again, R.id.time));
        assertEquals("Mines 9", text(again, R.id.mines));
        winBy(again, sample);
        assertNull(Players.get(context).current().saved());
    }

    @Test
    public void itemsAreUsedUp() throws Exception {
        Player player = rich();
        for (Item item : Item.values()) assertTrue(player.buy(item));
        Board board = new Board(Level.HARD, 8);
        board.begin(100);
        GameActivity game = play(board);
        game.use(Item.HINT);
        assertEquals(0, player.count(Item.HINT));
        assertTrue(text(game, R.id.message).contains("surely") || text(game, R.id.message).contains("safe"));
        picture(game, "game");
        game.use(Item.SHIELD);
        assertEquals(View.VISIBLE, game.findViewById(R.id.shield).getVisibility());
        game.onTap(closed(board, true));
        assertEquals("The shield saved you.", text(game, R.id.message));
        game.use(Item.DETECTOR);
        picture(game, "detector");
        wait(2_100);
        game.use(Item.SUPER_HINT);
        assertEquals(0, player.count(Item.SUPER_HINT));
        game.use(Item.SUPER_HINT);
        assertEquals(View.GONE, game.findViewById(R.id.result).getVisibility());
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land-xhdpi")
    public void theBoardTurnsWithThePhone() throws Exception {
        Board board = new Board(Level.HARD, 8);
        board.begin(100);
        GameActivity game = play(board);
        int mine = closed(board, true);
        touch(game, board, mine, 900);
        assertEquals("Mines 44", text(game, R.id.mines));
        BoardView view = game.findViewById(R.id.board);
        assertTrue(view.describe(mine).endsWith("flag"));
        picture(game, "wide");
    }

    @Test
    public void theDailyBoardCountsOnce() {
        GameActivity game = open(GameActivity.class, GameActivity.daily(context));
        winBy(game, Code.daily(LocalDate.now()));
        assertTrue(text(game, R.id.result_title).startsWith("You won"));
        MainActivity home = open(MainActivity.class, null);
        assertFalse(home.findViewById(R.id.daily).isEnabled());
        assertEquals("Won 1 day in a row", text(home, R.id.daily_about));
    }

    @Test
    public void theShopTakesPoints() throws Exception {
        Player player = rich();
        int before = player.points();
        ShopActivity shop = open(ShopActivity.class, null);
        picture(shop, "shop");
        shop.findViewById(R.id.buy).performClick();
        assertEquals(before - 2000, player.points());
        assertTrue(all(shop).contains("You have 1"));
    }

    @Test
    public void otherPlayersHaveTheirOwnRecords() throws Exception {
        Players players = Players.get(context);
        rich();
        players.current().name = "Noa";
        players.add("Omer");
        assertEquals(0, players.current().points());
        PlayerActivity screen = open(PlayerActivity.class, null);
        assertTrue(all(screen).contains("Noa"));
        players.choose(players.all().get(0));
        picture(open(PlayerActivity.class, null), "player");
        Players.forget();
        assertEquals("Noa", Players.get(context).current().name);
        RecordsActivity records = open(RecordsActivity.class, null);
        assertTrue(all(records).contains("Noa\n212 s"));
        picture(records, "records");
    }

    @Test
    public void rulesAndSettingsOpen() throws Exception {
        picture(open(RulesActivity.class, null), "rules");
        SettingsActivity settings = open(SettingsActivity.class, null);
        assertTrue(all(settings).contains("Uri Bashkin"));
        picture(settings, "settings");
    }

    @Test
    public void theReminderComesAtSeven() {
        ZonedDateTime morning = ZonedDateTime.parse("2027-01-01T08:00+02:00[Asia/Jerusalem]");
        assertEquals("2027-01-01T19:00+02:00[Asia/Jerusalem]", Reminder.next(morning).toString());
        assertEquals("2027-01-02T19:00+02:00[Asia/Jerusalem]", Reminder.next(morning.withHour(19)).toString());
        Options.REMINDER.set(context, true);
        Reminder.plan(context);
        android.app.AlarmManager alarms = context.getSystemService(android.app.AlarmManager.class);
        assertNotNull(Shadows.shadowOf(alarms).peekNextScheduledAlarm());
        Options.REMINDER.set(context, false);
        Reminder.plan(context);
        assertNull(Shadows.shadowOf(alarms).peekNextScheduledAlarm());
    }
}
