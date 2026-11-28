package tuktok.world;

import tuktok.gfx.CharacterFactory;
import tuktok.gfx.SpriteSet;

import java.awt.Color;
import java.awt.Graphics2D;

/** A character with a facing direction, a walk cycle and tile-aware movement. */
public abstract class Actor extends Entity {
    protected int dir;                 // 0 down, 1 left, 2 right, 3 up
    protected double animT;
    protected boolean moving;
    /** Hidden inside a closet: not drawn and not moving. */
    public boolean concealed;
    protected SpriteSet sprites;

    protected Actor(double x, double y, SpriteSet sprites) { super(x, y, 8, 6); this.sprites = sprites; }

    public int dir() { return dir; }
    public void setSprites(SpriteSet s) { sprites = s; }
    public void face(int d) { dir = d; }
    public void teleport(double nx, double ny) { x = nx; y = ny; }
    /** Feet-box position for the centre of a tile. */
    public void placeOnTile(int tx, int ty) { x = tx * Room.T + 4; y = ty * Room.T + 8; }

    /** Axis-separated movement so actors slide along walls. */
    protected void move(double dx, double dy, Room r) {
        if (dx != 0 && !r.blocked(x + dx, y, w, h, this)) x += dx;
        if (dy != 0 && !r.blocked(x, y + dy, w, h, this)) y += dy;
    }
    @Override public void render(Graphics2D g) {
        if (concealed) return;
        g.setColor(new Color(0, 0, 0, 70));
        g.fillOval((int) Math.round(x - 1), (int) Math.round(y + h - 3), 10, 4);
        int f = moving ? tuktok.gfx.SpriteSet.WALK_CYCLE[(int) (animT * 9) % 4] : 0;
        java.awt.image.BufferedImage im = sprites.get(dir, f);
        g.drawImage(im, (int) Math.round(x - 4), (int) Math.round(y + h - (im.getHeight() - 1)), null);
    }
}
