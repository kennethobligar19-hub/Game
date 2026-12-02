package game.puzzle;

/**
 * Something the player can carry. `icon` is a 12x12 sprite key. A readable item (a paper) is not selected when its slot is
 * clicked: clicking it opens it to read instead.
 */
public final class Item {
    public final String id, name, icon;
    public final boolean readable;
    public Item(String id, String name, String icon) { this(id, name, icon, false); }
    public Item(String id, String name, String icon, boolean readable) { this.id = id; this.name = name; this.icon = icon; this.readable = readable; }
}
