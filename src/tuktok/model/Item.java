package tuktok.model;

/** Immutable inventory item. */
public final class Item {
    private final String id, name, desc;
    public Item(String id, String name, String desc) { this.id = id; this.name = name; this.desc = desc; }
    public String id() { return id; }
    public String name() { return name; }
    public String desc() { return desc; }
    /** Sprite key of the icon (convention: "i_" + id). */
    public String icon() { return "i_" + id; }
}
