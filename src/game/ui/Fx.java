package game.ui;

import java.awt.*;

/** Small drawing helpers. */
public final class Fx {
    private Fx() {}
    public static final Font SMALL = new Font(Font.MONOSPACED, Font.BOLD, 8);
    public static final Color GOLD = Pal.c(0xf0d890), PALE = Pal.c(0xe8e0f0);

    public static double width(Graphics2D g, String s) { return g.getFontMetrics().getStringBounds(s, g).getWidth(); }
    public static void text(Graphics2D g, String s, double x, double y, Color c) {
        g.setColor(new Color(0, 0, 0, 170)); g.drawString(s, (float) x + 0.8f, (float) y + 0.8f);
        g.setColor(c); g.drawString(s, (float) x, (float) y);
    }
    public static void textC(Graphics2D g, String s, double cx, double y, Color c) { text(g, s, cx - width(g, s) / 2, y, c); }
    public static double clamp(double v, double lo, double hi) { return v < lo ? lo : (v > hi ? hi : v); }
}
