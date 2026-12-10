package game.story.art;

import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * The night Tatay died, what is drawn on the floor (in room coordinates, under the people): the front door of the living room
 * standing open onto the dark, the blood spreading where someone fell, the gun left beside them, and in the child's bedroom the
 * light from the hall with a shadow falling across it.
 * ABSTRACTION: a Cutscene asks for an open door, or for the blood so far; only this class knows their shapes.
 * DSA: the pool is an ellipse tested pixel by pixel, its edge made ragged by an ordered dither (the 4x4 Bayer matrix, Fx.BAYER).
 */
public final class NightArt {
    private NightArt() { }

    private static final Color BLOOD = new Color(0x592f2f), BLOOD_WET = new Color(0x6b3a37);   // the palette's reds

    /** The front door, open: the night outside. */
    public static void doorway(Graphics2D g) {
        g.setColor(Figures.DARK);
        g.fillRect(144, 182, 32, 10);
    }

    /** The pool under someone lying at (x, y) (their feet), spread `spread` of the way, 0..1. */
    public static void blood(Graphics2D g, int x, int y, double spread) {
        double cx = x + 8, cy = y + 9, rx = 5 + 21 * spread, ry = 2 + 7 * spread;
        for (int py = (int) (cy - ry) - 1; py <= cy + ry + 1; py++) {
            for (int px = (int) (cx - rx) - 1; px <= cx + rx + 1; px++) {
                double d = Math.hypot((px - cx) / rx, (py - cy) / ry);
                if (d > 1) continue;
                if (d > 0.8 && 16 * (1 - d) / 0.2 <= Fx.BAYER[py & 3][px & 3]) continue;   // a ragged edge
                g.setColor(d < 0.55 || (d > 0.8 && py < cy) ? BLOOD_WET : BLOOD);        // wet in the middle and along the top edge
                g.fillRect(px, py, 1, 1);
            }
        }
    }

    /** A pistol seen from the side, barrel to the left: O its outline, H the light along the top, G the metal. */
    private static final String[] GUN = {
        "OOOOOOOOOOO",
        "OHHHHHHHHHO",
        "OGGGGGGGGGO",
        "OOOOOOOGGGO",
        "....O.OGGGO",
        "....OOOGGGO",
        "......OOOOO"};

    /** A gun lying on the floor, its top left corner at (x, y). */
    public static void gun(Graphics2D g, int x, int y) {
        for (int row = 0; row < GUN.length; row++) {
            for (int col = 0; col < GUN[row].length(); col++) {
                char c = GUN[row].charAt(col);
                if (c == '.') continue;
                g.setColor(c == 'O' ? Pal.DARK : c == 'H' ? Pal.LIGHT : Pal.MID);
                g.fillRect(x + col, y + row, 1, 1);
            }
        }
    }

    /** Something small and wrapped, never shown for what it is: its top left corner at (x, y), `shown` of its height, 0..1. */
    public static void bundle(Graphics2D g, int x, int y, double shown) {
        int h = (int) Math.round(5 * shown);
        if (h <= 0) return;
        g.setColor(Pal.DARK);
        g.fillRect(x, y, 7, h);
        if (h <= 2) return;
        g.setColor(Pal.GOLD);
        g.fillRect(x + 1, y + 1, 5, h - 2);
        g.setColor(Pal.MID);
        g.fillRect(x + 3, y + 1, 1, h - 2);                                // the string round it
    }

    /** The bedroom's door is in its east wall: x 184, from y 96 to 128. */
    private static final int DOOR_X = 184, DOOR_TOP = 98, DOOR_BOTTOM = 126, REACH = 78;
    private static final Color HALL_LIGHT = new Color(0xe0c48a);           // a warm lamp, the palette's gold lifted

    /**
     * The hall light spilling in from the bedroom door, and someone's long shadow stretching across it toward the child: `fall`
     * of the way in, 0..1. The light is a wedge widening away from the door; the shadow is a body and a head laid along the floor.
     */
    public static void doorShadow(Graphics2D g, double fall) {
        double f = Math.max(0, Math.min(1, fall));
        int reach = (int) Math.round(REACH * Math.min(1, f * 1.6));         // the light comes first, then the shadow follows it in
        for (int dx = 0; dx < reach; dx++) {                                 // the wedge: one column at a time, wider and fainter away from the door
            double u = dx / (double) REACH;
            int half = (int) Math.round((DOOR_BOTTOM - DOOR_TOP) / 2.0 + u * 22), mid = (DOOR_TOP + DOOR_BOTTOM) / 2 + (int) Math.round(u * 6);
            int alpha = (int) (150 * (1 - u) * (1 - u) + 20 * (1 - u));
            for (int y = mid - half; y <= mid + half; y++) {
                int edge = Math.min(y - (mid - half), mid + half - y);
                if (edge < 3 && edge * 5 <= Fx.BAYER[y & 3][dx & 3]) continue;   // a soft, dithered edge
                g.setColor(new Color(HALL_LIGHT.getRed(), HALL_LIGHT.getGreen(), HALL_LIGHT.getBlue(), alpha));
                g.fillRect(DOOR_X - 1 - dx, y, 1, 1);
            }
        }
        double s = Math.max(0, (f - 0.25) / 0.75);                            // the shadow: someone standing in the hall
        if (s <= 0) return;
        int len = (int) Math.round(REACH * 0.85 * s), mid = (DOOR_TOP + DOOR_BOTTOM) / 2 + 2;
        g.setColor(new Color(Figures.DARK.getRed(), Figures.DARK.getGreen(), Figures.DARK.getBlue(), 225));
        for (int dx = 0; dx < len; dx++) {
            double u = dx / (double) Math.max(1, len);
            int half = u < 0.18 ? 2 : u < 0.74 ? 4 + (int) Math.round(u * 2) : u < 0.8 ? 2 : u > 0.95 ? 2 : 3;   // legs, body, neck, head
            g.fillRect(DOOR_X - 1 - dx, mid - half + (int) Math.round(u * 3), 1, half * 2);
        }
    }
}
