package game.story;

import game.story.Tutorial.Row;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.List;

/**
 * The controls, shown once over the game right after the opening scene. The game waits behind it, and it goes only when the player
 * presses ENTER (nothing else, not a click and not E, closes it).
 *
 * ENCAPSULATION: whether it is up is private; callers use show(), update() and active().
 * ABSTRACTION: the lines are Rows (key caps and words), drawn with the same helpers as the Run card.
 * DSA: a fixed ordered list of rows, drawn top to bottom; one boolean.
 */
public final class ControlsCard {
    /** The key that closes it. */
    public static final int CLOSE_KEY = KeyEvent.VK_ENTER;

    private static final List<Row> ROWS = List.of(
            new Row(List.of("W", "A", "S", "D"), "or arrows: walk"),
            new Row(List.of("E"), "or Space, click: look at, use, open"),
            new Row(List.of("1-5"), "or click: hold an item from the bag"),
            new Row(List.of("Esc"), "put the held item away"),
            new Row(List.of("Q"), "open the notebook"),
            new Row(List.of("Tab"), "turn its pages"),
            new Row(List.of("Shift"), "run (when something chases you)"));
    private static final Color SHADE = new Color(Pal.DARK.getRed(), Pal.DARK.getGreen(), Pal.DARK.getBlue(), 225);
    private static final int ROW_H = 13;

    private boolean active;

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
        for (Row r : ROWS) w = Math.max(w, Tutorial.rowWidth(g, r));
        int x = (Screen.VIEW_W - w) / 2, top = (Screen.VIEW_H - ROWS.size() * ROW_H) / 2 - 4;
        Fx.textC(g, "CONTROLS", Screen.VIEW_W / 2.0, top - 14, Pal.GOLD);
        for (int i = 0; i < ROWS.size(); i++) Tutorial.drawRow(g, ROWS.get(i), x, top + i * ROW_H);
        Fx.textC(g, "press ENTER to start", Screen.VIEW_W / 2.0, top + ROWS.size() * ROW_H + 14, Pal.LIGHT);
    }
}
