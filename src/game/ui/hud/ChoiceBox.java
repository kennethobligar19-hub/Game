package game.ui.hud;

import game.ui.Screen;
import game.ui.fx.Pal;
import game.ui.fx.Fx;
import game.ui.Input;

import game.Sound;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

/**
 * A small box with a question and a few choices, drawn over the game (screen coordinates of the 320 px play area): W/S or the
 * arrows (or the mouse) pick, E / Space / Enter / a click confirm, Esc steps back. The game stands still while it is open.
 * Made like the title menu (a wrapping index, a gold arrow, a tick when the choice moves), but it is its own small class:
 * the title screen has its own art, its own clock and the Quit logic.
 *
 * ENCAPSULATION: the options, the selected one and the clock are private; the owner calls update() and draw().
 * DSA: a fixed array of options with a wrapping index (modulo); the mouse hit-test is the same row rectangles the drawing uses.
 */
public final class ChoiceBox {
    /** What update() returns while nothing is chosen, and when Esc closes the box. A chosen option is its index (0, 1, ...). */
    public static final int NONE = -1, CANCEL = -2;
    private static final int VIEW_W = Screen.VIEW_W, PANEL_Y = 58, ROW_GAP = 17, PAD = 20;
    private static final Color BACK = new Color(Pal.DARK.getRed(), Pal.DARK.getGreen(), Pal.DARK.getBlue(), 235);

    private final String prompt;
    private final String[] options;
    private int selected;
    private double t;

    public ChoiceBox(String prompt, String... options) { this.prompt = prompt; this.options = options.clone(); }

    public int selected() { return selected; }

    public int update(double dt, Input in) {
        t += dt;
        if (in.tapBack()) return CANCEL;
        if (in.tapped(KeyEvent.VK_W) || in.tapped(KeyEvent.VK_UP)) move(-1);
        if (in.tapped(KeyEvent.VK_S) || in.tapped(KeyEvent.VK_DOWN)) move(1);
        int hover = rowAt(in.mx(), in.my());
        if (hover >= 0 && hover != selected) { selected = hover; Sound.play("prompt_tick", 0.5); }
        if (in.tapAct() || (in.clicked() && hover >= 0)) return selected;
        return NONE;
    }

    private void move(int d) {
        selected = (selected + d + options.length) % options.length;
        Sound.play("prompt_tick", 0.5);
    }

    private int panelW() { return 236; }
    private int panelX() { return (VIEW_W - panelW()) / 2; }
    private int rowY(int i) { return PANEL_Y + 36 + i * ROW_GAP; }

    /** The option under the mouse, or -1. */
    private int rowAt(double x, double y) {
        for (int i = 0; i < options.length; i++)
            if (x >= panelX() + 6 && x < panelX() + panelW() - 6 && y >= rowY(i) - 10 && y < rowY(i) + 5) return i;
        return -1;
    }

    public void draw(Graphics2D g) {
        int h = 36 + options.length * ROW_GAP + 14;
        g.setColor(BACK); g.fillRect(panelX(), PANEL_Y, panelW(), h);
        g.setColor(Pal.MID); g.drawRect(panelX(), PANEL_Y, panelW() - 1, h - 1);
        g.setFont(Fx.SMALL);
        Fx.textC(g, prompt, VIEW_W / 2.0, PANEL_Y + 17, Pal.LIGHT);
        g.setColor(Pal.MID); g.fillRect(panelX() + PAD, PANEL_Y + 23, panelW() - 2 * PAD, 1);
        for (int i = 0; i < options.length; i++) {
            boolean on = i == selected;
            int y = rowY(i), x = panelX() + PAD + 12;
            if (on) {
                int ax = x - 11 + (((int) (t * 2.5)) % 2 == 0 ? 0 : 1);
                g.setColor(Pal.DARK); g.fillPolygon(new int[]{ax - 1, ax - 1, ax + 6}, new int[]{y - 8, y + 1, y - 4}, 3);
                g.setColor(Fx.GOLD); g.fillPolygon(new int[]{ax, ax, ax + 4}, new int[]{y - 7, y - 1, y - 4}, 3);
            }
            Fx.text(g, options[i], x, y, on ? Fx.GOLD : Pal.MID);
        }
        g.setFont(Fx.TINY);
        Fx.textC(g, "W/S: move   E: choose   Esc: back", VIEW_W / 2.0, PANEL_Y + h - 6, Pal.MID);
    }
}
