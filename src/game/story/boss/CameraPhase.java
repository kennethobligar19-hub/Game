package game.story.boss;

import game.Sound;
import game.entity.Player;
import game.ui.fx.Pal;
import game.world.Room;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * INHERITANCE: phase 1 of the boss fight is a BossPhase. The photo: the camera looks for the MC (stealth).
 *
 * A viewfinder frame drifts over the room toward the MC, a little slower than the MC walks. While the middle of the MC is inside it,
 * a charge fills; when it is full the camera flashes and the MC loses a heart. Out of the frame the charge drains again.
 * The dark patches on the floor hide the MC: the frame cannot see the MC in one, and it only searches around where it last saw the MC;
 * after LOSE_AFTER s of that it gives up and wanders back to the top of the room (it sees the MC again the moment the MC steps out).
 * The photo lies at BossFight.SPOTS[0]; the MC sneaks there from patch to patch and carries it back (slower, so it catches up).
 * ENCAPSULATION: the frame, the charge and the dazzle are private; tests read charge() only.
 */
final class CameraPhase extends BossPhase {
    /** The dark patches that hide the MC: x, y, w, h (room px). */
    static final int[][] DARK_PATCHES = {{88, 156, 28, 22}, {40, 128, 28, 22}, {84, 100, 28, 22}, {150, 118, 28, 22}, {176, 150, 28, 22}, {240, 100, 28, 22}};
    private static final int FW = 64, FH = 48;                     // the frame's size
    private static final double CREEP = 70;                        // px a second the frame moves (the MC walks 109, carrying 82)
    private static final double SEARCH = 40;                       // px it sweeps either way around where it last saw the MC
    private static final double LOSE_AFTER = 1.5;                  // hidden this long (s) and it gives up, and drifts back to the top of the room
    private static final double HOME_X = 160, HOME_Y = 56;
    private static final double CHARGE = 1.0, DRAIN = 1.0;         // seconds to fill the charge in the frame / to drain it out of it
    private static final double DAZZLE = 0.9;                      // after a flash the frame stands still this long
    private static final int FLASH_PEAK = 170;

    private double fx, fy;                                         // the middle of the frame
    private double seenX, seenY;                                   // where it last saw the MC
    private double charge, dazzled, hiddenT;                       // hiddenT: how long the MC has been out of sight

    CameraPhase(BossFight fight) { super(fight); }

    @Override
    void reset() {
        fx = HOME_X; fy = HOME_Y; hiddenT = 0;
        seenX = BossFight.START_X; seenY = BossFight.START_Y;
        charge = 0; dazzled = 0;
    }

    /** How full the flash is, 0 - 1. */
    double charge() { return charge; }

    /** Is the MC standing in one of the dark patches? */
    static boolean hidden(Player p) {
        Rectangle b = p.getBounds();
        for (int[] d : DARK_PATCHES) if (new Rectangle(d[0], d[1], d[2], d[3]).contains(b.getCenterX(), b.getCenterY())) return true;
        return false;
    }

