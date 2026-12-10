package game.ui.views;

import game.media.Sound;
import game.puzzle.radio.Control.Dial;
import game.puzzle.radio.Radio;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.*;
import java.util.Random;



/**
 * The radio puzzle: a tuner slider with four stops and a knob on the right. Click a stop (or press Left/Right) to
 * move the slider, then click the knob (or press E) to lock that stop in. Lock in the eight stops shown by the painting
 * in the right order and the static clears; a wrong stop makes the radio crackle and the order starts again.
 */
public final class RadioView implements View {
    private static final int W = Screen.PAGE_W;
    private static final int[] SX = {146, 174, 202, 230};
    private static final Color[] STATIC = {Pal.c(0x5c4c4a), Pal.c(0x7b665f), Pal.c(0x9c867c), Pal.c(0xc0a69a)};
    private static final Color CREAM = Pal.c(0xe8dcb8);

    private final Radio radio; private final Random rnd = new Random();
    private double pos = SX[0], t, crackleT; private final Note note = new Note(); private boolean done;

    public RadioView(Radio radio) { this.radio = radio; pos = SX[radio.dial().getStop()]; }
    @Override public boolean done() { return done; }
    private void say(String m) { note.say(m, 2.6); }
    private static Rectangle stopRect(int i) { return new Rectangle(SX[i] - 14, 50, 28, 34); }
    private static final int KX = 216, KY = 122, KR = 11;

    private void tune(int stop) {
        if (radio.isSolved() || stop < 0 || stop >= Dial.STOPS || stop == radio.dial().getStop()) return;
        radio.use("dial", String.valueOf(stop));
        Sound.play("radio_dial");
    }
    private void lock() {
        boolean was = radio.isSolved();
        String m = radio.use("knob", "");
        if (radio.crackled()) { crackleT = 0.6; Sound.play("radio_crackle"); }
        else if (!was && radio.isSolved()) Sound.play("radio_music");     // the static (a loop in Session) stops by itself
        else if (!was) Sound.play("radio_dial");
        say(m);
    }

    @Override public void update(double dt, Input in) {
        t += dt; note.tick(dt); if (crackleT > 0) crackleT -= dt;
        if (in.tapBack()) { done = true; return; }
        if (in.tapLeft()) tune(radio.dial().getStop() - 1);
        if (in.tapRight()) tune(radio.dial().getStop() + 1);
        if (in.tapAct()) lock();
        if (in.clicked()) {
            for (int i = 0; i < Dial.STOPS; i++) if (stopRect(i).contains(in.mx(), in.my())) tune(i);
            if (Math.hypot(in.mx() - KX, in.my() - KY) <= KR + 2) lock();
        }
        pos += (SX[radio.dial().getStop()] - pos) * Math.min(1, dt * 14);
    }

    @Override public void render(Graphics2D g) {
        Backdrop.draw(g, Backdrop.RADIO_FLOOR);
        g.setFont(Fx.SMALL);
        int ox = crackleT > 0 ? (int) (Math.sin(t * 90) * 2) : 0;       // the radio shakes while it crackles
        g.translate(ox, 0);
        drawBody(g);
        drawSpeaker(g);
        drawDial(g);
        drawLamps(g);
        drawKnobs(g);
        g.translate(-ox, 0);
        Fx.text(g, "Pick a stop, then lock it in (E or the knob).", 6, 12, Pal.PAGE_INK);
        Fx.text(g, radio.isSolved() ? "The static has cleared." : "Locked in: " + radio.progress() + " of " + Radio.SECRET.length, 6, 24, Pal.PAGE_INK);
        Fx.escHint(g, W, 172, Pal.PAGE_INK);
        note.draw(g, W);
    }

    private void drawBody(Graphics2D g) { Sprites.draw(g, "radio_body", 36, 34); }

    /** The speaker grille: static while the radio is unsolved, music notes once it is. */
    private void drawSpeaker(Graphics2D g) {
        if (radio.isSolved()) {
            g.setColor(Pal.c(0xf0d890));
            for (int i = 0; i < 4; i++) {
                int nx = 60 + i * 15, ny = 112 - (int) (((t * 20 + i * 18) % 60));
                g.fillOval(nx, ny, 7, 5); g.fillRect(nx + 6, ny - 9, 1, 10);
            }
        } else {
            int level = crackleT > 0 ? 5 : 2;
            for (int y = 52; y < 128; y += 2) for (int k = 0; k < level; k++) {
                g.setColor(STATIC[rnd.nextInt(STATIC.length)]);
                g.fillRect(52 + rnd.nextInt(64), y, 2 + rnd.nextInt(5), 1);
            }
        }
        g.setColor(new Color(0, 0, 0, 120)); for (int y = 52; y < 130; y += 4) g.fillRect(50, y, 70, 1);
    }

    /** The frequencies on the dial and the red needle. */
    private void drawDial(Graphics2D g) {
        for (int i = 0; i < Dial.STOPS; i++) Fx.textC(g, String.valueOf(Dial.frequencyOf(i)), SX[i], 84, Pal.c(0x4a3a30));
        Sprites.draw(g, "radio_needle", (int) Math.round(pos) - 2, 53);
    }

    /** One lamp per locked-in stop. */
    private void drawLamps(Graphics2D g) {
        for (int i = 0; i < Radio.SECRET.length; i++)
            Sprites.draw(g, radio.isSolved() ? "radio_lamp_done" : i < radio.progress() ? "radio_lamp_on" : "radio_lamp_off", 133 + i * 12, 97);
    }

    /** The knobs are part of the radio's sprite; this names the one that locks in. */
    private void drawKnobs(Graphics2D g) { Fx.textC(g, "LOCK", KX, KY + 22, CREAM); }
}
