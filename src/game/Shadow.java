package game;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * INHERITANCE: the Shadow is an Entity, like the Player (the same 10x10 box, the same kind of sprite sheet).
 * It is the MC's own shadow with red eyes, and it chases him (story/Chase).
 * DSA: it finds its way with Room.findPath (breadth-first search over the floor), searched again every REPLAN ticks.
 * It is a little slower than the player: 3 steps of 2 px out of every 4 ticks (1.5 px a tick, the player does 2).
 */
public class Shadow extends Entity {
    private static final BufferedImage SHEET = load("res/endgame/shadow.png");   // same layout as res/player/mc.png
    private static final int FW = 16, FH = 32, FRAMES_PER_POSE = 8;
    private static final int REPLAN = 24;                    // ticks between two path searches (0.4 s)
    private Direction facing = Direction.SOUTH;
    private List<int[]> path = new ArrayList<>();
    private int ticks, walkFrames;
    private double rise = 1;                                 // 0 = still under the floor .. 1 = standing

    public Shadow() {
        super(0, 0, 10, 10);
    }

    /** Puts the shadow at (x, y), standing still, facing down. */
    public void place(int x, int y) {
        setPosition(x, y);
        path = new ArrayList<>();
        ticks = 0; walkFrames = 0;
        facing = Direction.SOUTH;
    }

    /** How far it has risen out of the floor: 0 = not at all, 1 = standing. */
    public void setRise(double r) { rise = Math.max(0, Math.min(1, r)); }

    public int feetY() { return getY() + 10; }

    /** One tick of chasing the player through this room. */
    public void chase(Player target, Room room) {
        ticks++;
        if (ticks % REPLAN == 1) path = room.findPath(getX(), getY(), target.getX(), target.getY());
        if (ticks % 4 == 0 || path.isEmpty()) return;
        int[] next = path.remove(0);
        if (room.isBlocked(new Rectangle(next[0], next[1], 10, 10))) { path.clear(); return; }   // something fell in the way: wait for the next search
        turn(next[0] - getX(), next[1] - getY());
        setPosition(next[0], next[1]);
        walkFrames++;
    }

    /** Straight at (x, y), through anything, `speed` px a tick (the lunge at the start of the chase). */
    public void lunge(int x, int y, int speed) {
        int dx = Math.max(-speed, Math.min(speed, x - getX()));
        int dy = Math.max(-speed, Math.min(speed, y - getY()));
        turn(dx, dy);
        setPosition(getX() + dx, getY() + dy);
        walkFrames++;
    }

    /** True when it has the player (the boxes overlap, with a little mercy at the edges). */
    public boolean touches(Player p) {
        Rectangle a = getBounds();
        a.grow(-2, -2);
        return a.intersects(p.getBounds());
    }

    private void turn(int dx, int dy) {
        if (Math.abs(dx) >= Math.abs(dy) && dx != 0) facing = dx > 0 ? Direction.EAST : Direction.WEST;
        else if (dy != 0) facing = dy > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    @Override
    public void draw(Graphics2D g) {
        if (SHEET == null || rise <= 0) return;
        Rectangle b = getBounds();
        int row = facing == Direction.SOUTH ? 0 : facing == Direction.WEST ? 1 : facing == Direction.EAST ? 2 : 3;
        int col = walkFrames == 0 ? 0 : (walkFrames / FRAMES_PER_POSE) % 4;
        int dx = b.x + b.width / 2 - FW / 2, feet = b.y + b.height + 1;
        int shown = (int) Math.round(FH * rise);            // rising: the top of the sprite comes up out of the floor first
        g.drawImage(SHEET, dx, feet - shown, dx + FW, feet, col * FW, row * FH, col * FW + FW, row * FH + shown, null);
    }

    private static BufferedImage load(String file) {
        try { return ImageIO.read(new File(file)); } catch (Exception e) { return null; }
    }
}
