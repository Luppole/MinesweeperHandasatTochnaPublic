package io.github.luppole.minesweeper;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.NumberFormat;

import io.github.luppole.minesweeper.databinding.ActivityListBinding;
import io.github.luppole.minesweeper.databinding.ItemRowBinding;

/** What every screen shares: the music, the space for the system bars and the current player. */
abstract class Screen extends AppCompatActivity {
    Players players;

    @Override
    protected void onCreate(Bundle state) {
        SystemBarStyle bars = SystemBarStyle.dark(0);
        EdgeToEdge.enable(this, bars, bars);
        super.onCreate(state);
        players = Players.get(this);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Music.enter(this);
    }

    @Override
    protected void onStop() {
        super.onStop();
        Music.leave();
    }

    Player player() {
        return players.current();
    }

    void show(View root) {
        setContentView(root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets space = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(space.left, space.top, space.right, space.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /** A screen with a title, a way back and a list below. */
    LinearLayout showList(int title) {
        ActivityListBinding screen = ActivityListBinding.inflate(getLayoutInflater());
        screen.header.title.setText(title);
        screen.header.back.setOnClickListener(view -> finish());
        show(screen.getRoot());
        return screen.list;
    }

    TextView add(LinearLayout list, int style, CharSequence text) {
        TextView view = new TextView(this, null, 0, style);
        view.setText(text);
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        if (style == R.style.Words_Heading) place.topMargin = pixels(28);
        else if (style != R.style.Words) place.topMargin = pixels(8);
        list.addView(view, place);
        return view;
    }

    View addRow(LinearLayout list, CharSequence name, CharSequence about, CharSequence value) {
        ItemRowBinding row = ItemRowBinding.inflate(LayoutInflater.from(this), list, true);
        row.name.setText(name);
        row.about.setText(about);
        row.about.setVisibility(about == null ? View.GONE : View.VISIBLE);
        row.value.setText(value);
        return row.getRoot();
    }

    int pixels(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    static String number(int value) {
        return NumberFormat.getIntegerInstance().format(value);
    }

    String name(Level level) {
        return getString(switch (level) {
            case EASY -> R.string.easy;
            case MEDIUM -> R.string.medium;
            case HARD -> R.string.hard;
        });
    }
}
