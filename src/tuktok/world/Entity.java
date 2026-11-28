package tuktok.world;

import tuktok.model.GameState;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** Abstract base of everything placed in a Room. Position/size are encapsulated behind accessors. */
public abstract class Entity {
    protected double x, y, w, h;
    protected boolean solid;
    protected boolean hidden;
    public boolean removed;
    protected int layer;                       // -1 = ground decoration, 0 = normal

    protected Entity(double x, double y, double w, double h) { this.x = x; this.y = y; this.w = w; this.h = h; }

    public double x() { return x; }
    public double y() { return y; }
    public double w() { return w; }
    public double h() { return h; }
    public double cx() { return x + w / 2; }
    public double cy() { return y + h / 2; }
    public void setPos(double x, double y) { this.x = x; this.y = y; }
    public int layer() { return layer; }
    public boolean isHidden() { return hidden; }

    public Rectangle2D.Double bounds() { return new Rectangle2D.Double(x, y, w, h); }
    /** The part of the entity that blocks movement. */
    public Rectangle2D.Double solidBox() { return bounds(); }
    /** Area in which the player may interact with this entity. */
    public Rectangle2D.Double touchBox() { return bounds(); }
    public boolean blocks() { return solid && !hidden && !removed; }
    /** True for things the ghost-like Trauma can drift through (locked doors). */
    public boolean ghostPass() { return false; }
    public double sortKey() { return y + h; }

    /** Called every frame before update so entities can react to story flags. */
    public void refresh(GameState s) {}
    public void update(double dt, Room room) {}
    public abstract void render(Graphics2D g);
}
