package game.entity;

import java.awt.Rectangle;

/**
 * ABSTRACTION: a base idea ("something with a position and size") that is never created directly.
 * ENCAPSULATION: x, y, w, h are private. Other classes use getters and setPosition().
 */
public abstract class Entity implements Drawable {
    private int x, y;
    private final int w, h;

    protected Entity(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    public int getX() { return x; }
    public int getY() { return y; }

    protected void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, w, h);
    }
}
