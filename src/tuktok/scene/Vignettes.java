package tuktok.scene;

import tuktok.gfx.Assets;

import java.awt.*;
import java.awt.image.BufferedImage;

/** Small animated paintings shown when a memory fragment is recovered (all drawn in code, no external art). */
final class Vignettes {
    private Vignettes() {}
    static final int X = 50, Y = 14, W = 220, H = 100;

    private static void person(Graphics2D g, String set, int dir, int frame, double x, double y, double s) {
        BufferedImage im = Assets.set(set).get(dir, frame);
        g.drawImage(im, (int) x, (int) y, (int) (im.getWidth() * s), (int) (im.getHeight() * s), null);
    }
    private static void rect(Graphics2D g, int x, int y, int w, int h, int rgb) { g.setColor(new Color(rgb)); g.fillRect(x, y, w, h); }
    private static void tint(Graphics2D g, int rgb, int a) { g.setColor(new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, a)); g.fillRect(X, Y, W, H); }

    static void paint(Graphics2D g0, int id, double t) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setClip(X, Y, W, H);
        switch (id) {
            case 1: one(g, t); break;
            case 2: two(g, t); break;
            case 3: three(g, t); break;
            case 4: four(g, t); break;
            case 5: five(g, t); break;
            default: six(g, t); break;
        }
        // soft dark edge
        for (int i = 0; i < 10; i++) { g.setColor(new Color(0, 0, 0, 22)); g.drawRect(X + i, Y + i, W - 1 - 2 * i, H - 1 - 2 * i); }
        g.dispose();
        g0.setColor(new Color(0xd8c8e8)); g0.drawRect(X - 1, Y - 1, W + 1, H + 1);
    }

    private static void one(Graphics2D g, double t) {
        rect(g, X, Y, W, 60, 0x5a3a2c); rect(g, X, Y + 60, W, 40, 0x7a5644);
        rect(g, X + 20, Y + 12, 30, 30, 0x2a1c14); rect(g, X + 22, Y + 14, 26, 26, 0x6a8ab0);
        g.setColor(new Color(255, 220, 150, 40)); g.fillOval(X + 90, Y + 4, 100, 70);
        // Papa sways from side to side with me on his shoulders, bouncing a little with each step.
        double sway = Math.sin(t * 1.7) * 8, bounce = -Math.abs(Math.sin(t * 3.4)) * 3;
        double fx = X + 80 + sway, fy = Y + 44 + bounce;
        g.setColor(new Color(0, 0, 0, 60)); g.fillOval((int) fx + 4, Y + 94, 34, 7);                // shadow stays on the floor
        double wave = Math.sin(t * 6) * 3;
        // my arms, thrown up in the air (behind my head)
        for (int side = 0; side < 2; side++) {
            int ax = (int) fx + (side == 0 ? 1 : 34), ay = (int) fy - 38 + (int) (side == 0 ? wave : -wave);
            g.setColor(new Color(0x140e1c)); g.fillRect(ax - 1, ay - 1, 8, 17);
            g.setColor(new Color(0x3f7f8a)); g.fillRect(ax, ay + 5, 6, 10);
            g.setColor(new Color(0xd9a77a)); g.fillRect(ax, ay, 6, 6);
        }
        person(g, "child", 0, 0, fx + 2.5, fy - 27, 2.3);                                              // sitting on his shoulders
        person(g, "father", 0, 0, fx, fy, 2.6);
        for (int side = 0; side < 2; side++) {                                                       // little legs dangling over his chest
            double sw = Math.sin(t * 3.4 + 0.6) * 2.5;
            int lx = (int) fx + (side == 0 ? 4 : 30), ly = (int) fy + 19 + (int) (side == 0 ? sw : -sw);
            g.setColor(new Color(0x140e1c)); g.fillRect(lx - 1, ly - 1, 9, 17);
            g.setColor(new Color(0x2a3050)); g.fillRect(lx, ly, 7, 11);
            g.setColor(new Color(0x161616)); g.fillRect(lx, ly + 11, 7, 4);
        }
        person(g, "mother", 1, 0, X + 160, Y + 42 + Math.sin(t * 3.4 + 1.2) * 1.2, 2.5);
        tint(g, 0xe8a050, 38);
    }
    private static void two(Graphics2D g, double t) {
        rect(g, X, Y, W, H, 0x3a2418); rect(g, X, Y + 70, W, 30, 0x5a3a2c);
        rect(g, X + 8, Y + 14, 34, 34, 0x20140e); rect(g, X + 10, Y + 16, 30, 30, 0x101830);
        rect(g, X + 22, Y + 28, 5, 14, 0x050308); rect(g, X + 22, Y + 25, 5, 5, 0x050308);
        rect(g, X + 22, Y + 27, 1, 1, 0xff5aa8); rect(g, X + 25, Y + 27, 1, 1, 0xff5aa8);
        person(g, "father", 0, 0, X + 60, Y + 28, 2); person(g, "mother", 0, 0, X + 108, Y + 28, 2); person(g, "child", 0, 0, X + 156, Y + 40, 2.3);
        rect(g, X + 48, Y + 62, 150, 12, 0x8a5d3f); rect(g, X + 48, Y + 62, 150, 2, 0xb07a58);
        for (int i = 0; i < 3; i++) rect(g, X + 66 + i * 48, Y + 63, 14, 4, 0xe8e4dc);
        g.setColor(new Color(255, 200, 120, 60 + (int) (20 * Math.sin(t * 9)))); g.fillOval(X + 112, Y + 48, 12, 12);
        tint(g, 0xe8a050, 28);
    }
    private static void three(Graphics2D g, double t) {
        rect(g, X, Y, W, H, 0x1e2230); rect(g, X, Y + 72, W, 28, 0x2c2a34);
        rect(g, X + 150, Y + 10, 44, 46, 0x15151f); rect(g, X + 153, Y + 13, 38, 40, 0x0c1426);
        boolean on = (int) (t * 2) % 5 != 0;
        rect(g, X + 168, Y + 30, 7, 20, 0x030206); rect(g, X + 168, Y + 24, 7, 7, 0x030206);
        if (on) { rect(g, X + 169, Y + 27, 2, 2, 0xff5aa8); rect(g, X + 173, Y + 27, 2, 2, 0xff5aa8); }
        person(g, "mother", 2, 0, X + 70, Y + 30, 3.2);
        g.drawImage(Assets.img("recorder"), X + 112, Y + 66, 32, 32, null);
        g.setColor(new Color(255, 255, 255, 120)); g.drawOval(X + 112, Y + 18, 20 + (int) (4 * Math.sin(t * 3)), 12); // whisper bubble
        tint(g, 0x4060c0, 30);
    }
    private static void four(Graphics2D g, double t) {
        rect(g, X, Y, W, H, 0x14101c);
        Polygon cone = new Polygon(new int[]{X + 120, X + 80, X + 180}, new int[]{Y + 18, Y + 100, Y + 100}, 3);
        g.setColor(new Color(255, 220, 130, 40)); g.fill(cone);
        rect(g, X + 40, Y + 70, 110, 14, 0x8a5d3f); rect(g, X + 40, Y + 84, 110, 16, 0x5a3a27);
        person(g, "father", 0, 0, X + 90, Y + 36, 3);
        rect(g, X + 160, Y + 84, 34, 6, 0x6a4a34); rect(g, X + 168, Y + 80 - (int) (2 * Math.sin(t * 4)), 20, 4, 0x8a5d3f);
        rect(g, X + 172, Y + 84, 12, 5, 0xe8e4dc);
        rect(g, X + 118, Y + 12, 5, 6, 0xf8e8a0);
        tint(g, 0x202040, 40);
    }
    private static void five(Graphics2D g, double t) {
        rect(g, X, Y, W, H, 0x6a4a34); rect(g, X, Y + 70, W, 30, 0x4a3022);
        person(g, "father", 0, 0, X + 60, Y + 30, 3.2); person(g, "mother", 0, 0, X + 140, Y + 24, 3.2);
        g.setColor(new Color(255, 220, 150, 50)); g.fillOval(X + 40, Y + 10, 140, 80);
        g.setColor(Color.BLACK);
        for (int x = X; x < X + W; x += 17) g.fillRect(x, Y, 12, H);                  // closet slats
        g.fillRect(X, Y, W, 10); g.fillRect(X, Y + H - 12, W, 12);
        g.setColor(Color.WHITE); g.fillRect(X + 100, Y + 90, 2, 3); g.fillRect(X + 112, Y + 90, 2, 3); // my eyes
        if ((t % 2.4) < 0.18 && !tuktok.core.Settings.calm()) { g.setColor(new Color(255, 90, 168, 110)); g.fillRect(X, Y, W, H); }
    }
    private static void six(Graphics2D g, double t) {
        if (t > 4.15) { rect(g, X, Y, W, H, 0x000000); if (t > 5.0) { g.setColor(new Color(60, 56, 70)); g.fillRect(X + 108, Y + 50, 4, 1); } return; }
        rect(g, X, Y, W, H, 0x0c0a14);
        BufferedImage door = Assets.img("door");
        g.drawImage(door, X + 70, Y + 8, 80, 80, null);
        boolean red = tuktok.core.Settings.calm() || (int) (t * 4) % 2 == 0;
        g.setPaint(new GradientPaint(0, Y + 100, new Color(red ? 255 : 40, 40, red ? 40 : 255, 150), 0, Y + 60, new Color(0, 0, 0, 0)));
        g.fillRect(X, Y + 60, W, 40);
        g.setColor(new Color(red ? 255 : 60, 60, red ? 60 : 255)); g.fillRect(X + 70, Y + 86, 80, 2);
        int sh = (int) (Math.sin(t * 40) * (t % 1.0 < 0.25 ? 3 : 0));
        person(g, "mother", 3, 0, X + 40 + sh, Y + 38, 3); person(g, "father", 3, 0, X + 140, Y + 30, 3.2);
        g.setColor(new Color(0, 0, 0, 120)); g.fillRect(X, Y, W, H);
        if (t > 4.0) { g.setColor(tuktok.core.Settings.calm() ? new Color(90, 90, 100) : Color.WHITE); g.fillRect(X, Y, W, H); }
    }
}
