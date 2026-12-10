package game.ui.fx;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * A small pool of light around the MC while the room around it goes dark (the chase: the dark closes in each round).
 * ENCAPSULATION: the cache of masks is private; Chase only calls draw().
 * DSA: a HashMap caches one mask picture per radius, so it is built once and then only stamped (radius -> picture).
 */
public final class Lantern {
    private static final int FEATHER = 28;                 // how wide the soft edge is (in 5 bands, so it stays pixel art)
    private static final int BANDS = 5;
    private static final int DARK_RGB = 0x07040c;
    private static final Map<Integer, BufferedImage> MASKS = new HashMap<>();

    private Lantern() { }

    /** Darkens the whole room (width x height, in room coordinates) except a pool of light of `radius` around (cx, cy). `alpha` is the darkness far away (0 - 255). */
    public static void draw(Graphics2D g, int cx, int cy, int radius, int alpha, int width, int height) {
        int key = radius * 1000 + alpha;
        BufferedImage mask = MASKS.get(key);
        if (mask == null) { mask = makeMask(radius, alpha); MASKS.put(key, mask); }
        int half = mask.getWidth() / 2;
        int x0 = cx - half, y0 = cy - half, x1 = x0 + mask.getWidth(), y1 = y0 + mask.getHeight();
        g.drawImage(mask, x0, y0, null);
        g.setColor(new Color((alpha << 24) | DARK_RGB, true));
        if (y0 > 0) g.fillRect(0, 0, width, Math.min(height, y0));
        if (y1 < height) g.fillRect(0, Math.max(0, y1), width, height - Math.max(0, y1));
        int top = Math.max(0, y0), bottom = Math.min(height, y1);
        if (x0 > 0) g.fillRect(0, top, Math.min(width, x0), bottom - top);
        if (x1 < width) g.fillRect(Math.max(0, x1), top, width - Math.max(0, x1), bottom - top);
    }

    /** Clear inside the radius, then BANDS steps of growing darkness over FEATHER px, then `alpha`. */
    private static BufferedImage makeMask(int radius, int alpha) {
        int size = (radius + FEATHER) * 2;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        int c = size / 2;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double d = Math.hypot(x - c, y - c);
                if (d < radius) continue;
                int band = d >= radius + FEATHER ? BANDS + 1 : (int) ((d - radius) / FEATHER * BANDS) + 1;
                img.setRGB(x, y, ((alpha * band / (BANDS + 1)) << 24) | DARK_RGB);
            }
        }
        return img;
    }
}
