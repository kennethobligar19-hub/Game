package game.ui.fx;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * The gentle dream atmosphere, applied on top of a finished frame (room + player).
 * ENCAPSULATION: timing and noise state are private; GamePanel only calls tick() and apply().
 * Everything is subtle on purpose so the house stays easy to see and play in:
 *  - sway:   a very slow, tiny sideways drift (max 1 px)
 *  - fog:    one faint mist layer
 *  - light:  the room is softly dimmed towards the edges, with a wide, steady pool of light around the player
 *  - glitch: a short, small tear about every 30-60 seconds
 * The chase turns it up round by round (setIntensity 1 - 3): more sway, more glitches, and a faint red tint over everything.
 * Tuning knobs are the constants below.
 */
public class NightmareFx {
    // ---- tuning knobs ----
    private static final int   AMBIENT_ALPHA = 105;    // 0 = fully lit room, 255 = black. Edges of the screen get this much.
    private static final int   LIGHT_RADIUS  = 150;    // size of the clear pool around the player (screen pixels at 1x)
    private static final double SWAY         = 0.9;    // sideways drift in pixels (0 = off)
    private static final int   FOG_ALPHA     = 22;     // 0 = no fog
    private static final int   GLITCH_MIN    = 1800;   // frames between glitches (60 fps -> 30 s)
    private static final int   GLITCH_RANGE  = 1800;
    private static final int   GLITCH_SHIFT  = 3;      // max sideways tear in pixels
    private static final double SWAY_PER_STEP = 1.2;   // each chase step adds this much to the sway (x SWAY) ...
    private static final double GLITCH_PER_STEP = 1.5; // ... and makes the glitches this much more frequent
    private static final int   TINT_PER_STEP = 12;     // ... and adds this much red tint (alpha)

    private final int w, h;
    private final Random rnd = new Random(7);
    private final BufferedImage fog;
    private final BufferedImage light;      // precomputed pool of light (dark outside, clear in the middle)
    private int t = 0;
    private double intensity;                // 0 = the gentle dream; 1 - 3 = the chase rounds
    private int glitchLeft = 0;
    private int nextGlitch = GLITCH_MIN;
    private int[] glitchShift = new int[0];

    public NightmareFx(int w, int h) {
        this.w = w; this.h = h;
        fog = makeFog(256, 64, 11, 4);
        light = makeLight();
    }

    /** 0 = the gentle dream; the chase sets 1, 2 or 3 for its rounds. */
    public void setIntensity(double v) { intensity = v; }

    public void tick() {
        t++;
        if (glitchLeft > 0) glitchLeft--;
        else if (--nextGlitch <= 0) {
            glitchLeft = 3 + rnd.nextInt(3);
            nextGlitch = (int) ((GLITCH_MIN + rnd.nextInt(GLITCH_RANGE)) / (1 + intensity * GLITCH_PER_STEP));
            glitchShift = new int[h];
            for (int y = 0; y < h; y += 6) {
                int s = rnd.nextInt(4) == 0 ? rnd.nextInt(GLITCH_SHIFT * 2 + 1) - GLITCH_SHIFT : 0;
                for (int k = 0; k < 6 && y + k < h; k++) glitchShift[y + k] = s;
            }
        }
    }

