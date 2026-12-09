package game.ui.fx;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Small drawing helpers. */
public final class Fx {
    private Fx() {}
    /** The 4x4 ordered-dither matrix every dither effect uses (one copy, shared). */
    public static final int[][] BAYER = {{0, 8, 2, 10}, {12, 4, 14, 6}, {3, 11, 1, 9}, {15, 7, 13, 5}};
    public static final Font SMALL = new Font(Font.MONOSPACED, Font.BOLD, 8);
    public static final Font TINY = new Font(Font.MONOSPACED, Font.BOLD, 6);
    public static final Color GOLD = Pal.c(0xf0d890), PALE = Pal.c(0xe8e0f0);

    public static double width(Graphics2D g, String s) { return g.getFontMetrics().getStringBounds(s, g).getWidth(); }
    public static void text(Graphics2D g, String s, double x, double y, Color c) {
        g.setColor(new Color(0, 0, 0, 170)); g.drawString(s, (float) x + 0.8f, (float) y + 0.8f);
        g.setColor(c); g.drawString(s, (float) x, (float) y);
    }
    /** Text with a dark outline all round, so it reads on any background without a box (the siren scene's words). */
    public static void outlined(Graphics2D g, String s, double x, double y, Color c) {
        g.setColor(Pal.DARK);
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) if (dx != 0 || dy != 0) g.drawString(s, (float) (x + dx * 0.9), (float) (y + dy * 0.9));
        g.setColor(c); g.drawString(s, (float) x, (float) y);
    }
    /** Plain text with no drop shadow (the notebook page). */
    public static void plain(Graphics2D g, String s, double x, double y, Color c) { g.setColor(c); g.drawString(s, (float) x, (float) y); }
    public static void textC(Graphics2D g, String s, double cx, double y, Color c) { text(g, s, cx - width(g, s) / 2, y, c); }

    /** The space between two wrapped lines (Fx.SMALL). */
    public static final int LINE = 9;

    /**
     * Splits text into lines no wider than maxW pixels, at the spaces between words.
     * A word that is longer than a whole line is cut into pieces, so no line is ever wider than maxW.
     */
    public static List<String> wrap(Graphics2D g, String s, double maxW) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : s.split(" ")) {
            while (width(g, word) > maxW) {                     // a very long word: cut off as much as fits
                if (!line.isEmpty()) { lines.add(line); line = ""; }
                int k = word.length() - 1;
                while (k > 1 && width(g, word.substring(0, k)) > maxW) k--;
                lines.add(word.substring(0, k));
                word = word.substring(k);
            }
            String longer = line.isEmpty() ? word : line + " " + word;
            if (width(g, longer) > maxW && !line.isEmpty()) { lines.add(line); line = word; }
            else line = longer;
        }
        if (!line.isEmpty()) lines.add(line);
        return lines;
    }

    /**
     * Draws text centred on cx, wrapped to maxW pixels.
     * up = false: the first line is at y and the text goes down. up = true: the LAST line is at y and the text goes up
     * (for messages at the bottom of a screen, so they never run off the bottom).
     * Returns how many lines were drawn.
     */
    public static int textWrapC(Graphics2D g, String s, double cx, double y, double maxW, boolean up, Color c) {
        java.util.List<String> lines = wrap(g, s, maxW);
        double top = up ? y - (lines.size() - 1) * LINE : y;
        for (int i = 0; i < lines.size(); i++) textC(g, lines.get(i), cx, top + i * LINE, c);
        return lines.size();
    }
    public static double clamp(double v, double lo, double hi) { return v < lo ? lo : (v > hi ? hi : v); }

    /** True on the one tick a timer `t` (just advanced by dt) passes `at`: the moment to start a sound or an effect. */
    public static boolean crossed(double t, double dt, double at) { return t >= at && t - dt < at; }

    /** How black a fade is, 0..255, from a darkness of 0..1 (values outside are clamped). */
    public static int darkAlpha(double dark) { return (int) Math.round(Math.max(0, Math.min(1, dark)) * 255); }

    /** The small "Esc: back" hint, right-aligned inside a puzzle page, with its baseline at y. */
    public static void escHint(Graphics2D g, int pageW, int y, Color c) {
        text(g, "Esc: back", pageW - 6 - width(g, "Esc: back"), y, c);
    }

    /** A faint glint on an item whose sprite is at (x, y), width w: a 1 px plus in the light colour that comes and goes with the clock. */
    public static void glint(Graphics2D g, int x, int y, int w, double clock) {
        int phase = (int) (clock * 2.2 + x * 0.13) % 6;
        if (phase >= 2) return;
        int gx = x + w - 3, gy = y + 1;
        g.setColor(Pal.LIGHT); g.fillRect(gx, gy - 1, 1, 3); g.fillRect(gx - 1, gy, 3, 1);
    }

    /** A checkerboard of single light pixels over a rectangle (every `mod`-th diagonal): fading without transparency. */
    public static void checker(Graphics2D g, int x0, int y0, int w, int h, int mod) {
        g.setColor(Pal.LIGHT);
        for (int y = y0; y < y0 + h; y++) for (int x = x0; x < x0 + w; x++) if ((x + y) % mod == 0) g.fillRect(x, y, 1, 1);
    }
}
