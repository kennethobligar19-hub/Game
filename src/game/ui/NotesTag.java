package game.ui;

import game.puzzle.Inventory;

/**
 * "Notes updated": sits beside the notebook from the moment a new objective goes into it until the notebook is opened.
 * INHERITANCE: extends Tag. ENCAPSULATION: the unread flag is private; callers use mark() and clear().
 * DSA: one boolean flag (set by an event, cleared by the reader), the same idea as a dirty bit.
 */
public final class NotesTag extends Tag {
    private boolean unread;
    public void mark() { unread = true; }
    public void clear() { unread = false; }
    @Override public String text(Inventory inv) { return unread ? "Notes updated" : null; }
    @Override public int centerY(Inventory inv) { return InventoryPanel.BOOK_CENTER_Y; }
}
