package io.github.luppole.minesweeper;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;

public final class RulesActivity extends Screen {
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        list = showList(R.string.rules);
        rule(R.string.rules_goal_title, R.string.rules_goal);
        rule(R.string.rules_numbers_title, R.string.rules_numbers, R.drawable.open_0, R.drawable.open_1, R.drawable.hidden);
        rule(R.string.rules_flags_title, R.string.rules_flags, R.drawable.open_0, R.drawable.open_1, R.drawable.flag);
        rule(R.string.rules_rest_title, R.string.rules_rest);
        rule(R.string.rules_guess_title, R.string.rules_guess);
        rule(R.string.rules_points_title, R.string.rules_points);
    }

    private void rule(int title, int text, int... tiles) {
        add(list, R.style.Words_Heading, getString(title));
        add(list, R.style.Words_Soft, getString(text));
        if (tiles.length == 0) return;
        LinearLayout row = new LinearLayout(this);
        row.setPadding(0, pixels(12), 0, 0);
        for (int tile : tiles) {
            ImageView picture = new ImageView(this);
            picture.setImageResource(tile);
            row.addView(picture, pixels(48), pixels(48));
        }
        list.addView(row);
    }
}
