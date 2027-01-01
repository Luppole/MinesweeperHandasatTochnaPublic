package io.github.luppole.minesweeper;

import android.os.Bundle;
import android.widget.LinearLayout;

import io.github.luppole.minesweeper.databinding.ItemShopBinding;

public final class ShopActivity extends Screen {
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        list = showList(R.string.shop);
        fill();
    }

    private void fill() {
        list.removeAllViews();
        add(list, R.style.Words, getString(R.string.shop_points, number(player().points()))).setTextSize(20);
        for (Item item : Item.values()) {
            ItemShopBinding row = ItemShopBinding.inflate(getLayoutInflater(), list, true);
            row.name.setText(item.name);
            row.about.setText(item.about);
            row.owned.setText(getString(R.string.shop_owned, player().count(item)));
            row.buy.setText(getString(R.string.shop_price, number(item.price)));
            boolean enough = player().points() >= item.price;
            row.buy.setEnabled(enough);
            row.buy.setAlpha(enough ? 1 : 0.6f);
            row.buy.setOnClickListener(view -> {
                if (player().buy(item)) players.save();
                fill();
            });
        }
        add(list, R.style.Words_Soft, getString(R.string.shop_note));
    }
}
