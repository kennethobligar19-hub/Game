package game.ui.menu;

import game.media.Sound;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * The warnings shown when the game is started, before the main menu, the way most games show them: one notice at a time,
 * centred on black, each fading in and out. First what the story contains, then flashing lights, then a note to wear
 * headphones. Each moves on by itself; E / Space / Enter or a click skips ahead.
 *
 * ENCAPSULATION: which page is up and its clocks are private; GameFlow only asks update() whether the player is done, and draw().
 * DSA: the pages are parallel arrays (heading, words, time on screen) walked by one index.
 */
public final class ContentWarning {
    private static final int HEADPHONES = 2;                          // the last page: no warning sign on it
    private static final String[] HEADINGS = {"CONTENT WARNING", "PHOTOSENSITIVITY WARNING", "HEADPHONES RECOMMENDED"};
    private static final String[][] WORDS = {
        {"This game is a work of fiction. It contains gun violence, blood, the death of a parent, childhood trauma and frightening scenes.",
         "Player discretion is advised."},
        {"This game contains flashing lights and a shaking, warping screen that may trigger seizures in people with photosensitive epilepsy.",
         "If you feel dizzy or unwell, stop playing."},
        {"Sound is part of the story.",
         "For the best experience, play with headphones."}};

    private static final double[] SHOWN_FOR = {6, 6, 3.5};           // seconds each page is up before it fades out: time to read it
    private static final double FADE_IN = 1.0, FADE_OUT = 0.5, SKIP_AFTER = 0.5;   // seconds; a tap before SKIP_AFTER is ignored
    private static final int TEXT_W = 280, HEADING_Y = 66, WORDS_Y = 94, ROW = 11, PARAGRAPH_GAP = 6;
    private static final Font HEADING_FONT = new Font(Font.SERIF, Font.BOLD, 14);
    private static final Color RED = Pal.c(0x6b3a37);

    private int page;
    private double t, leaving = -1;                                  // seconds on this page; seconds fading out, or -1

    /** One tick. True once every page has been shown. */
    public boolean update(double dt, Input in) {
        Sound.endFrame();
        t += dt;
        if (leaving < 0) {
            boolean skip = t >= SKIP_AFTER && (in.tapAct() || in.clicked());
            if (skip || t >= SHOWN_FOR[page]) leaving = 0;
            return false;
        }
        leaving += dt;
        if (leaving < FADE_OUT) return false;
        if (page == HEADINGS.length - 1) return true;
        page++;
        t = 0;
        leaving = -1;
        return false;
    }

    public void draw(Graphics2D g) {
        int middle = Screen.TOTAL_W / 2;
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, Screen.TOTAL_W, Screen.VIEW_H);

        if (page == HEADPHONES) headphones(g, middle);
        else triangle(g, middle);

        g.setFont(HEADING_FONT);
        Fx.textC(g, HEADINGS[page], middle, HEADING_Y, page == HEADPHONES ? Pal.LIGHT : Pal.GOLD);
        g.setColor(RED);
        g.fillRect(middle - 30, HEADING_Y + 8, 60, 1);

        g.setFont(Fx.SMALL);
        int y = WORDS_Y;
        for (String paragraph : WORDS[page]) {
            for (String line : Fx.wrap(g, paragraph, TEXT_W)) {
                Fx.textC(g, line, middle, y, Pal.LIGHT);
                y += ROW;
            }
            y += PARAGRAPH_GAP;
        }

        double dark = leaving >= 0 ? leaving / FADE_OUT : 1 - t / FADE_IN;
        fade(g, dark);
    }

    /** Black over the screen, `dark` from 0 (nothing) to 1 (all black). */
    private static void fade(Graphics2D g, double dark) {
        if (dark <= 0) return;
        g.setColor(new Color(0, 0, 0, Fx.darkAlpha(dark)));
        g.fillRect(0, 0, Screen.TOTAL_W, Screen.VIEW_H);
    }

    /** The warning sign: a triangle with an exclamation mark in it. */
    private static void triangle(Graphics2D g, int cx) {
        g.setColor(Pal.GOLD);
        g.fillPolygon(new int[]{cx, cx + 14, cx - 14}, new int[]{22, 46, 46}, 3);
        g.setColor(Color.BLACK);
        g.fillRect(cx - 1, 30, 3, 9);
        g.fillRect(cx - 1, 41, 3, 3);
    }

    /** A pair of headphones: a band over two ear pads. */
    private static void headphones(Graphics2D g, int cx) {
        g.setColor(Pal.LIGHT);
        g.fillRect(cx - 8, 22, 16, 3);
        g.fillRect(cx - 12, 25, 4, 4);
        g.fillRect(cx + 8, 25, 4, 4);
        g.fillRect(cx - 14, 29, 3, 8);
        g.fillRect(cx + 11, 29, 3, 8);
        g.fillRect(cx - 14, 34, 7, 12);
        g.fillRect(cx + 7, 34, 7, 12);
    }
}
