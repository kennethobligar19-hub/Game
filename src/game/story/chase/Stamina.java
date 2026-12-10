package game.story.chase;

import game.media.Sound;

/**
 * The sprint's stamina bar: it drains while Shift is held and the MC moves, refills otherwise, and when it runs out the MC is winded
 * (walk only) until part of it is back.
 * ENCAPSULATION: the seconds left and the winded flag are private; Chase asks update() and reads fraction() and winded().
 * DSA: one countdown with a hysteresis (empty = winded, winded until WIND_BACK of the bar is back).
 */
final class Stamina {
    static final double FULL = 2.5, REFILL = 0.6, WIND_BACK = 0.4;   // seconds of sprint; refilled a second; winded until this part is back

    private double left = FULL;
    private boolean winded;

    /** One tick. Returns true when the MC really sprints this tick. */
    boolean update(double dt, boolean shiftHeld, boolean moving) {
        boolean sprinting = shiftHeld && moving && !winded && left > 0;
        if (sprinting) left -= dt; else left = Math.min(FULL, left + REFILL * dt);
        if (left <= 0 && !winded) { left = 0; winded = true; sprinting = false; Sound.play("winded"); }   // that tick is a walk already
        if (winded && left >= WIND_BACK * FULL) winded = false;
        return sprinting;
    }

    void refill() { left = FULL; winded = false; }
    /** 0..1 */
    double fraction() { return left / FULL; }
    boolean winded() { return winded; }
}
