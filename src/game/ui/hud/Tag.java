package game.ui.hud;

import game.ui.fx.Pal;
import game.ui.fx.Fx;

import game.puzzle.Inventory;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * A small label that sits beside the inventory tab, in the play area ("In use", "Notes updated").
 * ABSTRACTION: a tag says WHAT it shows (text) and WHERE (centerY); this class decides HOW it is drawn (one box, one look).
 * POLYMORPHISM: draw() calls the two abstract methods, so every kind of tag draws through the same call.
 * INHERITANCE: InUseTag and NotesTag (below) extend it.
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

    /**
     * "In use": sits beside the slot of the item that is selected. Nothing shows when nothing is selected,
     * or when the selected item has been scrolled out of the five visible slots.
     * ENCAPSULATION: it keeps no state of its own; it only asks the bag.
     * DSA: the bag's scroll window: the selected item's index minus the first visible index is its slot (valid when 0..VISIBLE-1).
     */
    public static final class InUseTag extends Tag {
        /** The visible slot (0 - 4) of the selected item, or -1. */
        private static int slot(Inventory inv) {
            int s = inv.selectedIndex() - inv.scroll();
            return inv.selected() != null && s >= 0 && s < Inventory.VISIBLE ? s : -1;
        }
        @Override public String text(Inventory inv) { return slot(inv) >= 0 ? "In use" : null; }
        @Override public int centerY(Inventory inv) { return InventoryPanel.slotCenter(Math.max(0, slot(inv))).y; }
    }

    /**
     * "Notes updated": sits beside the notebook from the moment a new objective goes into it until the notebook is opened.
     * ENCAPSULATION: the unread flag is private; callers use mark() and clear().
     * DSA: one boolean flag (set by an event, cleared by the reader), the same idea as a dirty bit.
     */
    public static final class NotesTag extends Tag {
        private boolean unread;
        public void mark() { unread = true; }
        public void clear() { unread = false; }
        @Override public String text(Inventory inv) { return unread ? "Notes updated" : null; }
        @Override public int centerY(Inventory inv) { return InventoryPanel.BOOK_CENTER_Y; }
    }
}
