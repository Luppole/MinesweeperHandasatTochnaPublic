package io.github.luppole.minesweeper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Everything about one player: points, items, records and past games. */
final class Player {
    private static final int GAMES_KEPT = 100;
    /** Only the last games can be watched again, to keep the saved file small. */
    static final int REPLAYS_KEPT = 20;

    enum Kind { NORMAL, DAILY, FRIEND }

    /** Results on one level. The best time is 0 before the first record. */
    static final class Tally {
        int played;
        int won;
        int best;
        long seconds;
    }

    /** The moves are null when the game can't be watched again. */
    record Game(Level level, Kind kind, boolean won, int seconds, long at, String code, String moves) {
        Game withoutMoves() {
            return new Game(level, kind, won, seconds, at, code, null);
        }
    }

    /** A game that is still going. */
    record Saved(Board board, Kind kind, int seconds, boolean helped) {
    }

    /** What a finished game brought. */
    record Result(int points, boolean record, List<Achievement> achievements) {
    }

    String name;
    private int points;
    private final Map<Item, Integer> items = new EnumMap<>(Item.class);
    private final Map<Level, Tally> tallies = new EnumMap<>(Level.class);
    private final List<Game> games = new ArrayList<>();
    private int streak;
    private int longestStreak;
    private LocalDate lastDaily;
    private int dailyStreak;
    private int friendWins;
    private int bought;
    private Saved saved;

    Player(String name) {
        this.name = name;
        for (Level level : Level.values()) tallies.put(level, new Tally());
    }

    /** Games with items count, but they don't set records. Each daily board counts once. */
    Result finish(Board board, Kind kind, int seconds, boolean helped, long at, LocalDate today) {
        List<Achievement> before = Achievement.reached(this);
        boolean won = board.state() == Board.State.WON;
        saved = null;
        games.add(0, new Game(board.level, kind, won, seconds, at, board.code(), board.moves()));
        if (games.size() > REPLAYS_KEPT) games.set(REPLAYS_KEPT, games.get(REPLAYS_KEPT).withoutMoves());
        if (games.size() > GAMES_KEPT) games.remove(games.size() - 1);

        int earned = 0;
        boolean record = false;
        if (kind == Kind.FRIEND) {
            // The same code can be played again and again, so it brings no points or records.
            if (won) friendWins++;
        } else {
            Tally tally = tallies.get(board.level);
            tally.played++;
            tally.seconds += seconds;
            streak = won ? streak + 1 : 0;
            longestStreak = Math.max(longestStreak, streak);
            if (won) {
                tally.won++;
                earned = board.level.points(seconds);
                points += earned;
                record = !helped && (tally.best == 0 || seconds < tally.best);
                if (record) tally.best = Math.max(1, seconds);
            }
        }
        if (kind == Kind.DAILY) {
            if (won) dailyStreak = today.minusDays(1).equals(lastDaily) ? dailyStreak + 1 : 1;
            else dailyStreak = 0;
            lastDaily = today;
        }
        List<Achievement> reached = Achievement.reached(this);
        reached.removeAll(before);
        return new Result(earned, record, reached);
    }

    boolean playedDaily(LocalDate today) {
        return today.equals(lastDaily);
    }

    int dailyStreak(LocalDate today) {
        boolean goesOn = lastDaily != null && !lastDaily.isBefore(today.minusDays(1));
        return goesOn ? dailyStreak : 0;
    }

    boolean buy(Item item) {
        if (points < item.price) return false;
        points -= item.price;
        bought++;
        items.merge(item, 1, Integer::sum);
        return true;
    }

    boolean use(Item item) {
        if (count(item) == 0) return false;
        items.merge(item, -1, Integer::sum);
        return true;
    }

    int count(Item item) {
        return items.getOrDefault(item, 0);
    }

    int points() {
        return points;
    }

    Tally tally(Level level) {
        return tallies.get(level);
    }

    int played() {
        return tallies.values().stream().mapToInt(t -> t.played).sum();
    }

    int won() {
        return tallies.values().stream().mapToInt(t -> t.won).sum();
    }

    int streak() {
        return streak;
    }

    int longestStreak() {
        return longestStreak;
    }

    int friendWins() {
        return friendWins;
    }

    int bought() {
        return bought;
    }

    List<Game> games() {
        return games;
    }

    Saved saved() {
        return saved;
    }

    void save(Saved game) {
        saved = game;
    }

    JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject().put("name", name).put("points", points)
                .put("streak", streak).put("longestStreak", longestStreak)
                .put("dailyStreak", dailyStreak).put("friendWins", friendWins).put("bought", bought);
        if (lastDaily != null) json.put("lastDaily", lastDaily.toString());
        JSONObject bag = new JSONObject();
        for (Item item : Item.values()) bag.put(item.name(), count(item));
        json.put("items", bag);
        JSONObject levels = new JSONObject();
        for (Level level : Level.values()) {
            Tally tally = tally(level);
            levels.put(level.name(), new JSONObject().put("played", tally.played).put("won", tally.won)
                    .put("best", tally.best).put("seconds", tally.seconds));
        }
        json.put("levels", levels);
        JSONArray past = new JSONArray();
        for (Game game : games) {
            past.put(new JSONObject().put("level", game.level.name()).put("kind", game.kind.name())
                    .put("won", game.won).put("seconds", game.seconds).put("at", game.at).put("code", game.code)
                    .putOpt("moves", game.moves));
        }
        json.put("games", past);
        if (saved != null) {
            json.put("saved", new JSONObject().put("code", saved.board.code()).put("marks", saved.board.marks())
                    .putOpt("moves", saved.board.moves())
                    .put("shield", saved.board.hasShield()).put("kind", saved.kind.name())
                    .put("seconds", saved.seconds).put("helped", saved.helped));
        }
        return json;
    }

    static Player fromJson(JSONObject json) throws JSONException {
        Player player = new Player(json.getString("name"));
        player.points = json.getInt("points");
        player.streak = json.getInt("streak");
        player.longestStreak = json.getInt("longestStreak");
        player.dailyStreak = json.getInt("dailyStreak");
        player.friendWins = json.getInt("friendWins");
        player.bought = json.getInt("bought");
        if (json.has("lastDaily")) player.lastDaily = LocalDate.parse(json.getString("lastDaily"));
        for (Item item : Item.values()) player.items.put(item, json.getJSONObject("items").optInt(item.name()));
        for (Level level : Level.values()) {
            JSONObject from = json.getJSONObject("levels").getJSONObject(level.name());
            Tally tally = player.tally(level);
            tally.played = from.getInt("played");
            tally.won = from.getInt("won");
            tally.best = from.getInt("best");
            tally.seconds = from.getLong("seconds");
        }
        JSONArray past = json.getJSONArray("games");
        for (int i = 0; i < past.length(); i++) {
            JSONObject game = past.getJSONObject(i);
            player.games.add(new Game(Level.valueOf(game.getString("level")), Kind.valueOf(game.getString("kind")),
                    game.getBoolean("won"), game.getInt("seconds"), game.getLong("at"), game.getString("code"),
                    game.optString("moves", null)));
        }
        JSONObject game = json.optJSONObject("saved");
        if (game != null) {
            Board board = Board.restore(game.getString("code"), game.getString("marks"), game.getBoolean("shield"),
                    game.optString("moves", null));
            if (board != null) {
                player.saved = new Saved(board, Kind.valueOf(game.getString("kind")), game.getInt("seconds"),
                        game.getBoolean("helped"));
            }
        }
        return player;
    }
}
