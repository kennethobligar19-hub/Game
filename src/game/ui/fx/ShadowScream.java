package game.ui.fx;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * A shadow driven off does not fade: it SCREAMS and is gone. Its eyes snap wide, a red maw tears open in the mass, the mass
 * stretches and convulses (its rows shudder sideways), rings of the scream spread out over the floor, and then the mass is blown
 * up and away, thinning pixel by pixel, until nothing is left. Used by ShadowVeil for the kitchen table and the two shadowed doors.
 * Like every other effect it has no soft edges: each pixel is either drawn or not.
 * DSA: INVERSE MAPPING. Every pixel of the picture asks the mass "what is at the place I came from?" (undoing the stretch, the
 * shudder and the lift), so the stretched mass has no holes. Ordered dithering with Fx.BAYER thins it out at the end and fades the rings.
 * COMPOSITION: it HAS a Spec (where the mass is, what it looks like, where its eyes and mouth are) given by the caller.
 * ENCAPSULATION: no state at all; the drawing is a pure function of the progress `p` (0..1) and the time `t`, so nothing is left half-drawn.
 */
public final class ShadowScream {
    /** How long the whole scream takes (ms): the eyes snapping open, the scream, and the mass blowing away. */
    public static final long MS = 2600;
    private static final Color CORE = new Color(10, 8, 16), EDGE = new Color(30, 22, 44);
    private static final Color EYE = new Color(220, 24, 36), EYE_DIM = new Color(86, 10, 22);
    private static final double OPEN_BY = 0.2;         // by this progress the mouth is wide open
    private static final double BLOW_FROM = 0.7;       // from this progress the mass is blown away
    private static final int RINGS = 3, RING_GAP = 14, RING_FROM = 8, RING_SPAN = 42;   // px: the rings of the scream and how far they spread

    private ShadowScream() {}

    /** How thick the mass is (0..1) at a pixel: what ShadowVeil draws while the shadow holds. */
    public interface Cover { double at(int x, int y); }

    /**
     * One shadow's scream. `box` holds the mass; it stretches away from (anchorX, anchorY) by `stretchX` / `stretchY` (a fraction of its size)
     * at the height of the scream. `eyes` are the top left corners of the red eyes and (mouthX, mouthY) the middle of the mouth, which
     * is `mouthW` x `mouthH` px when wide open.
     */
    static final class Spec {
        final Rectangle box;
        final Cover cover;
        final int anchorX, anchorY, mouthX, mouthY, mouthW, mouthH;
        final double stretchX, stretchY;
        final int[][] eyes;

        Spec(Rectangle box, Cover cover, int anchorX, int anchorY, double stretchX, double stretchY, int[][] eyes, int mouthX, int mouthY, int mouthW, int mouthH) {
            this.box = box; this.cover = cover; this.anchorX = anchorX; this.anchorY = anchorY; this.stretchX = stretchX; this.stretchY = stretchY;
            this.eyes = eyes; this.mouthX = mouthX; this.mouthY = mouthY; this.mouthW = mouthW; this.mouthH = mouthH;
        }
    }

    /** Draws the scream `s` at progress `p` (0 = whole, 1 = gone) and time `t` seconds. */
    public static void draw(Graphics2D g, Spec s, double p, double t) {
        if (p >= 1) return;
        double loud = Math.min(1, p / OPEN_BY);                                  // 0..1: how far into the scream
        double blow = Math.max(0, (p - BLOW_FROM) / (1 - BLOW_FROM));            // 0..1: how far blown away
        double kx = 1 + s.stretchX * loud, ky = 1 + s.stretchY * loud;
        double shudder = 2.8 * loud * (1 - blow);                                // px the rows shake sideways
        int growX = (int) (s.box.width * s.stretchX) + 6, growY = (int) (s.box.height * s.stretchY) + 12;
        Rectangle area = new Rectangle(s.box.x - growX, s.box.y - growY, s.box.width + 2 * growX, s.box.height + 2 * growY);
        double open = loud * (1 - Math.max(0, (blow - 0.6) / 0.4)) * (0.82 + 0.18 * Math.sin(t * 34));   // the jaw judders, and shuts as the mass goes
        for (int y = area.y; y < area.y + area.height; y++) {
            int shake = (int) Math.round(Math.sin(y * 1.7 + t * 41) * shudder);
            for (int x = area.x; x < area.x + area.width; x++) {
                if (maw(g, s, x, y, open)) continue;
                int sx = (int) Math.floor(s.anchorX + (x - shake - s.anchorX) / kx);
                int sy = (int) Math.floor(s.anchorY + (y - s.anchorY) / ky + blow * 12);   // blown away: it lifts as it thins
                double c = s.cover.at(sx, sy) * (1 - blow);
                if (c <= (Fx.BAYER[y & 3][x & 3] + 0.5) / 16) continue;
                g.setColor(c > 0.75 ? CORE : EDGE);
                g.fillRect(x, y, 1, 1);
            }
        }
        if (blow < 0.6) for (int[] e : s.eyes) wideEye(g, s, e, kx, ky, shudder, t);
        rings(g, s, p, loud * (1 - blow));
    }

