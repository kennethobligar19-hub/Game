package game.ui;

import game.puzzle.Inventory;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * A small label that sits beside the inventory tab, in the play area ("In use", "Notes updated").
 * ABSTRACTION: a tag says WHAT it shows (text) and WHERE (centerY); this class decides HOW it is drawn (one box, one look).
 * POLYMORPHISM: draw() calls the two abstract methods, so every kind of tag draws through the same call.
 * INHERITANCE: InUseTag and NotesTag extend it.
 */
public abstract class Tag {
    private static final Color BOX = new Color(0x0b, 0x07, 0x10, 200);
    private static final int GAP = 3, PAD = 5, HEIGHT = 12;

    /** The words, or null while the tag is not showing. */
    public abstract String text(Inventory inv);
    /** The middle of the tag, in screen pixels, down the tab. */
    public abstract int centerY(Inventory inv);

    /** Draws the tag against the left edge of the tab: a dark box with a gold edge on the side that points at the tab. */
    public final void draw(Graphics2D g, Inventory inv) {
        String t = text(inv);
        if (t == null) return;
        int w = (int) Math.ceil(Fx.width(g, t)) + 2 * PAD + 2, x = InventoryPanel.X - GAP - w, y = centerY(inv) - HEIGHT / 2;
        g.setColor(BOX); g.fillRect(x, y, w, HEIGHT);
        g.setColor(Pal.GOLD); g.fillRect(x + w - 2, y, 2, HEIGHT);
        Fx.text(g, t, x + PAD, y + 9, Fx.PALE);
    }
}
