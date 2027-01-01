package io.github.luppole.minesweeper;

/** Things from the shop that help in a game. */
enum Item {
    HINT(2000, R.string.hint, R.string.hint_about),
    SUPER_HINT(5000, R.string.super_hint, R.string.super_hint_about),
    DETECTOR(4000, R.string.detector, R.string.detector_about),
    SHIELD(7000, R.string.shield, R.string.shield_about);

    final int price;
    final int name;
    final int about;

    Item(int price, int name, int about) {
        this.price = price;
        this.name = name;
        this.about = about;
    }
}