    @Override
    void update(double dt, double clock, Player p, Room room) {
        Rectangle b = p.getBounds();
        boolean hidden = hidden(p);
        if (!hidden) { seenX = b.getCenterX(); seenY = b.getCenterY(); }
        dazzled -= dt;
        hiddenT = hidden ? hiddenT + dt : 0;
        if (dazzled <= 0) {                                        // it goes for the MC, or searches around where the MC vanished
            boolean gaveUp = hiddenT >= LOSE_AFTER;                // it has lost the MC: back to wandering at the top
            double tx = gaveUp ? HOME_X + Math.sin(clock * 0.7) * SEARCH : hidden ? seenX + Math.sin(clock * 1.3) * SEARCH : seenX;
            double ty = gaveUp ? HOME_Y + Math.cos(clock * 0.5) * SEARCH * 0.3 : hidden ? seenY + Math.cos(clock * 0.9) * SEARCH * 0.6 : seenY;
            double dx = tx - fx, dy = ty - fy, d = Math.hypot(dx, dy), step = Math.min(d, CREEP * dt);
            if (d > 0) { fx += dx / d * step; fy += dy / d * step; }
            fx = Math.max(FW / 2.0, Math.min(320 - FW / 2.0, fx));
            fy = Math.max(32 + FH / 2.0, Math.min(192 - FH / 2.0, fy));
        }
        boolean framed = !hidden && dazzled <= 0 && frame().contains(b.getCenterX(), b.getCenterY());
        if (framed) {
            if (charge == 0) Sound.play("boss_flash_charge");
            charge += dt / CHARGE;
        } else {
            charge = Math.max(0, charge - dt / DRAIN);
        }
        if (charge >= 1) {                                         // click: the flash
            charge = 0; dazzled = DAZZLE;
            Sound.play("boss_flash");
            fight.hit(p);
            fight.hurt().flash(0.35, FLASH_PEAK);                  // (after the hit, so the big flash is the one you see)
            fight.hurt().shake(0.25, 2);
        }
    }

    @Override
    String tip(Player p, boolean carrying) {
        if (charge > 0.15) return "TIP_NOW_SEEN";
        return carrying ? "TIP_HIDE_BACK" : "TIP_HIDE";
    }

    private Rectangle frame() { return new Rectangle((int) Math.round(fx - FW / 2.0), (int) Math.round(fy - FH / 2.0), FW, FH); }

    /** The dark patches: a dense dither of the darkest colour. */
    @Override
    void drawUnder(Graphics2D g, double clock) {
        g.setColor(Pal.DARK);
        for (int[] d : DARK_PATCHES) {
            for (int y = 0; y < d[3]; y++)
                for (int x = 0; x < d[2]; x++) {
                    boolean edge = x == 0 || y == 0 || x == d[2] - 1 || y == d[3] - 1;
                    if (!edge || (x + y) % 2 == 0) g.fillRect(d[0] + x, d[1] + y, 1, 1);
                }
        }
    }

    /** The viewfinder: corner brackets, a dotted edge, a dot in the middle, and the charge as a bar under it. */
    @Override
    void drawOver(Graphics2D g, double clock, Player p) {
        Rectangle r = frame();
        boolean blink = charge > 0 && ((int) (clock * (6 + charge * 14))) % 2 == 0;
        g.setColor(blink ? Pal.GOLD : Pal.LIGHT);
        int c = 8;
        int[][] corners = {{r.x, r.y, 1, 1}, {r.x + r.width - 1, r.y, -1, 1}, {r.x, r.y + r.height - 1, 1, -1}, {r.x + r.width - 1, r.y + r.height - 1, -1, -1}};
        for (int[] k : corners)
            for (int i = 0; i < c; i++) { g.fillRect(k[0] + i * k[2], k[1], 1, 1); g.fillRect(k[0], k[1] + i * k[3], 1, 1); }
        g.setColor(Pal.MID);
        for (int x = r.x + c + 2; x < r.x + r.width - c - 2; x += 4) { g.fillRect(x, r.y, 1, 1); g.fillRect(x, r.y + r.height - 1, 1, 1); }
        for (int y = r.y + c + 2; y < r.y + r.height - c - 2; y += 4) { g.fillRect(r.x, y, 1, 1); g.fillRect(r.x + r.width - 1, y, 1, 1); }
        int mx = r.x + r.width / 2, my = r.y + r.height / 2;
        g.setColor(Pal.LIGHT);
        g.fillRect(mx - 2, my, 5, 1); g.fillRect(mx, my - 2, 1, 5);
        if (charge > 0) {
            int w = (int) Math.round((r.width - 8) * Math.min(1, charge));
            g.setColor(Pal.DARK); g.fillRect(r.x + 4, r.y + r.height + 2, r.width - 8, 3);
            g.setColor(Pal.GOLD); g.fillRect(r.x + 4, r.y + r.height + 3, w, 1);
        }
    }
}
