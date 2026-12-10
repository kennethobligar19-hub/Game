package game.ui.menu;

import game.media.Images;
import game.media.Sound;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import game.ui.hud.GoalLine;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * The main menu, laid out like the first slide of the team's proposal: its key art redrawn in the game's pixel style fills the screen
 * (a dark plank door with TUKTOK gouged into it, the O a brass peephole with an eye, red drips, claw marks: res/images/title/);
 * over its left side a dark panel with the title and the choices: New game, Load game, Quit.
 * Every 10 s three deep knocks sound and the picture shakes; the eye in the peephole blinks now and then.
 *
 * COMPOSITION: it HAS a MenuList for the choosing.  ENCAPSULATION: the clock and the fade are private.
 * DSA: the knocks are a small timeline (times within the 10 s cycle).
 */
public final class TitleScreen {
    /** What update() reports: nothing yet, start a new game (after the fade-out), show the save slots, or close the game. */
    public enum Choice { NONE, NEW_GAME, LOAD, QUIT }

    private static final String[] OPTIONS = {"NEW GAME", "LOAD GAME", "QUIT"};
    private static final double KNOCK_EVERY = 10, FIRST_KNOCK = 3;
    private static final double[] KNOCK_AT = {0, 0.42, 0.84};               // the three knocks, within a knock round
    private static final String[] KNOCK_SOUNDS = {"boss_knock_1", "boss_knock_2", "boss_knock_3"};
    private static final double FADE_IN = 1.2, FADE_OUT = 0.7;
    private static final String MUSIC = "music/hidden_room";

    /** The menu's own accents, from the original room palette like its art: a pale rose and the drips' red. */
    private static final Color ROSE = new Color(0xd5b9aa), RED = new Color(0x6b3a37), BAND = new Color(0x140e0c);
    private static final Color PANEL = new Color(0x14, 0x0e, 0x0c, 235);
    private static final int TEXT_X = 11, PANEL_W = 152, ITEM_X = 22, ITEM_Y = 124, ITEM_GAP = 14, BAND_Y = Screen.VIEW_H - 16;
    /** The title, in a book face (the rest of the menu is the game's own small font). */
    private static final Font TITLE_FONT = new Font(Font.SERIF, Font.BOLD, 24);

    private final BufferedImage back = Images.loadOrBlank("res/images/title/backdrop.png", Screen.TOTAL_W, Screen.VIEW_H),
            backBlink = Images.loadOrBlank("res/images/title/backdrop_blink.png", Screen.TOTAL_W, Screen.VIEW_H);
    private final MenuList list = new MenuList();
    private double t, leaving = -1, shake;

    public Choice update(double dt, Input in) {
        Sound.music(MUSIC);
        Sound.endFrame();                                                    // nothing of the game keeps looping behind the menu
        t += dt;
        shake = Math.max(0, shake - dt);
        if (t >= FIRST_KNOCK) {
            double inRound = (t - FIRST_KNOCK) % KNOCK_EVERY;                 // where we are in this round of knocks
            for (int i = 0; i < KNOCK_AT.length; i++)
                if (Fx.crossed(inRound, dt, KNOCK_AT[i])) { Sound.play(KNOCK_SOUNDS[i], 0.8); shake = 0.09; }
        }
        if (leaving >= 0) {
            leaving += dt;
            return leaving >= FADE_OUT ? Choice.NEW_GAME : Choice.NONE;
        }
        int picked = list.update(in, rows());
        if (picked == 0) { leaving = 0; Sound.play("door_open"); }
        return picked == 1 ? Choice.LOAD : picked == 2 ? Choice.QUIT : Choice.NONE;
    }

    private static Rectangle[] rows() {
        Rectangle[] out = new Rectangle[OPTIONS.length];
        for (int i = 0; i < out.length; i++) out[i] = new Rectangle(ITEM_X - 12, ITEM_Y + i * ITEM_GAP - 9, 92, 12);
        return out;
    }

    public void draw(Graphics2D g) {
        g.setColor(BAND); g.fillRect(0, 0, Screen.TOTAL_W, Screen.VIEW_H);
        g.drawImage((t % 5.3) < 0.16 ? backBlink : back, shake > 0 ? 1 : 0, 0, null);
        GoalLine.fillBand(g, new Rectangle(0, 0, PANEL_W, BAND_Y), PANEL, true);   // the slide's dark title panel

        g.setFont(TITLE_FONT);
        Fx.text(g, "TUKTOK", TEXT_X - 1, 40, Pal.LIGHT);
        g.setFont(Fx.TINY);
        Fx.text(g, "(Knock Knock)", TEXT_X, 52, ROSE);
        g.setColor(RED); g.fillRect(TEXT_X, 58, 34, 2);
        g.setFont(Fx.SMALL);
        Fx.text(g, "FRAGMENTS OF THE FORGOTTEN", TEXT_X, 74, Pal.LIGHT);
        g.setFont(Fx.TINY);
        Fx.text(g, "A narrative-driven 2D", TEXT_X, 85, Pal.MID);
        Fx.text(g, "psychological puzzle-adventure", TEXT_X, 92, Pal.MID);

        g.setFont(Fx.SMALL);
        for (int i = 0; i < OPTIONS.length; i++) {
            int y = ITEM_Y + i * ITEM_GAP;
            boolean on = i == list.selected();
            if (on) {
                int ax = ITEM_X - 9 + (((int) (t * 2.5)) % 2 == 0 ? 0 : 1);
                g.setColor(Pal.GOLD); g.fillPolygon(new int[]{ax, ax, ax + 4}, new int[]{y - 7, y - 1, y - 4}, 3);
                g.setColor(RED); g.fillRect(ITEM_X, y + 2, (int) Fx.width(g, OPTIONS[i]), 1);
            }
            Fx.text(g, OPTIONS[i], ITEM_X, y, on ? Fx.GOLD : Pal.MID);
        }

        g.setColor(BAND); g.fillRect(0, BAND_Y, Screen.TOTAL_W, Screen.VIEW_H - BAND_Y);
        g.setColor(RED); g.fillRect(0, BAND_Y, Screen.TOTAL_W, 1);
        g.setFont(Fx.TINY);
        Fx.text(g, "W/S  choose     E  select", TEXT_X, BAND_Y + 10, Pal.MID);

        double dark = t < FADE_IN ? 1 - t / FADE_IN : leaving >= 0 ? Math.min(1, leaving / FADE_OUT) : 0;
        if (dark > 0) { g.setColor(new Color(0, 0, 0, Fx.darkAlpha(dark))); g.fillRect(0, 0, Screen.TOTAL_W, Screen.VIEW_H); }
    }
}
