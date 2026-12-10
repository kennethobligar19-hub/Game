package game.story.chase;

import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * The small pixel drawings of the chase that need no state: the glow round a shard, the frame round the way on, the shard mark in the HUD.
 * ABSTRACTION: Chase says "a halo here, at this time"; how it is dithered is known only here.
 * DSA: the halo compares, per pixel, a level from the distance to the middle with the 4x4 Bayer matrix (ui/fx/Fx.BAYER).
 */
final class ChaseArt {
    private static final int HALO = 11;                       // px: how far the faint glow around a shard reaches
    private static final double HALO_STRENGTH = 0.55;         // how thick the glow is at its middle (0 - 1): faint

    private ChaseArt() { }

    /**
     * A faint glow around a shard: single warm pixels in an ordered dither, thick near the middle and thinning out to
     * HALO px, breathing slowly. No transparency, so it stays inside the palette.
     */
    static void halo(Graphics2D g, int cx, int cy, double time) {
        double breath = 0.75 + 0.25 * Math.sin(time * 2.2);
        g.setColor(Pal.GOLD);
        for (int dy = -HALO; dy <= HALO; dy++)
            for (int dx = -HALO; dx <= HALO; dx++) {
                double d = Math.hypot(dx, dy);
                if (d > HALO || d < 3) continue;
                double level = (1 - d / HALO) * HALO_STRENGTH * breath;
                int x = cx + dx, y = cy + dy;
                if (Fx.BAYER[Math.floorMod(y, 4)][Math.floorMod(x, 4)] < level * 16) g.fillRect(x, y, 1, 1);
            }
    }

    /** A pulsing frame around a door: the way on. A 2 px frame, and a light checker over the door half of the time. */
    static void glow(Graphics2D g, Rectangle r, double clock) {
        boolean bright = ((int) (clock * 3)) % 2 == 0;
        g.setColor(Pal.LIGHT);
        g.fillRect(r.x - 2, r.y - 2, r.width + 4, 2);                  // top
        g.fillRect(r.x - 2, r.y + r.height, r.width + 4, 2);           // bottom
        g.fillRect(r.x - 2, r.y, 2, r.height);                         // left
        g.fillRect(r.x + r.width, r.y, 2, r.height);                   // right
        int k = bright ? 2 : 4;
        for (int y = r.y; y < r.y + r.height; y++)
            for (int x = r.x; x < r.x + r.width; x++) if ((x + y) % k == 0 && y % 2 == 0) g.fillRect(x, y, 1, 1);
    }

    /** A 5x7 shard mark: filled once found. */
    static void diamond(Graphics2D g, int x, int y, boolean full) {
        int[] half = {0, 1, 2, 2, 2, 1, 0};
        for (int j = 0; j < half.length; j++) {
            for (int i = -half[j]; i <= half[j]; i++) {
                boolean edge = Math.abs(i) == half[j] || j == 0 || j == half.length - 1;
                if (!edge && !full) continue;
                g.setColor(edge ? Pal.DARK : Pal.LIGHT);
                g.fillRect(x + 2 + i, y + j, 1, 1);
            }
        }
    }
}
