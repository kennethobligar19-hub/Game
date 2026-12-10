package game.ui.hud;

import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.List;


/**
 * The controls, shown once over the game when it starts. The game waits behind it, and it goes only when the player
 * presses ENTER (nothing else, not a click and not E, closes it).
 *
 * ENCAPSULATION: whether it is up is private; callers use show(), update() and active().
 * ABSTRACTION: the lines are Rows (key caps and words), drawn by drawRow.
 * DSA: a fixed ordered list of rows, drawn top to bottom; one boolean.
 */
public final class ControlsCard {
    /** A row of the card: key caps, then words. */
    public static final class Row {
        private final List<String> keys;
        private final String words;
        public Row(List<String> keys, String words) { this.keys = keys; this.words = words; }
        public List<String> keys() { return keys; }
        public String words() { return words; }
    }

    /** The key that closes it. */
    public static final int CLOSE_KEY = KeyEvent.VK_ENTER;

    private static final List<Row> ROWS = List.of(
            new Row(List.of("W", "A", "S", "D"), "or arrows: walk"),
            new Row(List.of("E"), "or Space, click: look at, use, open"),
            new Row(List.of("1-5"), "or click: hold an item from the bag"),
            new Row(List.of("Mouse"), "hover over a bag item: tells what it is"),
            new Row(List.of("Esc"), "put the held item away, or pause"),
            new Row(List.of("P"), "pause: save and load"),
            new Row(List.of("Q"), "open the notebook"),
            new Row(List.of("Tab"), "turn its pages"),
            new Row(List.of("Mouse Hover"), "hover over an item in the inventory slot: tells what it is"));
    private static final Color SHADE = new Color(Pal.DARK.getRed(), Pal.DARK.getGreen(), Pal.DARK.getBlue(), 225);
    private static final int ROW_H = 13, CAP_H = 9;

    private boolean active;

    /** Puts it away without showing it (the introduction comes first). */
    public void hide() { active = false; }
    public void show() { active = true; }
    public boolean active() { return active; }

    /** Closes it on ENTER. Returns true on every frame it was up, the closing one too (so that press never also uses something). */
    public boolean update(Input in) {
        boolean wasUp = active;
        if (active && in.tappedKey(CLOSE_KEY)) active = false;
        return wasUp;
    }

    public void draw(Graphics2D g) {
        if (!active) return;
        g.setColor(SHADE);
        g.fillRect(0, 0, Screen.VIEW_W, Screen.VIEW_H);
        g.setFont(Fx.TINY);
        int w = 0;
        for (Row r : ROWS) w = Math.max(w, rowWidth(g, r));
        int x = (Screen.VIEW_W - w) / 2, top = (Screen.VIEW_H - ROWS.size() * ROW_H) / 2 - 4;
        Fx.textC(g, "CONTROLS", Screen.VIEW_W / 2.0, top - 14, Pal.GOLD);
        for (int i = 0; i < ROWS.size(); i++) drawRow(g, ROWS.get(i), x, top + i * ROW_H);
        Fx.textC(g, "press ENTER to start", Screen.VIEW_W / 2.0, top + ROWS.size() * ROW_H + 14, Pal.LIGHT);
    }

    /** The width of a row: its key caps and its words (the font must already be set). */
    private static int rowWidth(Graphics2D g, Row r) {
        int w = 0;
        for (String k : r.keys()) w += capWidth(g, k) + 2;
        return w + (int) Math.ceil(Fx.width(g, r.words()));
    }

    private static int capWidth(Graphics2D g, String k) { return (int) Math.ceil(Fx.width(g, k)) + 5; }

    /** One row at (x, y): pixel key caps (a lit top, a dark bottom edge), then the words. */
    private static void drawRow(Graphics2D g, Row r, int x, int y) {
        for (String k : r.keys()) {
            int cw = capWidth(g, k);
            g.setColor(Pal.DARK); g.fillRect(x, y, cw, CAP_H);
            g.setColor(Pal.INK);  g.fillRect(x + 1, y, cw - 2, CAP_H - 2);
            g.setColor(Pal.MID);  g.fillRect(x + 1, y, cw - 2, 1);
            Fx.plain(g, k, x + 3, y + CAP_H - 3, Pal.LIGHT);
            x += cw + 2;
        }
        Fx.text(g, r.words(), x + (r.keys().isEmpty() ? 0 : 1), y + CAP_H - 3, Pal.LIGHT);
    }
}
