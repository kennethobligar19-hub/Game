package game.puzzle;

/**
 * Something the player can carry. `icon` is a 12x12 sprite key. A readable item (a paper) is not selected when its slot is
 * clicked: clicking it opens it to read instead.
 * `desc` says what it is and what it is for (shown when the mouse is over its slot, or just after it is selected); `clue` is a
 * short riddle about where to go next, given once when it first comes into the bag (null: none). STORY: both are placeholders.
 * ENCAPSULATION: every field is final; a fragment gets its number through named(), never by changing an item.
 */
public final class Item {
    public final String id, name, icon, desc, clue;
    public final boolean readable;
    public Item(String id, String name, String icon) { this(id, name, icon, false, "", null); }
    public Item(String id, String name, String icon, boolean readable, String desc, String clue) {
        this.id = id; this.name = name; this.icon = icon; this.readable = readable; this.desc = desc; this.clue = clue;
    }
    /** The same thing under another name (a memory fragment is named by its number: "Memory fragment 2 of 4"). */
    public Item named(String newName) { return new Item(id, newName, icon, readable, desc, clue); }
}
