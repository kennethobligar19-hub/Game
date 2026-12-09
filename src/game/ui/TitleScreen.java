package game.ui;

import game.ui.hud.GoalLine;
import game.ui.fx.Pal;
import game.ui.fx.Fx;

import game.Images;
import game.Sound;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * The title menu, laid out like the first slide of the team's proposal: its key art redrawn in the game's pixel style fills the screen
 * (a dark plank door with TUKTOK gouged into it, the O a brass peephole with an eye, red drips, claw marks: res/images/title/, made by
 * tools.MakeTitleArt); over its left side a dark title panel (TUKTOK, "(Knock Knock)", a red rule, the subtitle, the tagline, the
 * choices); a dark band along the bottom. It shows no names.
 *
 * Play or Quit (Continue, New game or Quit when there is a save point, engine/SaveGame): W/S or the arrows choose, E / Space / Enter or a click picks, the mouse over a choice selects it.
 * Every 10 s three deep knocks sound and the picture shakes; the eye in the peephole blinks now and then.
 *
 * ENCAPSULATION: the choice, the clock and the fade are private; GamePanel only calls update() and draw().
 * DSA: the menu is a fixed array of choices with a wrapping index; the knocks are a small timeline (times within the 10 s cycle).
 */
public final class TitleScreen {
    /** What update() reports: nothing yet, start a new game or continue the saved one (after the fade-out), or close the game. */
    public enum Choice { NONE, PLAY, CONTINUE, QUIT }

    /** Every string the menu draws (the tests check that nothing else, such as a name, is on it). */
    public static final String TITLE = "TUKTOK", SUBTITLE = "(Knock Knock)", HEADING = "FRAGMENTS OF THE FORGOTTEN",
            TAG_1 = "A narrative-driven 2D", TAG_2 = "psychological puzzle-adventure", HINT = "W/S  choose     E  select";
    public static final String[] OPTIONS = {"PLAY", "QUIT"}, WITH_SAVE = {"CONTINUE", "NEW GAME", "QUIT"};
    public static final List<String> TEXTS = List.of(TITLE, SUBTITLE, HEADING, TAG_1, TAG_2, HINT, OPTIONS[0], OPTIONS[1], WITH_SAVE[0], WITH_SAVE[1]);

    public static final double KNOCK_EVERY = 10, FIRST_KNOCK = 3;
    private static final double[] KNOCK_AT = {0, 0.42, 0.84};               // the three knocks, within a knock round
    private static final String[] KNOCK_SOUNDS = {"boss_knock_1", "boss_knock_2", "boss_knock_3"};
    private static final double FADE_IN = 1.2, FADE_OUT = 0.7;
    public static final String MUSIC = "music/hidden_room";

    /** The menu's own accents, from the original room palette (docs/ART_AND_SOUND.md) like its art: a pale rose and the drips' red. */
    private static final Color ROSE = new Color(0xd5b9aa), RED = new Color(0x6b3a37), BAND = new Color(0x140e0c);

    private static final int TEXT_X = 11, PANEL_W = 152, ITEM_X = 22, ITEM_Y = 128, ITEM_GAP = 14, BAND_Y = Screen.VIEW_H - 16;
    /** The title, in a book face like the deck's (the rest of the menu is the game's own small font). */
    private static final java.awt.Font TITLE_FONT = new java.awt.Font(java.awt.Font.SERIF, java.awt.Font.BOLD, 24);
    private static final Color PANEL = new Color(0x14, 0x0e, 0x0c, 235);

    private final BufferedImage back = Images.loadOrBlank("res/images/title/backdrop.png", Screen.TOTAL_W, Screen.VIEW_H),
            backBlink = Images.loadOrBlank("res/images/title/backdrop_blink.png", Screen.TOTAL_W, Screen.VIEW_H);

    private double t, outT = -1, shake;
    private final String[] options;                          // OPTIONS, or WITH_SAVE when there is a save to continue
    private int selected;
    private Choice picked = Choice.PLAY;                     // what the fade-out ends in
    private boolean quit;

    /** The menu with Play and Quit (no save point). */
    public TitleScreen() { this(false); }
    /** With a save point to continue from, the menu is Continue, New game, Quit (Continue first). */
    public TitleScreen(boolean canContinue) { options = canContinue ? WITH_SAVE : OPTIONS; }

    public int selected() { return selected; }
    /** The words of the choices, top to bottom. */
    public List<String> options() { return List.of(options); }
    public double time() { return t; }
    /** True once Play (or Continue) was picked and the screen is fading to black. */
    public boolean leaving() { return outT >= 0; }

