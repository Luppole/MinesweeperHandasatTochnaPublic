package io.github.luppole.minesweeper;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/** The people who play on this phone. Everything is kept on the phone. */
final class Players {
    private static Players loaded;

    private final SharedPreferences file;
    private final List<Player> all = new ArrayList<>();
    private int current;

    private Players(Context context) {
        file = context.getSharedPreferences("players", Context.MODE_PRIVATE);
        try {
            JSONArray saved = new JSONArray(file.getString("all", "[]"));
            for (int i = 0; i < saved.length(); i++) all.add(Player.fromJson(saved.getJSONObject(i)));
        } catch (JSONException | IllegalArgumentException | java.time.DateTimeException e) {
            Log.e("Players", "The saved players can't be read", e);
        }
        if (all.isEmpty()) all.add(new Player(context.getString(R.string.first_player)));
        current = Math.min(file.getInt("current", 0), all.size() - 1);
    }

    static Players get(Context context) {
        if (loaded == null) loaded = new Players(context.getApplicationContext());
        return loaded;
    }

    /** Reads the file again the next time. */
    static void forget() {
        loaded = null;
    }

    Player current() {
        return all.get(current);
    }

    List<Player> all() {
        return all;
    }

    void choose(Player player) {
        current = all.indexOf(player);
        save();
    }

    void add(String name) {
        Player player = new Player(name);
        all.add(player);
        choose(player);
    }

    /** The last player stays, because somebody has to play. */
    void remove(Player player) {
        if (all.size() == 1) return;
        Player now = current();
        all.remove(player);
        current = Math.max(0, all.indexOf(now));
        save();
    }

    void save() {
        JSONArray saved = new JSONArray();
        try {
            for (Player player : all) saved.put(player.toJson());
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        file.edit().putString("all", saved.toString()).putInt("current", current).apply();
    }
}
