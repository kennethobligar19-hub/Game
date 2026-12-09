package game.ui.hud;

import game.ui.fx.Pal;

import game.Sound;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * The MC's hearts while something can hit the MC (the chase, the boss fight), and how the screen reacts to a hit:
 * a hit costs a heart, shakes the screen, flashes it white and plays `player_hurt`; then the MC blinks and is safe for a moment.
 * ENCAPSULATION: the hearts and the timers are private; the scene calls hit(), tick(), refill(), and the game panel asks
 * shakeX(), shakeY(), flash(), blinkedOut().   COMPOSITION: story/Chase and story/boss/BossFight each HAVE one.
 */
public final class Hurt {
    private static final double SAFE = 1.2;                              // seconds the MC is safe after a hit
    private static final double SHAKE_TIME = 0.35, SHAKE_PX = 3, FLASH_TIME = 0.25;
    private static final int FLASH_PEAK = 110;
    private static final String[] HEART = {".OO.OO.", "OxxOxxO", "OxxxxxO", ".OxxxO.", "..OxO..", "...O..."};

    private final int max;
    private int hearts;
    private double safe, clock;
    private double shakeT, shakeLen = 1, shakePx, flashT, flashLen = 1;
    private int flashPeak;

    public Hurt(int max) { this.max = max; hearts = max; }

    /** One tick: the timers run down. */
    public void tick(double dt) {
        clock += dt;
        if (safe > 0) safe -= dt;
        if (shakeT > 0) shakeT -= dt;
        if (flashT > 0) flashT -= dt;
    }

    /** A hit: true if it cost a heart (not while the MC is still safe from the last one). */
    public boolean hit() {
        if (safe > 0 || hearts <= 0) return false;
        hearts--;
        safe = SAFE;
        Sound.play("player_hurt");
        shake(SHAKE_TIME, SHAKE_PX);
        flash(FLASH_TIME, FLASH_PEAK);
        return true;
    }

    public int hearts() { return hearts; }
    public boolean out() { return hearts <= 0; }
    public boolean safe() { return safe > 0; }
    /** All the hearts back, not safe any more (a round or a phase starts again). */
    public void refill() { hearts = max; safe = 0; }

    public void shake(double secs, double px) { shakeT = shakeLen = secs; shakePx = px; }
    public void flash(double secs, int peak) { flashT = flashLen = secs; flashPeak = peak; }
    public int shakeX() { return shakeT > 0 ? (int) Math.round(Math.sin(clock * 90) * shakePx * shakeT / shakeLen) : 0; }
    public int shakeY() { return shakeT > 0 ? (int) Math.round(Math.cos(clock * 70) * shakePx * shakeT / shakeLen) : 0; }
    /** A white flash over the room, 0 - 255, fading out. */
    public int flash() { return flashT > 0 ? (int) (flashPeak * flashT / flashLen) : 0; }
    /** The MC blinks while the MC is safe: true on the ticks the MC is not drawn. */
    public boolean blinkedOut() { return safe > 0 && ((int) (clock * 14)) % 2 == 0; }

    /** The hearts, in SCREEN coordinates, left to right from (x, y); the one just lost blinks. */
    public void drawHearts(Graphics2D g, int x, int y) {
        for (int i = 0; i < max; i++) {
            boolean full = i < hearts || (safe > 0 && i == hearts && ((int) (clock * 10)) % 2 == 0);
            heart(g, x + i * 10, y, full ? Pal.LIGHT : Pal.INK);
        }
    }

    private static void heart(Graphics2D g, int x, int y, Color c) {
        for (int j = 0; j < HEART.length; j++) {
            for (int i = 0; i < HEART[j].length(); i++) {
                char ch = HEART[j].charAt(i);
                if (ch == '.') continue;
                g.setColor(ch == 'O' ? Pal.DARK : c);
                g.fillRect(x + i, y + j, 1, 1);
            }
        }
    }
}
