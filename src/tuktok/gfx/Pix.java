package tuktok.gfx;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Tiny pixel-art canvas: chainable rect/pixel calls with 0xRRGGBB colours. */
public final class Pix {
    public final BufferedImage img;
    public final Graphics2D g;

    public Pix(int w, int h) { img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); g = img.createGraphics(); }
    public Pix r(int x, int y, int w, int h, int rgb) { g.setColor(new Color(rgb)); g.fillRect(x, y, w, h); return this; }
    public Pix a(int x, int y, int w, int h, int rgb, int alpha) {
        g.setColor(new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, alpha)); g.fillRect(x, y, w, h); return this;
    }
    public Pix p(int x, int y, int rgb) { return r(x, y, 1, 1, rgb); }
    public Pix box(int x, int y, int w, int h, int rgb) { g.setColor(new Color(rgb)); g.drawRect(x, y, w - 1, h - 1); return this; }
    public Pix line(int x1, int y1, int x2, int y2, int rgb) { g.setColor(new Color(rgb)); g.drawLine(x1, y1, x2, y2); return this; }
    public BufferedImage done() { g.dispose(); return img; }
}
