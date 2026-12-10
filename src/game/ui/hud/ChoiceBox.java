package game.ui.hud;

import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import game.ui.menu.MenuList;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * A small box with a few answers, drawn over a cutscene: W/S, the arrows or the mouse pick, E / Space / Enter / a click confirm.
 * The scene waits while it is open.
 *
 * COMPOSITION: a ChoiceBox HAS a MenuList, which handles the picking as in every other menu.
 * ENCAPSULATION: the answers and the clock are private; the owner calls update() and draw().
 * DSA: an array of answers, and an array of their rectangles used both to draw them and to find the one under the mouse.
 */
public final class ChoiceBox {
    private static final int PANEL_W = 236, PANEL_Y = 62, ROW_GAP = 17;
    private static final int PANEL_X = (Screen.VIEW_W - PANEL_W) / 2;
    private static final Color BACK = new Color(Pal.DARK.getRed(), Pal.DARK.getGreen(), Pal.DARK.getBlue(), 235);

    private final String[] options;
    private final Rectangle[] rows;
    private final MenuList list = new MenuList();
    private double t;

    public ChoiceBox(String[] options) {
        this.options = options.clone();
        rows = new Rectangle[options.length];
        for (int i = 0; i < rows.length; i++) rows[i] = new Rectangle(PANEL_X + 6, PANEL_Y + 8 + i * ROW_GAP, PANEL_W - 12, ROW_GAP - 2);
    }

    /** One tick. Returns the answer picked now (0 = the first), or -1. */
    public int update(double dt, Input in) {
        t += dt;
        return list.update(in, rows);
    }

    public void draw(Graphics2D g) {
        int h = options.length * ROW_GAP + 24;
        g.setColor(BACK); g.fillRect(PANEL_X, PANEL_Y, PANEL_W, h);
        g.setColor(Pal.MID); g.drawRect(PANEL_X, PANEL_Y, PANEL_W - 1, h - 1);
        g.setFont(Fx.SMALL);
        for (int i = 0; i < options.length; i++) {
            boolean on = i == list.selected();
            int y = rows[i].y + 11, x = PANEL_X + 32;
            if (on) {
                int ax = x - 11 + (((int) (t * 2.5)) % 2 == 0 ? 0 : 1);
                g.setColor(Fx.GOLD); g.fillPolygon(new int[]{ax, ax, ax + 4}, new int[]{y - 7, y - 1, y - 4}, 3);
            }
            Fx.text(g, options[i], x, y, on ? Fx.GOLD : Pal.MID);
        }
        g.setFont(Fx.TINY);
        Fx.textC(g, "W/S: move   E: choose", Screen.VIEW_W / 2.0, PANEL_Y + h - 6, Pal.MID);
    }
}
