package tuktok.world;

import tuktok.gfx.Assets;
import tuktok.model.GameState;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.*;

/** A tile grid plus its entities. Owns collision queries, the ghost walk-grid for A*, and crumbling floors. */
public class Room {
    public static final int T = 16;
    public final String id, name;
    public final int w, h;
    private final char[][] tiles;
    private final String floorKey;
    private final List<Entity> ents = new ArrayList<>();
    private final List<double[]> crumble = new ArrayList<>();   // {tx, ty, secondsLeft}
    private double darkness = 0.3, baseDarkness = 0.3;
    /** Once the flag is set the room is lit differently (a solved room looks cared for again). */
    private static final class LightRule {
        final String flag; final double darkness;
        LightRule(String flag, double darkness) { this.flag = flag; this.darkness = darkness; }
    }
    private final List<LightRule> lightRules = new ArrayList<>();
    private java.util.function.Consumer<Context> enterAction;
    private boolean present;
    private String wallFace = "wall_face";
    private double wrapEndPx = -1, wrapShiftPx;

    public Room(String id, String name, int w, int h, String floorKey) {
        this.id = id; this.name = name; this.w = w; this.h = h; this.floorKey = floorKey;
        tiles = new char[h][w];
        for (char[] row : tiles) Arrays.fill(row, '#');
    }

    // ---- building ---------------------------------------------------------------------------
    public Room carve(int x1, int y1, int x2, int y2, char c) {
        for (int y = y1; y <= y2; y++) for (int x = x1; x <= x2; x++) tiles[y][x] = c;
        return this;
    }
    public Room darkness(double d) { darkness = d; baseDarkness = d; return this; }
    /** When the story flag is set, the room's darkness becomes d (the last matching rule wins). */
    public Room lightWhen(String flag, double d) { lightRules.add(new LightRule(flag, d)); return this; }
    /** Something that happens each time the player walks into this room. */
    public Room onEnter(java.util.function.Consumer<Context> action) { enterAction = action; return this; }
    public void entered(Context ctx) { if (enterAction != null) enterAction.accept(ctx); }
    /** Marks this as the present-day, abandoned house (as opposed to the remembered one). */
    public Room present() { present = true; wallFace = "wall_old"; return this; }
    public boolean isPresent() { return present; }
    public double darkness() { return darkness; }
    public Room loop(double endPx, double shiftPx) { wrapEndPx = endPx; wrapShiftPx = shiftPx; return this; }
    public boolean loops() { return wrapEndPx > 0; }
    public double loopEnd() { return wrapEndPx; }
    public double loopShift() { return wrapShiftPx; }
    public Room add(Entity e) { ents.add(e); return this; }
    public void remove(Entity e) { ents.remove(e); }
    public List<Entity> entities() { return ents; }
    public int pxW() { return w * T; }
    public int pxH() { return h * T; }

    // ---- tiles ------------------------------------------------------------------------------
    public char tile(int tx, int ty) { return (tx < 0 || ty < 0 || tx >= w || ty >= h) ? '#' : tiles[ty][tx]; }
    public char tileAtPx(double px, double py) { return tile((int) Math.floor(px / T), (int) Math.floor(py / T)); }
    public void setTile(int tx, int ty, char c) { if (tx >= 0 && ty >= 0 && tx < w && ty < h) tiles[ty][tx] = c; }

    /** Is this rectangle blocked by walls or solid entities (other than `ignore`)? */
    public boolean blocked(double x, double y, double bw, double bh, Entity ignore) {
        int x1 = (int) Math.floor(x / T), x2 = (int) Math.floor((x + bw - 0.001) / T);
        int y1 = (int) Math.floor(y / T), y2 = (int) Math.floor((y + bh - 0.001) / T);
        for (int ty = y1; ty <= y2; ty++) for (int tx = x1; tx <= x2; tx++) if (tile(tx, ty) == '#') return true;
        Rectangle2D.Double r = new Rectangle2D.Double(x, y, bw, bh);
        for (Entity e : ents) if (e != ignore && e.blocks() && e.solidBox().intersects(r)) return true;
        return false;
    }