    /** frame = the room and player drawn at VIEW size; (px,py) = player centre in screen pixels. */
    public void apply(Graphics2D g, BufferedImage frame, int px, int py) {
        // 1) sway + glitch, drawn in 2-pixel strips (cheap)
        for (int y = 0; y < h; y += 2) {
            int off = (int) Math.round(Math.sin(t * 0.012 + y * 0.05) * SWAY * (1 + intensity * SWAY_PER_STEP));
            if (glitchLeft > 0 && y < glitchShift.length) off += glitchShift[y];
            g.drawImage(frame, off, y, off + w, y + 2, 0, y, w, y + 2, null);
        }
        // 2) faint fog
        if (FOG_ALPHA > 0) {
            int x = -(t / 4) % fog.getWidth();
            int y = 70 + (int) (Math.sin(t * 0.008) * 8);
            for (int xx = x - fog.getWidth(); xx < w; xx += fog.getWidth()) g.drawImage(fog, xx, y, null);
        }
        // 3) soft dimming: the light pool is stamped at the player, the rest of the screen gets the ambient shade
        int lx = px - light.getWidth() / 2, ly = py - light.getHeight() / 2;
        g.drawImage(light, lx, ly, null);
        g.setColor(new Color(11, 7, 16, AMBIENT_ALPHA));
        if (ly > 0) g.fillRect(0, 0, w, ly);
        if (ly + light.getHeight() < h) g.fillRect(0, ly + light.getHeight(), w, h - (ly + light.getHeight()));
        int top = Math.max(0, ly), bot = Math.min(h, ly + light.getHeight());
        if (lx > 0) g.fillRect(0, top, lx, bot - top);
        if (lx + light.getWidth() < w) g.fillRect(lx + light.getWidth(), top, w - (lx + light.getWidth()), bot - top);
        // 4) the chase: a faint red tint over the whole picture
        if (intensity > 0) { g.setColor(new Color(70, 0, 16, (int) (intensity * TINT_PER_STEP))); g.fillRect(0, 0, w, h); }
    }

    /** Built once: ambient shade at the edge, fading to fully clear in the middle (banded, so it stays pixel-art). */
    private BufferedImage makeLight() {
        int s = LIGHT_RADIUS * 2;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D d = img.createGraphics();
        d.setComposite(AlphaComposite.Src);
        d.setPaint(new RadialGradientPaint(LIGHT_RADIUS, LIGHT_RADIUS, LIGHT_RADIUS,
                new float[]{0f, 0.35f, 1f},
                new Color[]{new Color(11, 7, 16, 0), new Color(11, 7, 16, 0), new Color(11, 7, 16, AMBIENT_ALPHA)}));
        d.fillRect(0, 0, s, s);
        d.dispose();
        // quantise alpha into 6 bands so there is no smooth gradient
        for (int y = 0; y < s; y++) for (int x = 0; x < s; x++) {
            int a = img.getRGB(x, y) >>> 24;
            int q = Math.round(a / (float) AMBIENT_ALPHA * 6) * AMBIENT_ALPHA / 6;
            img.setRGB(x, y, (Math.min(255, q) << 24) | 0x0b0710);
        }
        return img;
    }

    /** Hard-edged dithered mist (one faint alpha level), loops sideways with no seam. */
    private BufferedImage makeFog(int fw, int fh, int seed, int cell) {
        Random r = new Random(seed);
        int gw = fw / cell + 2, gh = fh / cell + 2;
        double[][] n = new double[gw][gh];
        for (int i = 0; i < gw; i++) for (int j = 0; j < gh; j++) n[i][j] = r.nextDouble();
        for (int j = 0; j < gh; j++) n[gw - 2][j] = n[0][j];
        BufferedImage img = new BufferedImage(fw, fh, BufferedImage.TYPE_INT_ARGB);
        int rgb = new Color(200, 190, 215, FOG_ALPHA).getRGB();
        for (int y = 0; y < fh; y++) for (int x = 0; x < fw; x++) {
            double fx = (double) x / cell, fy = (double) y / cell;
            int ix = (int) fx, iy = (int) fy; double ax = fx - ix, ay = fy - iy;
            double v = n[ix][iy] * (1 - ax) * (1 - ay) + n[ix + 1][iy] * ax * (1 - ay)
                     + n[ix][iy + 1] * (1 - ax) * ay + n[ix + 1][iy + 1] * ax * ay;
            double m = (v - 0.5) * 2.2 * Math.sin(Math.PI * y / fh);
            if (m > game.ui.fx.Fx.BAYER[y % 4][x % 4] / 16.0) img.setRGB(x, y, rgb);
        }
        return img;
    }
}
