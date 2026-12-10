package game.ui.fx;

import game.world.Direction;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * A shadow smothering something: a dark mass with a pair of mismatched red eyes that sometimes blink. It is made of the shadow's own
 * colours (res/images/endgame/shadow.png) and, like every other effect, has no soft edges: each pixel is either drawn or not.
 *  - door(): crawls out of the wall over a doorway, with tendrils that creep a few pixels onto the floor (ShadowDoor). Driven off, it screams and is gone.
 *  - over(): a wobbling, squarish blob (a superellipse, so it fills the corners) over a spot, like the kitchen table (the water puzzle's shadow, see Session.drawWorldOverlay). Driven off, it screams too.
 * The scream itself (the wide eyes, the red maw, the shudder, the rings, the mass blowing away) is ShadowScream; this class says
 * what the mass looks like and where its eyes and mouth are.
 * DSA: ordered dithering with the shared Fx.BAYER matrix. The coverage of a pixel (how deep into the mass it is) is compared with its
 * Bayer threshold, so the mass breaks up pixel by pixel at its edge.
 * COMPOSITION: it hands ShadowScream a Spec (the mass as a Cover, and the places of its eyes and mouth).
 * POLYMORPHISM: a doorway's mass and a table's mass are two Covers; the drawing only asks how thick it is at a pixel.
 * ENCAPSULATION: no state at all; the caller passes the time in, so the drawing is a pure function of it (and of the progress of the scream).
 */
public final class ShadowVeil {
    private static final int CREEP = 4;                 // px a door's shadow spreads past the doorway onto the floor
    private static final int PAD = 5;                   // px it spreads above and below the doorway
    private static final Color CORE = new Color(10, 8, 16), EDGE = new Color(30, 22, 44);
    private static final Color EYE = new Color(220, 24, 36), EYE_DIM = new Color(86, 10, 22);

    private ShadowVeil() {}

    /** How far through its scream a shadow is: 0 while it holds (`freedAt` = -1), rising to 1 (gone) over ShadowScream.MS after it was driven off. */
    public static double progress(long freedAt, long now) {
        return freedAt < 0 ? 0 : Math.min(1, (now - freedAt) / (double) ShadowScream.MS);
    }

    /** The mass over a doorway (`door` on `side`) at time `t` seconds: tendrils that reach out of the wall and creep a few pixels onto the floor. */
    private static final class DoorCover implements ShadowScream.Cover {
        private final Rectangle door;
        private final boolean west;
        private final double t;

        DoorCover(Rectangle door, Direction side, double t) { this.door = door; this.west = side == Direction.WEST; this.t = t; }

        @Override public double at(int x, int y) {
            int depth = door.width + CREEP, top = door.y - PAD, bottom = door.y + door.height + PAD;
            int u = west ? x - door.x : door.x + door.width - 1 - x;                                // u = pixels in from the room's edge
            if (y < top || y >= bottom || u < 0 || u >= depth) return 0;
            double sway = (Math.sin(y * 0.9 + t * 1.7) + Math.sin(y * 0.37 - t * 1.1)) / 4 + 0.5;   // 0..1: how far this row's tendril reaches
            double reach = depth * (0.55 + 0.45 * sway);
            double ends = Math.min(1, Math.min(y - top, bottom - 1 - y) / (double) PAD);            // thin out above and below the doorway
            return Math.min(1, Math.max(0, (reach - u) / 5 + 0.2)) * ends;
        }
    }

    /** The mass over `area` (a table, say) at time `t` seconds: a wobbling, squarish blob. */
    private static final class BlobCover implements ShadowScream.Cover {
        private final Rectangle area;
        private final double t;

        BlobCover(Rectangle area, double t) { this.area = area; this.t = t; }

        @Override public double at(int x, int y) {
            if (!area.contains(x, y)) return 0;
            double cx = area.x + area.width / 2.0, cy = area.y + area.height / 2.0;
            double dx = (x + 0.5 - cx) / (area.width / 2.0), dy = (y + 0.5 - cy) / (area.height / 2.0);
            double wobble = 0.12 * Math.sin(Math.atan2(dy, dx) * 5 + t * 1.6) + 0.07 * Math.sin(y * 0.8 - t * 2.1);
            return Math.min(1, Math.max(0, (1 - Math.pow(Math.pow(Math.abs(dx), 4) + Math.pow(Math.abs(dy), 4), 0.25) + wobble) * 3.2));
        }
    }

    /** The shadow over a doorway (`door` on `side`) at time `t` seconds. `p` is its progress (see progress): 0 holds it whole, then it lunges out of the wall, screams and is gone. */
    public static void door(Graphics2D g, Rectangle door, Direction side, double t, double p) {
        boolean west = side == Direction.WEST;
        int top = door.y - PAD, bottom = door.y + door.height + PAD, mid = door.y + door.height / 2;
        int[][] eyes = {{west ? door.x + 2 : door.x + door.width - 4, mid - 2}, {west ? door.x + door.width - 1 : door.x - 1, mid + 2}};   // one a little higher than the other
        Rectangle box = new Rectangle(west ? door.x : door.x - CREEP, top, door.width + CREEP, bottom - top);
        ShadowScream.Cover cover = new DoorCover(door, side, t);
        if (p <= 0) {
            paint(g, box, cover);
            if (blink(t, door.y)) for (int[] e : eyes) eye(g, e[0], e[1]);
            return;
        }
        int wall = west ? door.x : door.x + door.width;                                             // the mass is held to the wall and stretches out from it into the room
        int mouthX = west ? door.x + 9 : door.x + door.width - 9;
        ShadowScream.draw(g, new ShadowScream.Spec(box, cover, wall, mid, west ? 1.2 : -1.2, 0.4, eyes, mouthX, mid + 3, 11, 22), p, t);
    }

    /** A wobbling blob of shadow over `area` (a table, say) at time `t` seconds; `p` is its progress (see progress): 0 holds it whole, then it screams and is gone. */
    public static void over(Graphics2D g, Rectangle area, double t, double p) {
        double cx = area.x + area.width / 2.0, cy = area.y + area.height / 2.0;
        ShadowScream.Cover cover = new BlobCover(area, t);
        int[][] eyes = {{(int) cx - 9, (int) cy - 2}, {(int) cx + 5, (int) cy}};
        if (p <= 0) {
            paint(g, area, cover);
            if (blink(t, area.x)) for (int[] e : eyes) eye(g, e[0], e[1]);
            return;
        }
        ShadowScream.draw(g, new ShadowScream.Spec(area, cover, (int) cx, (int) cy, 0.15, 0.55, eyes, (int) cx - 1, (int) cy + 6, 28, 26), p, t);
    }

    /** The whole mass, as it holds. */
    private static void paint(Graphics2D g, Rectangle box, ShadowScream.Cover cover) {
        for (int y = box.y; y < box.y + box.height; y++) for (int x = box.x; x < box.x + box.width; x++) dot(g, x, y, cover.at(x, y));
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
