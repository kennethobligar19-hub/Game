package tuktok.scene;

import tuktok.gfx.Assets;

import tuktok.core.Settings;

import java.awt.*;
import java.awt.image.BufferedImage;

/** Full-screen painted backgrounds for cutscenes and the title screen. */
public final class Backdrops {
    private Backdrops() {}

    public static void paint(String key, Graphics2D g, double t) {
        switch (key) {
            case "rain": rain(g, t); break;
            case "strobe": strobe(g, t); break;
            case "warm": warm(g, t); break;
            case "knock": knockDoor(g, t); break;
            case "dust": dust(g, t); break;
            case "glow": glow(g, t); break;
            case "dawn": dawn(g, t); break;
            default: g.setColor(Color.BLACK); g.fillRect(0, 0, 320, 180);
        }
    }
    private static void rain(Graphics2D g, double t) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x070a18), 0, 180, new Color(0x1a1830)));
        g.fillRect(0, 0, 320, 180);
        g.setColor(new Color(0x050309)); g.fillRect(0, 138, 320, 42);
        // house silhouette
        int[] hx = {96, 96, 160, 224, 224, 210, 210, 110, 110};
        int[] hy = {138, 92, 58, 92, 138, 138, 100, 100, 138};
        g.setColor(new Color(0x0b0812)); g.fillPolygon(hx, hy, hx.length);
        boolean lit = (int) (t * 3) % 9 != 0;
        g.setColor(lit ? new Color(0xf0c060) : new Color(0x3a2a18)); g.fillRect(124, 106, 14, 14); g.fillRect(182, 106, 14, 14);
        g.setColor(new Color(0x0b0812)); g.fillRect(130, 106, 2, 14); g.fillRect(188, 106, 2, 14);
        g.setColor(new Color(0x1a1018)); g.fillRect(150, 112, 20, 26);
        for (int i = 0; i < 90; i++) {
            double x = (i * 37) % 330, y = (i * 53 + t * (150 + (i % 5) * 20)) % 190;
            g.setColor(new Color(150, 170, 220, 70)); g.drawLine((int) x, (int) y, (int) x - 2, (int) y + 8);
        }
        double ph = t % 8.0;
        if (ph < 0.2 && !Settings.calm()) { g.setColor(new Color(220, 230, 255, (int) (120 * (1 - ph / 0.2)))); g.fillRect(0, 0, 320, 180); }
    }
    private static void strobe(Graphics2D g, double t) {
        g.setColor(new Color(0x08040c)); g.fillRect(0, 0, 320, 180);
        boolean red = Settings.calm() || (int) (t * 5) % 2 == 0;       // no strobing when flashing is reduced
        g.setColor(new Color(red ? 255 : 40, 40, red ? 40 : 255, Settings.calm() ? 35 : 70)); g.fillRect(0, 0, 320, 180);
        g.drawImage(Assets.img("door"), 110, 30, 100, 100, null);
        g.setColor(new Color(0, 0, 0, 150)); g.fillRect(0, 0, 320, 180);
        for (int i = 0; i < 3; i++) { g.setColor(new Color(0, 0, 0)); g.fillRect(60 + i * 90, 90, 22, 70); g.fillOval(62 + i * 90, 76, 18, 18); }
    }
    private static void warm(Graphics2D g, double t) {
        g.setColor(new Color(0x2a1c1c)); g.fillRect(0, 0, 320, 180);
        g.setColor(new Color(0x4a3022)); g.fillRect(0, 120, 320, 60);
        g.setPaint(new RadialGradientPaint(160, 90, 150, new float[]{0f, 1f}, new Color[]{new Color(255, 210, 130, 90), new Color(0, 0, 0, 0)}));
        g.fillRect(0, 0, 320, 180);
        BufferedImage a = Assets.set("player").get(0, 0), b = Assets.set("mother").get(0, 0);
        g.drawImage(a, 110, 66, a.getWidth() * 4, a.getHeight() * 4, null);
        g.drawImage(b, 150, 66, b.getWidth() * 4, b.getHeight() * 4, null);
    }
    private static void knockDoor(Graphics2D g, double t) {
        g.setColor(Color.BLACK); g.fillRect(0, 0, 320, 180);
        int pulse = (t % 2.0) < 0.15 ? 5 : 0;
        g.drawImage(Assets.img("door"), 120 - pulse, 40 - pulse, 80 + 2 * pulse, 80 + 2 * pulse, null);
        g.setColor(new Color(0, 0, 0, 170)); g.fillRect(0, 0, 320, 180);
        g.setColor(new Color(255, 90, 168, 80 + (int) (50 * Math.sin(t * 6)))); g.fillRect(124, 122, 72, 2);
    }
    private static void glow(Graphics2D g, double t) {
        g.setColor(new Color(0x1a0f0c)); g.fillRect(0, 0, 320, 180);
        g.setPaint(new RadialGradientPaint(160, 80, 170, new float[]{0f, 1f}, new Color[]{new Color(255, 200, 120, 130), new Color(0, 0, 0, 0)}));
        g.fillRect(0, 0, 320, 180);
        for (int i = 0; i < 40; i++) {
            double x = (i * 53 + t * (4 + i % 5)) % 320, y = (i * 37 - t * (6 + i % 7) + 400) % 180;
            g.setColor(new Color(255, 225, 170, 60 + (i % 4) * 25)); g.fillRect((int) x, (int) y, 2, 2);
        }
    }
    /** Morning after the rain: the house at sunrise, and two small figures walking out together. */
    private static void dawn(Graphics2D g, double t) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x2a3a6a), 0, 138, new Color(0xf0a070)));
        g.fillRect(0, 0, 320, 180);
        double rise = Math.min(1, t / 8.0);
        int sy = (int) (130 - 40 * rise);
        g.setPaint(new RadialGradientPaint(250, sy, 70, new float[]{0f, 1f}, new Color[]{new Color(255, 230, 160, 150), new Color(255, 200, 120, 0)}));
        g.fillRect(0, 0, 320, 180);
        g.setColor(new Color(0xffe8b0)); g.fillOval(240, sy - 10, 20, 20);
        // the ground sits higher than in the rain picture, so the two walkers stay above the caption box
        g.setColor(new Color(0x2a1c24)); g.fillRect(0, 118, 320, 62);
        int[] hx = {96, 96, 160, 224, 224, 210, 210, 110, 110};
        int[] hy = {118, 72, 38, 72, 118, 118, 80, 80, 118};
        g.setColor(new Color(0x3a2a34)); g.fillPolygon(hx, hy, hx.length);
        g.setColor(new Color(0x4a3440)); g.fillRect(110, 80, 100, 38);                 // the front wall, in the morning light
        g.setColor(new Color(0x2a1c24)); g.fillRect(151, 94, 18, 24);                  // the open front door
        g.setColor(new Color(0xf0c060)); g.fillRect(124, 86, 14, 14); g.fillRect(182, 86, 14, 14);
        g.setColor(new Color(0x3a2a34)); g.fillRect(130, 86, 2, 14); g.fillRect(188, 86, 2, 14);
        // Mama and me, walking out of the door together
        double walk = Math.min(70, t * 6);
        BufferedImage a = Assets.set("player").get(2, 1 + (int) (t * 4) % 3), b = Assets.set("mother").get(2, 1 + (int) (t * 4 + 1) % 3);
        g.drawImage(b, (int) (150 + walk), 120 - b.getHeight() * 2, b.getWidth() * 2, b.getHeight() * 2, null);
        g.drawImage(a, (int) (166 + walk), 120 - a.getHeight() * 2, a.getWidth() * 2, a.getHeight() * 2, null);
    }
    private static void dust(Graphics2D g, double t) {
        g.setColor(Color.BLACK); g.fillRect(0, 0, 320, 180);
        for (int i = 0; i < 40; i++) {
            double x = (i * 61 + t * 6) % 320, y = 180 - ((i * 29 + t * (8 + i % 7)) % 190);
            g.setColor(new Color(255, 90, 168, 50 + (i % 4) * 20)); g.fillRect((int) x, (int) y, 2, 2);
        }
    }
}
