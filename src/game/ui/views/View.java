package game.ui.views;

import game.ui.Input;

import game.puzzle.Item;

import java.awt.Graphics2D;

/** A full-screen puzzle or clue drawn over the play area (the water puzzle, the safe, the peg board, the radio, the painting, the mirror). */
public interface View {
    void update(double dt, Input in);
    void render(Graphics2D g);
    boolean done();
    /** True when the screen uses the number keys itself, so they must not pick inventory slots. */
    default boolean usesNumberKeys() { return false; }

    /** True when the screen takes things dragged out of the bag (the bathroom mirror). The bag then lets the player drag a slot. */
    default boolean takesBagDrops() { return false; }
    /** A thing from the bag was let go over this screen at (x, y), in this screen's own coordinates. Only called when takesBagDrops(). */
    default void bagDrop(Item it, double x, double y) {}
    /** Every frame: the thing being dragged out of the bag (null when none) and where the mouse is, in this screen's coordinates. */
    default void bagHold(Item it, double x, double y) {}
}
