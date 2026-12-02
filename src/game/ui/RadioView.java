package game.ui;

import game.ui.Fx;
import game.ui.Input;
import game.puzzle.Inventory;
import game.puzzle.radio.Dial;
import game.puzzle.radio.Radio;

import java.awt.*;
import java.util.Random;

/**
 * The radio puzzle: a tuner slider with four stops and a knob on the right. Click a stop (or press Left/Right) to
 * move the slider, then click the knob (or press E) to lock that stop in. Lock in the eight stops shown by the painting
 * in the right order and the static clears; a wrong stop makes the radio crackle and the order starts again.
 */
public final class RadioView implements View {
    private static final int W = Screen.PAGE_W, H = Screen.PAGE_H;
    private static final int[] SX = {146, 174, 202, 230};
    private static final Color[] STATIC = {Pal.c(0x5c4c4a), Pal.c(0x7b665f), Pal.c(0x9c867c), Pal.c(0xc0a69a)};
    private static final Color WOOD = Pal.c(0x7a4a2a), WOOD_L = Pal.c(0x9a6a3e), OUT = Pal.c(0x2a1e24), CREAM = Pal.c(0xe8dcb8);

    private final Radio radio; private final Inventory inv; private final Random rnd = new Random();
    private double pos = SX[0], t, crackleT, msgT; private String msg; private boolean done;

    public RadioView(Radio radio, Inventory inv) { this.radio = radio; this.inv = inv; pos = SX[radio.dial().getStop()]; }
    @Override public boolean done() { return done; }
    private void say(String m) { msg = m; msgT = 2.6; }
    private static Rectangle stopRect(int i) { return new Rectangle(SX[i] - 14, 50, 28, 34); }
    private static final int KX = 216, KY = 122, KR = 11;

    private void tune(int stop) {
        if (radio.isSolved() || stop < 0 || stop >= Dial.STOPS) return;
        radio.use("dial", String.valueOf(stop));
    }
    private void lock() {
        boolean was = radio.isSolved();
        String m = radio.use("knob", "");
        if (radio.crackled()) crackleT = 0.6;
        if (!was && radio.isSolved()) inv.addNote("Radio solved: the static cleared.");
        say(m);
    }

    @Override public void update(double dt, Input in) {
        t += dt; if (msgT > 0) msgT -= dt; if (crackleT > 0) crackleT -= dt;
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
        int ox = crackleT > 0 ? (int) (Math.sin(t * 90) * 2) : 0;
        g.translate(ox, 0);
        // the radio's body
        g.setColor(OUT); g.fillRoundRect(36, 34, 216, 112, 10, 10);
        g.setColor(WOOD); g.fillRoundRect(39, 37, 210, 106, 8, 8);
        g.setColor(WOOD_L); g.fillRect(42, 40, 204, 2);
        // speaker grille with the static (or the music)
        g.setColor(OUT); g.fillRect(48, 48, 74, 84);
        g.setColor(Pal.c(0x3a2a22)); g.fillRect(50, 50, 70, 80);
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
        // the dial window with the four stops
        g.setColor(OUT); g.fillRect(128, 48, 112, 40);
        g.setColor(CREAM); g.fillRect(130, 50, 108, 36);
        g.setColor(Pal.c(0x6a5a50)); g.fillRect(SX[0], 70, SX[3] - SX[0], 1);
        for (int i = 0; i < Dial.STOPS; i++) {
            g.fillRect(SX[i], 64, 1, 12);
            String f = String.valueOf(Dial.frequencyOf(i));
            Fx.textC(g, f, SX[i], 84, Pal.c(0x4a3a30));
        }
        g.setColor(Pal.c(0xc03030)); g.fillRect((int) Math.round(pos) - 1, 54, 3, 24);
        // lamps: one per locked-in stop
        for (int i = 0; i < Radio.SECRET.length; i++) {
            int x = 138 + i * 12;
            g.setColor(OUT); g.fillOval(x - 5, 97, 10, 10);
            g.setColor(radio.isSolved() ? Pal.c(0xd5b9aa) : (i < radio.progress() ? Pal.c(0xf0b040) : Pal.c(0x3a2a22))); g.fillOval(x - 4, 98, 8, 8);
        }
        // knobs: the left one is only for show, the right one locks in
        g.setColor(OUT); g.fillOval(146 - 11, KY - 11, 22, 22);
        g.setColor(Pal.c(0x5a3a22)); g.fillOval(146 - 9, KY - 9, 18, 18); g.setColor(WOOD_L); g.fillRect(145, KY - 8, 2, 7);
        g.setColor(OUT); g.fillOval(KX - KR, KY - KR, KR * 2, KR * 2);
        g.setColor(Pal.c(0xc8a850)); g.fillOval(KX - KR + 2, KY - KR + 2, KR * 2 - 4, KR * 2 - 4);
        g.setColor(Pal.c(0x6a5020)); g.fillRect(KX - 1, KY - KR + 3, 2, 8);
        Fx.textC(g, "LOCK", KX, KY + 22, CREAM);
        g.translate(-ox, 0);
        Fx.text(g, "Pick a stop, then lock it in (E or the knob).", 6, 12, Pal.c(0xc8c0d4));
        Fx.text(g, radio.isSolved() ? "The static has cleared." : "Locked in: " + radio.progress() + " of " + Radio.SECRET.length, 6, 24, Pal.c(0xc8c0d4));
        Fx.text(g, "Esc: back", W - 6 - Fx.width(g, "Esc: back"), 172, Pal.c(0xc8c0d4));
        if (msgT > 0 && msg != null) Fx.textWrapC(g, msg, W / 2.0, 177, W - 16, true, Pal.LIGHT);
    }
}
