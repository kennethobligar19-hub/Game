package game.story;

import game.ui.fx.Fx;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * The night Tatay died, what is drawn on the floor of the living room (in room coordinates, under the people): the front door
 * standing open onto the dark, and the blood spreading where someone fell.
 * ABSTRACTION: a Cutscene asks for an open door, or for the blood so far; only this class knows their shapes.
 * DSA: the pool is an ellipse tested pixel by pixel, its edge made ragged by an ordered dither (the 4x4 Bayer matrix, Fx.BAYER).
 */
final class NightArt {
    private NightArt() { }

    private static final Color BLOOD = new Color(0x592f2f), BLOOD_WET = new Color(0x6b3a37);   // the palette's reds

    /** The front door, open: the night outside. */
    static void doorway(Graphics2D g) {
        g.setColor(Figures.DARK);
        g.fillRect(144, 182, 32, 10);
    }

    /** The pool under someone lying at (x, y) (their feet), spread `spread` of the way, 0..1. */
    static void blood(Graphics2D g, int x, int y, double spread) {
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
}
