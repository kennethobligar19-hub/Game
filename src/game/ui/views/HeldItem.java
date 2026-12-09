package game.ui.views;

import game.puzzle.Item;

/** The thing being dragged out of the bag onto a puzzle page, and where the mouse is (in the page's coordinates). */
final class HeldItem {
    Item item;
    double x = -99, y = -99;

    void hold(Item it, double mx, double my) { item = it; x = mx; y = my; }
    void release() { item = null; }
    boolean any() { return item != null; }
}