    /** walk[y][x] for pathfinding. The ghost ignores holes and locked doors; everyone respects furniture. */
    public boolean[][] walkGrid(boolean ghost) {
        boolean[][] g = new boolean[h][w];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { char c = tiles[y][x]; g[y][x] = c != '#' && (ghost || c != 'H'); }
        for (Entity e : ents) {
            if (!e.blocks() || (ghost && e.ghostPass())) continue;
            Rectangle2D.Double b = e.solidBox();
            for (int ty = (int) (b.y / T); ty <= (int) ((b.y + b.height - 0.01) / T); ty++)
                for (int tx = (int) (b.x / T); tx <= (int) ((b.x + b.width - 0.01) / T); tx++)
                    if (tx >= 0 && ty >= 0 && tx < w && ty < h) g[ty][tx] = false;
        }
        return g;
    }

    public Interactive findInteractive(Rectangle2D probe, GameState s) {
        Interactive best = null; double bd = Double.MAX_VALUE;
        for (Entity e : ents) {
            if (!(e instanceof Interactive) || e.removed || e.isHidden()) continue;
            Interactive it = (Interactive) e;
            if (!it.canInteract(s) || !e.touchBox().intersects(probe)) continue;
            double d = Math.hypot(e.cx() - probe.getCenterX(), e.cy() - probe.getCenterY());
            if (d < bd) { bd = d; best = it; }
        }
        return best;
    }

    // ---- crumbling floor ----------------------------------------------------------------------
    public void startCollapse(int x1, int y1, int x2, int y2, double secondsPerRow) {
        for (int y = y1; y <= y2; y++) for (int x = x1; x <= x2; x++)
            if (tiles[y][x] == 'C') crumble.add(new double[]{x, y, (y - y1 + 2) * secondsPerRow});
    }
    public boolean collapsing() { return !crumble.isEmpty(); }
    /** Restores a crumbling corridor (used when the player respawns at a checkpoint). */
    public void resetCollapse(int x1, int y1, int x2, int y2) { crumble.clear(); carve(x1, y1, x2, y2, 'C'); }

    // ---- frame ------------------------------------------------------------------------------
    public void update(double dt, GameState s) {
        darkness = baseDarkness;
        for (LightRule rule : lightRules) if (s.has(rule.flag)) darkness = rule.darkness;
        for (Entity e : new ArrayList<>(ents)) { e.refresh(s); e.update(dt, this); }
        ents.removeIf(e -> e.removed);
        for (Iterator<double[]> it = crumble.iterator(); it.hasNext(); ) {
            double[] c = it.next();
            c[2] -= dt;
            if (c[2] <= 0) { setTile((int) c[0], (int) c[1], 'H'); it.remove(); }
        }
    }

    public void render(Graphics2D g, double camX, double camY, int vw, int vh) {
        int x1 = Math.max(0, (int) (camX / T)), y1 = Math.max(0, (int) (camY / T));
        int x2 = Math.min(w - 1, (int) ((camX + vw) / T)), y2 = Math.min(h - 1, (int) ((camY + vh) / T));
        for (int ty = y1; ty <= y2; ty++) for (int tx = x1; tx <= x2; tx++)
            g.drawImage(Assets.img(tileKey(tx, ty)), tx * T, ty * T, null);
        List<Entity> sorted = new ArrayList<>(ents);
        sorted.sort(Comparator.comparingInt(Entity::layer).thenComparingDouble(Entity::sortKey));
        for (Entity e : sorted) if (!e.isHidden() && !e.removed) e.render(g);
    }
    private String tileKey(int tx, int ty) {
        switch (tiles[ty][tx]) {
            case '#': return tile(tx, ty + 1) == '#' ? "wall_top" : wallFace;
            case ',': return present ? "floor_carpet_old" : "floor_carpet";
            case 'K': return "floor_kitchen";
            case 'C': return "floor_crumble";
            case 'H': return "hole";
            default: return floorKey;
        }
    }
}
