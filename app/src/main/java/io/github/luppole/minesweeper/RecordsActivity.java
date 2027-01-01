package io.github.luppole.minesweeper;

import android.os.Bundle;
import android.widget.LinearLayout;

import java.util.Comparator;
import java.util.List;

/** The best times of everybody who plays on this phone. */
public final class RecordsActivity extends Screen {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout list = showList(R.string.records);
        for (Level level : Level.values()) {
            add(list, R.style.Words_Heading, name(level));
            List<Player> best = players.all().stream().filter(one -> one.tally(level).best > 0)
                    .sorted(Comparator.comparingInt(one -> one.tally(level).best))
                    .collect(java.util.stream.Collectors.toList());
            if (best.isEmpty()) add(list, R.style.Words_Soft, getString(R.string.records_none));
            for (Player one : best) addRow(list, one.name, null, getString(R.string.seconds, one.tally(level).best));
        }
    }
}