    /** The mouth: a ragged oval, black at the rim and red inside, with a brighter glow deep down. Returns true if (x, y) is in it. */
    private static boolean maw(Graphics2D g, Spec s, int x, int y, double open) {
        if (open <= 0.05) return false;
        double dx = (x + 0.5 - s.mouthX) / (s.mouthW / 2.0 * open), dy = (y + 0.5 - s.mouthY) / (s.mouthH / 2.0 * open);
        double ragged = 0.12 * Math.sin(Math.atan2(dy, dx) * 7 + y * 0.9);          // teeth-like edge
        double d = Math.hypot(dx, dy) + ragged;
        if (d >= 1) return false;
        g.setColor(d > 0.8 ? CORE : d < 0.45 && (Fx.BAYER[y & 3][x & 3] < 6) ? EYE : EYE_DIM);
        g.fillRect(x, y, 1, 1);
        return true;
    }

    /** An eye wide open in the scream: it moves with the stretched mass and shudders with it; two bright rows over a dim one. */
    private static void wideEye(Graphics2D g, Spec s, int[] e, double kx, double ky, double shudder, double t) {
        if ((int) (t * 24) % 5 == 0) return;                                        // a flicker
        int x = (int) Math.round(s.anchorX + (e[0] - s.anchorX) * kx + Math.sin(e[1] * 1.7 + t * 41) * shudder);
        int y = (int) Math.round(s.anchorY + (e[1] - s.anchorY) * ky);
        g.setColor(EYE);     g.fillRect(x, y - 1, 3, 2);
        g.setColor(EYE_DIM); g.fillRect(x, y + 1, 3, 1);
    }

    /** Rings of the scream spreading from the mouth, broken arcs that thin out as they go. `strength` 0..1 is how loud it is now. */
    private static void rings(Graphics2D g, Spec s, double p, double strength) {
        if (strength <= 0) return;
        int reach = RING_FROM + RING_SPAN + 1;
        for (int k = 0; k < RINGS; k++) {
            double r = RING_FROM + (p * 70 + k * RING_GAP) % RING_SPAN;
            double cover = strength * (1.15 - (r - RING_FROM) / RING_SPAN);
            for (int y = s.mouthY - reach; y <= s.mouthY + reach; y++) {
                for (int x = s.mouthX - reach; x <= s.mouthX + reach; x++) {
                    if (Math.abs(Math.hypot(x - s.mouthX, y - s.mouthY) - r) > 1.0) continue;
                    int arc = (int) Math.floor((Math.atan2(y - s.mouthY, x - s.mouthX) + Math.PI) * 5);   // which arc of the ring: some are missing
                    if (hash(arc, k) < 0.2 || cover <= (Fx.BAYER[y & 3][x & 3] + 0.5) / 16) continue;
                    g.setColor(cover > 0.6 ? CORE : EDGE);
                    g.fillRect(x, y, 1, 1);
                }
            }
        }
    }

    /** A fixed pseudo-random number 0..1 for two ints: the same every frame, so the same arcs are missing every frame. */
    private static double hash(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xffff) / 65536.0;
    }
}
