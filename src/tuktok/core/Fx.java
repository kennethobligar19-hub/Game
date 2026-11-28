package tuktok.core;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Small drawing helpers shared by every scene. */
public final class Fx {
    private Fx() {}
    public static final Font SMALL = new Font(Font.MONOSPACED, Font.BOLD, 8);
    public static final Font MID = new Font(Font.MONOSPACED, Font.BOLD, 10);
    public static final Font BIG = new Font(Font.MONOSPACED, Font.BOLD, 22);
    public static final Color GOLD = new Color(0xf0d890), PINK = new Color(0xff5aa8), PALE = new Color(0xe8e0f0);

    private static Graphics2D scratch;
    /** An off-screen graphics configured exactly like the game screen, for measuring text outside of rendering. */
    public static synchronized Graphics2D measure() {
        if (scratch == null) {
            scratch = new java.awt.image.BufferedImage(1, 1, java.awt.image.BufferedImage.TYPE_INT_ARGB).createGraphics();
            scratch.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            scratch.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            scratch.setFont(SMALL);
        }
        return scratch;
    }
    public static double width(Graphics2D g, String s) { return g.getFontMetrics().getStringBounds(s, g).getWidth(); }

    public static void text(Graphics2D g, String s, double x, double y, Color c) {
        g.setColor(new Color(0, 0, 0, 170)); g.drawString(s, (float) x + 0.8f, (float) y + 0.8f);
        g.setColor(c); g.drawString(s, (float) x, (float) y);
    }
    public static void textC(Graphics2D g, String s, double cx, double y, Color c) { text(g, s, cx - width(g, s) / 2, y, c); }

    /** Word-wraps text to a pixel width. A newline starts a new paragraph (an empty paragraph gives a blank line). */
    public static List<String> wrap(Graphics2D g, String s, double maxW) {
        List<String> out = new ArrayList<>();
        for (String para : s.split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : para.split(" ")) {
                String t = line.length() == 0 ? word : line + " " + word;
                if (width(g, t) > maxW && line.length() > 0) { out.add(line.toString()); line = new StringBuilder(word); }
                else line = new StringBuilder(t);
            }
            out.add(line.toString());
        }
        return out;
    }
    public static void panel(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(12, 8, 20, 228)); g.fillRect(x, y, w, h);
        g.setColor(new Color(200, 170, 220)); g.drawRect(x, y, w - 1, h - 1);
        g.setColor(new Color(90, 60, 110)); g.drawRect(x + 1, y + 1, w - 3, h - 3);
    }
    /** Darkness with a soft pool of light around (cx,cy). */
    public static void light(Graphics2D g, double cx, double cy, float radius, double darkness) {
        if (darkness <= 0.01) return;
        Color clear = new Color(0, 0, 0, 0), dark = new Color(4, 0, 10, (int) Math.min(255, 255 * darkness));
        g.setPaint(new RadialGradientPaint((float) cx, (float) cy, radius, new float[]{0f, 1f}, new Color[]{clear, dark}));
        g.fillRect(0, 0, Game.W, Game.H);
    }
    public static double clamp(double v, double lo, double hi) { return v < lo ? lo : (v > hi ? hi : v); }
}
