package tuktok.boss;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;

/** A telegraphed attack: a warning phase (harmless, glowing) followed by a short live phase. */
public abstract class Hazard {
    private final double warn, live;
    private double t;

    protected Hazard(double warn, double live) { this.warn = warn; this.live = live; }
    public void update(double dt) { t += dt; }
    public boolean warning() { return t < warn; }
    public boolean live() { return t >= warn && t < warn + live; }
    public boolean done() { return t >= warn + live; }
    protected double warnDur() { return warn; }
    protected double warnProgress() { return Math.min(1, t / warn); }
    protected double time() { return t; }
    /** Geometry only: would this rectangle be inside the attack `off` seconds from now (ignoring whether it is live)? */
    protected abstract boolean geometryHits(Rectangle2D r, double off);
    /** Damaging right now. */
    public final boolean hits(Rectangle2D r) { return live() && geometryHits(r, 0); }
    /** Would the attack damage this rectangle `off` seconds from now? Lets a player (or a test bot) see what is coming. */
    public final boolean hitsAt(Rectangle2D r, double off) {
        double tt = t + off;
        return tt >= warn && tt < warn + live && geometryHits(r, off);
    }
    public abstract void render(Graphics2D g);

    // ---- "Boss attack patterns" (accessibility): shapes and symbols, so no attack depends on colour alone ----
    /** Diagonal stripes over an area: a warning (one direction) or a live attack (both directions, crossed). */
    protected static void stripes(Graphics2D g, Shape area, boolean live) {
        if (!tuktok.core.Settings.attackCues) return;
        Shape old = g.getClip();
        g.clip(area);
        Rectangle b = area.getBounds();
        g.setColor(new Color(255, 255, 255, live ? 170 : 110));
        for (int k = -b.height; k < b.width; k += 5) {
            g.drawLine(b.x + k, b.y + b.height, b.x + k + b.height, b.y);
            if (live) g.drawLine(b.x + k, b.y, b.x + k + b.height, b.y + b.height);
        }
        g.setClip(old);
    }
    /** A "!" in a small dark box: something is about to strike here. */
    protected static void warnMark(Graphics2D g, double x, double y) {
        if (!tuktok.core.Settings.attackCues) return;
        g.setColor(new Color(0, 0, 0, 210)); g.fillRect((int) x - 3, (int) y - 6, 7, 12);
        g.setColor(Color.WHITE); g.fillRect((int) x - 1, (int) y - 4, 2, 5); g.fillRect((int) x - 1, (int) y + 2, 2, 2);
    }
}
