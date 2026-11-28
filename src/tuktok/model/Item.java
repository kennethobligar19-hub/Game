package tuktok.model;

import tuktok.core.Text;

/** Immutable inventory item. Its name and description are in en.properties as item.ID.name and item.ID.desc. */
public final class Item {
    private final String id;
    public Item(String id) { this.id = id; }
    public String id() { return id; }
    public String name() { return Text.get("item." + id + ".name"); }
    public String desc() { return Text.get("item." + id + ".desc"); }
    /** Sprite key of the icon (convention: "i_" + id). */
    public String icon() { return "i_" + id; }
}
