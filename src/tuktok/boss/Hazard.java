package tuktok.boss;

import java.awt.Graphics2D;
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
}
