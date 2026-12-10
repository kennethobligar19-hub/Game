package game.world;

import java.awt.Rectangle;

/**
 * Something in a room the player can press E on (a sink, a safe, a mirror ...). It sits on an object that is already
 * drawn in the room art; nothing is drawn for it. `id` is what Interactions.use() switches on.
 * ENCAPSULATION: the area and reach are private; the room asks near() / distanceTo().
 */
public final class Hotspot {
    private final String id, label;
    private final Rectangle area;
    private final int reach;
    private final boolean clickable;
    private Rectangle shadow;                          // the part of the room a shadow covers when this spot is shadowed (the whole table, legs and all)
    private String sprite; private int sx, sy;           // a pickup: the small sprite drawn in the room until it is taken

    public Hotspot(String id, String label, int x, int y, int w, int h) { this(id, label, x, y, w, h, 6, false); }
    public Hotspot(String id, String label, int x, int y, int w, int h, int reach, boolean clickable) {
        this.id = id; this.label = label; this.area = new Rectangle(x, y, w, h); this.reach = reach; this.clickable = clickable;
    }

    /**
     * A PICKUP: an item lying on `area` (a bed, a sofa, a chair ...). `sprite` (res/images/items/) is drawn at (sx, sy) while the item is
     * there. The spot is usable only when the rules say the item is available (Interactions.available), so it can appear later.
     */
    public static Hotspot pickup(String id, String label, int x, int y, int w, int h, String sprite, int sx, int sy) {
        Hotspot hs = new Hotspot(id, label, x, y, w, h); hs.sprite = sprite; hs.sx = sx; hs.sy = sy; return hs;
    }
    /** Tells where a shadow lies when this spot is shadowed (see ui/fx/ShadowVeil.over). Returns the spot for chaining. */
    public Hotspot withShadow(int x, int y, int w, int h) { shadow = new Rectangle(x, y, w, h); return this; }
    /** The area a shadow covers, or null if none was set. */
    public Rectangle getShadow() { return shadow == null ? null : new Rectangle(shadow); }
    public boolean isPickup() { return sprite != null; }
    public String getSprite() { return sprite; }
    public int getSpriteX() { return sx; }
    public int getSpriteY() { return sy; }

    public String getId() { return id; }
    public String getLabel() { return label; }
    public Rectangle getArea() { return new Rectangle(area); }
    public boolean isClickable() { return clickable; }

    /** True when the player's box is touching the object or within `reach` pixels of it. */
    public boolean near(Rectangle player) {
        return new Rectangle(area.x - reach, area.y - reach, area.width + 2 * reach, area.height + 2 * reach).intersects(player);
    }
    public boolean contains(int x, int y) { return area.contains(x, y); }
    public double distanceTo(Rectangle p) { return Math.hypot(area.getCenterX() - p.getCenterX(), area.getCenterY() - p.getCenterY()); }
}
