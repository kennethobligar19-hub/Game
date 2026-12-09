package game.story.scenes;

import game.story.Script;

import game.Sound;
import game.ui.hud.DialogueBox;
import game.ui.fx.Fx;
import game.ui.Input;
import game.ui.fx.Pal;
import game.ui.Screen;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * The short scene after Play, before the game: the dark, with only the LIGHT of a police siren flashing red and blue over it (the
 * siren itself is never shown), the siren wailing, and the MC remembering the night it came (INTRO_1 -> _2 -> _3 in
 * res/script/script.txt), the words in the middle of the screen. E or a click finishes a line / goes on, as in every scene; Esc
 * skips the whole scene.
 *
 * Its timeline: fade in -> the lines -> a short hold -> fade to black -> done(). GamePanel then starts the game (Session).
 *
 * COMPOSITION: it HAS a DialogueBox (the one way lines are shown in the game).
 * ENCAPSULATION: the clock and the stage of the scene are private; GamePanel only asks done().
 * DSA: a timeline (fade in, the lines, a hold, fade out) run by one clock; the strobe is the clock modulo the cycle; the light is
 * ordered dithering with the shared 4x4 Bayer matrix.
 */
public final class SirenIntro {
    public static final String FIRST = "INTRO_1";
    public static final double FADE_IN = 1.0, LINES_AT = 1.2, HOLD = 1.0, FADE_OUT = 1.0, ESC_FADE = 0.4;
    /** One flash cycle: the red half, then the blue half; each half strobes twice. */
    public static final double CYCLE = 0.5;
    /** The blue is a darker colour to the eye than the red (relative luminance 0.141 against 0.164), so its light is thrown 14 % stronger (measured: the lit pixels of both halves then add up to the same brightness, 718 against 716). */
    public static final double BLUE_BOOST = 1.14;

    private final DialogueBox box = DialogueBox.middle();               // the words in the middle of the dark
    private double t, endT = -1, outT = -1, outLen = FADE_OUT;
    private boolean started;

    /** The line on screen now (null between lines), for the tests. */
    public String line() { return box.text(); }
    public boolean done() { return outT >= outLen; }

    public void update(double dt, Input in) {
        Sound.music(null);                                                     // only the siren: the menu's music stops
        t += dt;
        if (outT < 0) Sound.loop("siren");                                     // res/sound/siren.wav (made by tools.MakeSounds)
        Sound.endFrame();
        if (outT >= 0) { outT += dt; return; }
        if (in.tapBack()) { outT = 0; outLen = ESC_FADE; return; }
        if (!started && t >= LINES_AT) { box.show(Script.beat(FIRST)); started = true; }
        if (started && (in.tapAct() || in.clicked())) box.skip();
        box.tick(dt);
        if (started && box.idle()) {
            if (endT < 0) endT = 0;
            endT += dt;
            if (endT >= HOLD) outT = 0;
        }
    }

    /** Which half of the cycle is lit now: 1 red, 2 blue, 0 dark (the gap between two strobes). */
    public int lit() {
        double c = t % CYCLE, half = CYCLE / 2, in = c % half;
        boolean on = in < half * 0.34 || (in > half * 0.48 && in < half * 0.82);
        return !on ? 0 : c < half ? 1 : 2;
    }

    public void draw(Graphics2D g) {
        g.setColor(Color.BLACK); g.fillRect(0, 0, Screen.TOTAL_W, Screen.VIEW_H);
        int lit = lit();                                                        // only the siren's light, thrown over the dark
        if (lit == 1) light(g, Pal.SIREN_RED, Screen.VIEW_W * 0.3, 1.0);
        if (lit == 2) light(g, Pal.SIREN_BLUE, Screen.VIEW_W * 0.7, BLUE_BOOST);
        box.draw(g, true);
        double dark = outT >= 0 ? Math.min(1, outT / outLen) : t < FADE_IN ? 1 - t / FADE_IN : 0;
        if (dark > 0) { g.setColor(new Color(0, 0, 0, Fx.darkAlpha(dark))); g.fillRect(0, 0, Screen.TOTAL_W, Screen.VIEW_H); }
    }

    /** A wash of coloured light from one side: dithered dots, thinner with distance from where it falls. */
    private static void light(Graphics2D g, Color c, double cx, double strength) {
        g.setColor(c);
        double cy = Screen.VIEW_H / 2.0;
        for (int y = 0; y < Screen.VIEW_H; y++) for (int x = 0; x < Screen.VIEW_W; x++) {
            double d = Math.min(1, Math.hypot((x - cx) / 150, (y - cy) / 100));
            int level = (int) (16 * (1 - d) * (1 - d) * 0.7 * strength);
            if (level > Fx.BAYER[y & 3][x & 3]) g.fillRect(x, y, 1, 1);
        }
    }
}
