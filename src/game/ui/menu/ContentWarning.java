package game.ui.menu;

import game.media.Sound;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * The first screen when the game is started, before the main menu: a warning about what the story contains.
 * E / Space / Enter or a click goes on to the menu.
 *
 * ENCAPSULATION: the clock is private; GameFlow only asks update() whether the player is done, and draw().
 * DSA: a fixed array of the warnings, drawn top to bottom.
 */
public final class ContentWarning {
    private static final String[] WARNINGS = {
        "Gun violence, blood and the death of a parent",
        "Childhood trauma and a child in distress",
        "Parents arguing",
        "Being chased by frightening figures",
        "Sudden loud noises",
        "Flashing lights, screen shaking and warping"};
    private static final String CARE = "Flashing lights may affect people with photosensitive epilepsy. Stop playing if you feel unwell.";
    private static final double FADE_IN = 0.8, READY = 0.5;          // seconds; a tap before READY is ignored
    private static final int LIST_X = 66, LIST_Y = 56, ROW = 11;

    private double t;

    /** One tick. True when the player has read it and wants to go on. */
    public boolean update(double dt, Input in) {
        Sound.endFrame();
        t += dt;
        return t >= READY && (in.tapAct() || in.clicked());
    }

    public void draw(Graphics2D g) {
        int middle = Screen.TOTAL_W / 2;
        g.setColor(Pal.DARK);
        g.fillRect(0, 0, Screen.TOTAL_W, Screen.VIEW_H);

        g.setFont(Fx.SMALL);
        Fx.textC(g, "CONTENT WARNING", middle, 22, Fx.GOLD);
        Fx.textC(g, "This is a psychological horror story. It contains:", middle, 40, Pal.LIGHT);
        for (int i = 0; i < WARNINGS.length; i++) {
            int y = LIST_Y + i * ROW;
            g.setColor(Pal.GOLD);
            g.fillRect(LIST_X - 8, y - 4, 3, 3);
            Fx.text(g, WARNINGS[i], LIST_X, y, Pal.LIGHT);
        }
        Fx.textWrapC(g, CARE, middle, 136, Screen.TOTAL_W - 48, false, Pal.GOLD);
        if (((int) (t * 2)) % 2 == 0) Fx.textC(g, "Press E to continue", middle, 176, Fx.GOLD);

        if (t < FADE_IN) {
            g.setColor(new Color(0, 0, 0, Fx.darkAlpha(1 - t / FADE_IN)));
            g.fillRect(0, 0, Screen.TOTAL_W, Screen.VIEW_H);
        }
    }
}
