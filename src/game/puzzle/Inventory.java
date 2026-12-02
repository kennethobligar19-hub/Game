package game.puzzle;

import java.util.ArrayList;
import java.util.List;

/**
 * What the player carries, plus which item is currently selected and a few notes.
 * Items are only ever used when the player has selected them first (see Interactions); nothing here uses an item.
 */
public final class Inventory {
    /** The bag holds 10 things; the tab shows 5 at a time and scrolls (wheel, the arrows, or the bar on the edge). */
    public static final int CAPACITY = 10, VISIBLE = 5;
    private final List<Item> items = new ArrayList<>();
    private final List<String> notes = new ArrayList<>();
    private int selected = -1;
    private Item readRequest;
    private int scroll;

    public List<Item> items() { return items; }
    public List<String> notes() { return notes; }
    public boolean has(String id) { for (Item i : items) if (i.id.equals(id)) return true; return false; }
    public boolean full() { return items.size() >= CAPACITY; }
    /** Adds an item to the first free slot and scrolls the tab to it. Returns false when the bag is full (nothing is added). */
    public boolean add(Item it) {
        if (has(it.id)) return true;
        if (full()) return false;
        items.add(it); ensureVisible(items.size() - 1);
        return true;
    }
    /** Scrolls just far enough that slot `index` is on screen. */
    public void ensureVisible(int index) {
        if (index < scroll) scroll = index; else if (index >= scroll + VISIBLE) scroll = index - VISIBLE + 1;
        clampScroll();
    }
    public void addNote(String n) { if (!notes.contains(n)) notes.add(n); }

    /** The selected item, or null when nothing is selected. */
    public Item selected() { return selected >= 0 && selected < items.size() ? items.get(selected) : null; }
    public int selectedIndex() { return selected; }
    /** Selects the item at this index; selecting the already selected item deselects it. */
    public void select(int index) {
        if (index < 0 || index >= items.size()) return;
        if (items.get(index).readable) { readRequest = items.get(index); return; }      // clicking a paper reads it; it is never "selected"
        selected = selected == index ? -1 : index;
    }
    public void deselect() { selected = -1; }
    /** The readable item whose slot was clicked since the last call, or null. */
    public Item takeReadRequest() { Item r = readRequest; readRequest = null; return r; }
    /** Removes an item (for example a key that has been used). */
    public void remove(String id) {
        for (int i = 0; i < items.size(); i++) if (items.get(i).id.equals(id)) {
            items.remove(i);
            if (selected == i) selected = -1; else if (selected > i) selected--;
            clampScroll();
            return;
        }
    }
    /** Swaps an item for another in the same slot, keeping its position (and selection). */
    public void replace(String oldId, Item neu) {
        for (int i = 0; i < items.size(); i++) if (items.get(i).id.equals(oldId)) { items.set(i, neu); return; }
    }

    /** First visible slot index when the panel is scrolled. */
    public int scroll() { return scroll; }
    public void scrollBy(int d) { scroll += d; clampScroll(); }
    private void clampScroll() { scroll = Math.max(0, Math.min(scroll, CAPACITY - VISIBLE)); }
}
