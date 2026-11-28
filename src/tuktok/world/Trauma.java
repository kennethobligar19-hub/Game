package tuktok.world;

import tuktok.ds.Pathfinder;
import tuktok.gfx.Assets;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The antagonist. A drifting shadow that tracks the player with A* pathfinding. */
public class Trauma extends Actor {
    private final BufferedImage[] frames = Assets.trauma();
    private final Random rnd = new Random();
    private List<int[]> path = new ArrayList<>();
    private double repath;
    public double speed = 60, alpha = 1, scale = 1, stun, boost = 1;   // boost > 1 while the player stands still

    public Trauma(double x, double y) { super(x, y, null); w = 10; h = 6; }

    public void reset(double nx, double ny, double stunSeconds) { x = nx; y = ny; stun = stunSeconds; path.clear(); repath = 0; }
    public double distanceTo(Entity e) { return Math.hypot(e.cx() - cx(), e.cy() - cy()); }
    /** The tiles of the A* path it is following right now (read-only; for the F3 debug overlay). */
    public List<int[]> path() { return java.util.Collections.unmodifiableList(path); }

    /** Pursue the target: A* over the room's ghost grid, falling back to a straight line when adjacent. */
    public void chase(Entity target, Room room, double dt) {
        animT += dt;
        if (stun > 0) { stun -= dt; return; }
        repath -= dt;
        int sx = (int) (cx() / Room.T), sy = (int) (cy() / Room.T), gx = (int) (target.cx() / Room.T), gy = (int) (target.cy() / Room.T);
        if (repath <= 0) {
            path = Pathfinder.aStar(room.walkGrid(true), sx, sy, gx, gy);
            repath = 0.3;
        }
        double tx, ty;
        if (!path.isEmpty()) {
            int[] n = path.get(0);
            tx = n[0] * Room.T + 8; ty = n[1] * Room.T + 8;
        } else { tx = target.cx(); ty = target.cy(); }
        double dx = tx - cx(), dy = ty - cy(), d = Math.hypot(dx, dy), step = speed * boost * dt;
        if (d <= step) { x += dx; y += dy; if (!path.isEmpty()) path.remove(0); }
        else { x += dx / d * step; y += dy / d * step; }
        dir = Math.abs(dx) > Math.abs(dy) ? (dx < 0 ? 1 : 2) : (dy < 0 ? 3 : 0);
    }
    public void drift(double dt) { animT += dt; }

    @Override public void render(Graphics2D g) {
        if (alpha <= 0.02) return;
        BufferedImage f = frames[(int) (animT * 7) % frames.length];
        double bob = Math.sin(animT * 2.2) * 1.5;
        int dw = (int) (f.getWidth() * scale), dh = (int) (f.getHeight() * scale);
        int dx = (int) Math.round(cx() - dw / 2.0), dy = (int) Math.round(y + h - dh + bob);
        java.awt.Composite old = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, alpha * (0.85 + rnd.nextDouble() * 0.15)))));
        g.drawImage(f, dx, dy, dw, dh, null);
        g.setComposite(old);
        if (rnd.nextInt(30) == 0) { g.setColor(new Color(255, 90, 168, 120)); g.fillRect(dx + rnd.nextInt(dw), dy + rnd.nextInt(dh), 4 + rnd.nextInt(8), 1); }
    }
}
