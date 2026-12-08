package game.ui;

import game.puzzle.Inventory;

/**
 * "In use": sits beside the slot of the item that is selected. Nothing shows when nothing is selected,
 * or when the selected item has been scrolled out of the five visible slots.
 * INHERITANCE: extends Tag. ENCAPSULATION: it keeps no state of its own; it only asks the bag.
 * DSA: the bag's scroll window: the selected item's index minus the first visible index is its slot (valid when 0..VISIBLE-1).
 */
public final class InUseTag extends Tag {
    /** The visible slot (0 - 4) of the selected item, or -1. */
    private static int slot(Inventory inv) {
        int s = inv.selectedIndex() - inv.scroll();
        return inv.selected() != null && s >= 0 && s < Inventory.VISIBLE ? s : -1;
    }
    @Override public String text(Inventory inv) { return slot(inv) >= 0 ? "In use" : null; }
    @Override public int centerY(Inventory inv) { return InventoryPanel.slotCenter(Math.max(0, slot(inv))).y; }
}
