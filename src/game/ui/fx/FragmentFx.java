package game.ui.fx;

import game.ui.Icons;
import game.ui.hud.InventoryPanel;
import game.ui.Screen;

import game.Sound;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;

/**
 * The animation of a memory fragment going to the player. A burst of light at the middle of the play area where the fragment
 * appears, it hangs there with sparkles and its name, then arcs across to its slot in the bag and lands with a flash.
 * Pixel-art safe: dimming, burst, sparkles and trail are single opaque pixels in palette colours
 * (checker patterns, no transparency); the fragment is drawn at 1:1.
 *
 * Phases (seconds): burst 0 - 0.6, hang 0.6 - 2.0, fly 2.0 - 2.9, land flash 2.9 - 3.3. `arrived()` is true from the moment it lands.
 */
public final class FragmentFx {
    private static final double BURST = 0.6, HANG = 2.0, FLY = 2.9, END = 3.3;
    private static final int TRAIL_LENGTH = 16;
    /** The landing tink, higher for each fragment (MakeSounds pitches them from frag_land_1). */
    private static final String[] LAND_SOUNDS = {"frag_land_1", "frag_land_2", "frag_land_3", "frag_land_4"};
    private static final int CX = Screen.VIEW_W / 2, CY = Screen.VIEW_H / 2 - 6;
    private static BufferedImage dense, sparse;

    private final int index, number, total;
    private final String name, source, icon;
    private final double tx, ty;                       // where it lands: the middle of its slot in the bag
    private double t;
    private final ArrayDeque<int[]> trail = new ArrayDeque<>();

    /** `number` of `total`: how many fragments the player has once this one lands (1 for the first they get, whichever puzzle it came from). */
    public FragmentFx(int index, int number, int total, String icon, String source, int slot) {
        this.index = index; this.number = number; this.total = total; this.icon = icon; this.source = source;
        this.name = "Memory fragment " + number + " of " + total;
        Point c = InventoryPanel.slotCenter(slot); tx = c.x; ty = c.y;
        if (dense == null) {
            dense = new BufferedImage(Screen.VIEW_W, Screen.VIEW_H, BufferedImage.TYPE_INT_ARGB);
            sparse = new BufferedImage(Screen.VIEW_W, Screen.VIEW_H, BufferedImage.TYPE_INT_ARGB);
            int dark = Pal.DARK.getRGB();
            for (int y = 0; y < Screen.VIEW_H; y++) for (int x = 0; x < Screen.VIEW_W; x++) {
                if (((x + y) & 1) == 0) dense.setRGB(x, y, dark);
                if ((x & 1) == 0 && (y & 1) == 0) sparse.setRGB(x, y, dark);
            }
        }
    }

    /** One tick, with the sound of each phase as it begins: the burst, the flight, the landing. */
    public void update(double dt) {
        if (t == 0) Sound.play("frag_burst");
        t += dt;
        if (Fx.crossed(t, dt, HANG)) Sound.play("frag_fly");
        if (Fx.crossed(t, dt, FLY)) Sound.play(LAND_SOUNDS[Math.max(0, Math.min(number, LAND_SOUNDS.length) - 1)]);
    }
    /** It hangs in the middle with its sparkles (the shimmer loop plays). */
    public boolean hanging() { return t >= BURST && t < HANG; }
    public boolean arrived() { return t >= FLY; }
    public boolean finished() { return t >= END; }

    private static double ease(double u) { u = Fx.clamp(u, 0, 1); return u * u * (3 - 2 * u); }

    /** Where the fragment is now (centre of its sprite). */
    private double[] pos() {
        if (t < HANG) return new double[]{CX, CY + Math.round(Math.sin(t * 4) * 2)};
        double u = ease((t - HANG) / (FLY - HANG));
        double x0 = CX, y0 = CY, x1 = tx, y1 = ty, cx = (x0 + x1) / 2 + 10, cy = Math.min(y0, y1) - 46;   // an arc that bows upwards
        double a = (1 - u) * (1 - u), b = 2 * (1 - u) * u, c = u * u;
        return new double[]{a * x0 + b * cx + c * x1, a * y0 + b * cy + c * y1};
    }

