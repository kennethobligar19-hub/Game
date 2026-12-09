package game.ui.fx;

import game.world.Direction;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * A shadow smothering something: a dark mass with a pair of mismatched red eyes that sometimes blink. It is made of the shadow's own
 * colours (res/images/endgame/shadow.png) and, like every other effect, has no soft edges: each pixel is either drawn or not.
 *  - door(): crawls out of the wall over a doorway, with tendrils that creep a few pixels onto the floor (ShadowDoor).
 *  - over(): a wobbling, squarish blob (a superellipse, so it fills the corners) over a spot, like the kitchen table (the water puzzle's shadow, see Session.drawWorldOverlay).
 * DSA: ordered dithering with the shared Fx.BAYER matrix. The coverage of a pixel (how deep into the mass it is) is compared with its
 * Bayer threshold, so the mass breaks up pixel by pixel at its edge, and `fade` < 1 makes it dissolve the same way.
 * ENCAPSULATION: no state at all; the caller passes the time in, so the drawing is a pure function of it.
 */
public final class ShadowVeil {
    /** How long a shadow takes to dissolve once it is driven off (ms). */
    public static final long DISSOLVE_MS = 1600;
    private static final int CREEP = 4;                 // px a door's shadow spreads past the doorway onto the floor
    private static final int PAD = 5;                   // px it spreads above and below the doorway
    private static final Color CORE = new Color(10, 8, 16), EDGE = new Color(30, 22, 44);
    private static final Color EYE = new Color(220, 24, 36), EYE_DIM = new Color(86, 10, 22);

    private ShadowVeil() {}

    /** How much of a shadow is left: 1 while it holds, falling to 0 over DISSOLVE_MS after `freedAt` (-1 = never freed, so it holds). */
    public static double fade(long freedAt, long now) {
        return freedAt < 0 ? 1 : Math.max(0, 1 - (now - freedAt) / (double) DISSOLVE_MS);
    }

    /** The shadow over a doorway (`door` on `side`) at time `t` seconds; fade 1 = whole, 0 = gone. */
    public static void door(Graphics2D g, Rectangle door, Direction side, double t, double fade) {
        boolean west = side == Direction.WEST;
        int depth = door.width + CREEP, top = door.y - PAD, bottom = door.y + door.height + PAD;
        for (int y = top; y < bottom; y++) {
            double sway = (Math.sin(y * 0.9 + t * 1.7) + Math.sin(y * 0.37 - t * 1.1)) / 4 + 0.5;   // 0..1: how far this row's tendril reaches
            double reach = depth * (0.55 + 0.45 * sway);
            double ends = Math.min(1, Math.min(y - top, bottom - 1 - y) / (double) PAD);            // thin out above and below the doorway
            for (int u = 0; u < depth; u++) {                                                       // u = pixels in from the room's edge
                dot(g, west ? door.x + u : door.x + door.width - 1 - u, y, Math.min(1, Math.max(0, (reach - u) / 5 + 0.2)) * ends * fade);
            }
        }
        if (fade > 0.5 && blink(t, door.y)) {                                                       // one eye a little higher than the other
            int mid = door.y + door.height / 2;
            eye(g, west ? door.x + 2 : door.x + door.width - 4, mid - 2);
            eye(g, west ? door.x + door.width - 1 : door.x - 1, mid + 2);
        }
    }

    /** A wobbling blob of shadow over `area` (a table, say) at time `t` seconds; fade 1 = whole, 0 = gone. */
    public static void over(Graphics2D g, Rectangle area, double t, double fade) {
        double cx = area.x + area.width / 2.0, cy = area.y + area.height / 2.0;
        for (int y = area.y; y < area.y + area.height; y++) {
            for (int x = area.x; x < area.x + area.width; x++) {
                double dx = (x + 0.5 - cx) / (area.width / 2.0), dy = (y + 0.5 - cy) / (area.height / 2.0);
                double wobble = 0.12 * Math.sin(Math.atan2(dy, dx) * 5 + t * 1.6) + 0.07 * Math.sin(y * 0.8 - t * 2.1);
                dot(g, x, y, Math.min(1, Math.max(0, (1 - Math.pow(Math.pow(Math.abs(dx), 4) + Math.pow(Math.abs(dy), 4), 0.25) + wobble) * 3.2)) * fade);
            }
        }
        if (fade > 0.5 && blink(t, area.x)) {
            eye(g, (int) cx - 9, (int) cy - 2);
            eye(g, (int) cx + 5, (int) cy);
        }
    }

    /** One pixel of the mass: drawn only when its coverage beats its Bayer threshold; dark in the middle, lighter at the edge. */
    private static void dot(Graphics2D g, int x, int y, double cover) {
        if (cover <= (Fx.BAYER[y & 3][x & 3] + 0.5) / 16) return;
        g.setColor(cover > 0.75 ? CORE : EDGE);
        g.fillRect(x, y, 1, 1);
    }

    /** The eyes are open most of the time and shut for a moment now and then. */
    private static boolean blink(double t, int phase) { return (int) (t * 1.3 + phase * 0.07) % 7 != 0; }

    /** One eye: two bright pixels over two dim ones, with its top left corner at (x, y). */
    private static void eye(Graphics2D g, int x, int y) {
        g.setColor(EYE);     g.fillRect(x, y, 2, 1);
        g.setColor(EYE_DIM); g.fillRect(x, y + 1, 2, 1);
    }
}