    public Choice update(double dt, Input in) {
        Sound.music(MUSIC);
        t += dt;
        shake = Math.max(0, shake - dt);
        if (t >= FIRST_KNOCK) {
            double inRound = (t - FIRST_KNOCK) % KNOCK_EVERY;                 // where we are in this round of knocks
            for (int i = 0; i < KNOCK_AT.length; i++)
                if (Fx.crossed(inRound, dt, KNOCK_AT[i])) { Sound.play(KNOCK_SOUNDS[i], 0.8); shake = 0.09; }
        }
        if (quit) return Choice.QUIT;
        if (leaving()) {
            outT += dt;
            return outT >= FADE_OUT ? picked : Choice.NONE;
        }
        if (in.tapped(KeyEvent.VK_W) || in.tapped(KeyEvent.VK_UP)) move(-1);
        if (in.tapped(KeyEvent.VK_S) || in.tapped(KeyEvent.VK_DOWN)) move(1);
        int hover = itemAt(in.mx(), in.my());
        if (hover >= 0 && hover != selected) { selected = hover; Sound.play("prompt_tick", 0.5); }
        boolean pick = in.tapAct() || (in.clicked() && hover >= 0);
        if (pick) {
            if (selected == options.length - 1) { quit = true; return Choice.QUIT; }     // Quit is always the last choice
            picked = options[selected].equals(WITH_SAVE[0]) ? Choice.CONTINUE : Choice.PLAY;
            outT = 0;
            Sound.play("door_open");
        }
        return Choice.NONE;
    }

    private void move(int d) {
        selected = (selected + d + options.length) % options.length;
        Sound.play("prompt_tick", 0.5);
    }

    /** The choice under the mouse, or -1. */
    private int itemAt(double x, double y) {
        for (int i = 0; i < options.length; i++) {
            int top = ITEM_Y + i * ITEM_GAP - 9;
            if (x >= ITEM_X - 12 && x < ITEM_X + 80 && y >= top && y < top + 12) return i;
        }
        return -1;
    }

    /** True while the eye in the peephole (or, with a different rhythm, the shadow) has its eyes shut. */
    private boolean blink(double every, double offset) { return (t + offset) % every < 0.16; }

    public void draw(Graphics2D g) {
        int dx = shake > 0 ? 1 : 0;
        g.setColor(BAND); g.fillRect(0, 0, Screen.TOTAL_W, Screen.VIEW_H);
        g.drawImage(blink(5.3, 0) ? backBlink : back, dx, 0, null);
        GoalLine.fillBand(g, new java.awt.Rectangle(0, 0, PANEL_W, BAND_Y), PANEL, true);   // the slide's dark title panel

        g.setFont(TITLE_FONT);
        Fx.text(g, TITLE, TEXT_X - 1, 40, Pal.LIGHT);
        g.setFont(Fx.TINY);
        Fx.text(g, SUBTITLE, TEXT_X, 52, ROSE);
        g.setColor(RED); g.fillRect(TEXT_X, 58, 34, 2);
        g.setFont(Fx.SMALL);
        Fx.text(g, HEADING, TEXT_X, 74, Pal.LIGHT);
        g.setFont(Fx.TINY);
        Fx.text(g, TAG_1, TEXT_X, 85, Pal.MID);
        Fx.text(g, TAG_2, TEXT_X, 92, Pal.MID);

        g.setFont(Fx.SMALL);
        for (int i = 0; i < options.length; i++) {
            int y = ITEM_Y + i * ITEM_GAP;
            boolean on = i == selected;
            if (on) {
                int ax = ITEM_X - 9 + (((int) (t * 2.5)) % 2 == 0 ? 0 : 1);
                g.setColor(Pal.GOLD); g.fillPolygon(new int[]{ax, ax, ax + 4}, new int[]{y - 7, y - 1, y - 4}, 3);
                g.setColor(RED); g.fillRect(ITEM_X, y + 2, (int) Fx.width(g, options[i]), 1);
            }
            Fx.text(g, options[i], ITEM_X, y, on ? Fx.GOLD : Pal.MID);
        }

        g.setColor(BAND); g.fillRect(0, BAND_Y, Screen.TOTAL_W, Screen.VIEW_H - BAND_Y);
        g.setColor(RED); g.fillRect(0, BAND_Y, Screen.TOTAL_W, 1);
        g.setFont(Fx.TINY);
        Fx.text(g, HINT, TEXT_X, BAND_Y + 10, Pal.MID);

        double dark = t < FADE_IN ? 1 - t / FADE_IN : leaving() ? Math.min(1, outT / FADE_OUT) : 0;
        if (dark > 0) { g.setColor(new Color(0, 0, 0, Fx.darkAlpha(dark))); g.fillRect(0, 0, Screen.TOTAL_W, Screen.VIEW_H); }
    }
}