    public void render(Graphics2D g) {
        Shape old = g.getClip();
        g.setClip(0, 0, Screen.TOTAL_W, Screen.VIEW_H);
        drawDim(g);
        drawBurst(g);
        double[] p = pos();
        if (t >= HANG && t < FLY) drawTrail(g, p);
        if (t < FLY) drawFragment(g, p);
        else drawLandFlash(g);
        g.setClip(old);
    }

    /** The screen dims (checker, no transparency) while the fragment appears and hangs, then lets go as it flies. */
    private void drawDim(Graphics2D g) {
        if (t < HANG) g.drawImage(t < BURST ? dense : sparse, 0, 0, null);
        else if (t < HANG + 0.3) g.drawImage(sparse, 0, 0, null);
    }

    /** A ring of light that grows out from the middle. */
    private void drawBurst(Graphics2D g) {
        if (t >= BURST + 0.25) return;
        double r = t / (BURST + 0.25) * 46;
        g.setColor(t < BURST * 0.5 ? Pal.LIGHT : Pal.GOLD);
        for (int k = 0; k < 56; k++) {
            double a = k * Math.PI * 2 / 56;
            int px = (int) Math.round(CX + Math.cos(a) * r), py = (int) Math.round(CY + Math.sin(a) * r);
            if (((px + py) & 1) == 0) g.fillRect(px, py, 1, 1);
        }
    }

    /** Single pixels left behind along the path while it flies. */
    private void drawTrail(Graphics2D g, double[] p) {
        trail.addFirst(new int[]{(int) Math.round(p[0]), (int) Math.round(p[1])});
        while (trail.size() > TRAIL_LENGTH) trail.removeLast();
        int k = 0;
        for (int[] q : trail) { if ((k & 1) == 0) { g.setColor(k < 6 ? Pal.LIGHT : Pal.GOLD); g.fillRect(q[0], q[1], 1, 1); } k++; }
    }

    /** The glass piece itself, with sparkles and its caption while it hangs. */
    private void drawFragment(Graphics2D g, double[] p) {
        BufferedImage spr = Icons.img(icon);
        if (t < HANG) drawSparkles(g, p);
        g.drawImage(spr, (int) Math.round(p[0]) - spr.getWidth() / 2, (int) Math.round(p[1]) - spr.getHeight() / 2, null);
        if (t >= BURST && t < HANG) drawCaption(g);
    }

    private void drawSparkles(Graphics2D g, double[] p) {
        for (int k = 0; k < 6; k++) {
            double a = t * 3.2 + k * Math.PI / 3, r = 17 + Math.sin(t * 5 + k) * 3;
            int px = (int) Math.round(p[0] + Math.cos(a) * r), py = (int) Math.round(p[1] + Math.sin(a) * r * 0.7);
            g.setColor(k % 2 == 0 ? Pal.LIGHT : Pal.GOLD);
            g.fillRect(px, py, 1, 1);
            if ((int) (t * 8 + k) % 3 == 0) { g.fillRect(px - 1, py, 3, 1); g.fillRect(px, py - 1, 1, 3); }   // a small star
        }
    }

    /** Its name, where it is from, and one square per fragment (filled for the ones the player has, counting this one). */
    private void drawCaption(Graphics2D g) {
        g.setFont(Fx.SMALL);
        Fx.textC(g, name, CX, CY + 24, Pal.LIGHT);
        Fx.textC(g, "from " + source, CX, CY + 34, Fx.PALE);
        int x0 = CX - (total * 8 - 3) / 2;
        for (int k = 0; k < total; k++) {
            g.setColor(Pal.DARK); g.fillRect(x0 + k * 8 - 1, CY + 40, 7, 7);
            g.setColor(k < number ? Pal.GOLD : Pal.c(0x5c4c4a)); g.fillRect(x0 + k * 8, CY + 41, 5, 5);
            if (k < number) { g.setColor(Pal.LIGHT); g.fillRect(x0 + k * 8, CY + 41, 2, 1); }
        }
    }

    /** Landed: a checker flash on its slot that fades away. */
    private void drawLandFlash(Graphics2D g) {
        Rectangle r = new Rectangle((int) tx - 13, (int) ty - 13, 26, 26);
        int mod = t < FLY + 0.15 ? 2 : 4;
        Fx.checker(g, r.x, r.y, r.width, r.height, mod);
    }
}
