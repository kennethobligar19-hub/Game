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

    /** The space between two wrapped lines (Fx.SMALL). */
    public static final int LINE = 9;

    /**
     * Splits text into lines no wider than maxW pixels, at the spaces between words.
     * A word that is longer than a whole line is cut into pieces, so no line is ever wider than maxW.
     */
    public static java.util.List<String> wrap(Graphics2D g, String s, double maxW) {
        java.util.List<String> lines = new java.util.ArrayList<>();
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
}
