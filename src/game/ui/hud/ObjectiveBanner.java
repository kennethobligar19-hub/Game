package game.ui.hud;

import game.ui.fx.Pal;
import game.ui.fx.Fx;

import java.awt.*;
import java.util.List;

/**
 * The "NEW OBJECTIVE" notice: a dark banner that slides in from the left edge, shows the room it is for and its short
 * question under a gold rule, and has a thin gold bar that runs down while it waits. It slides back out at the end.
 * ENCAPSULATION: the text and the clock are private; Session calls show(), tick() and draw().
 * DSA: a countdown timer drives the slide and the fade through an easing curve (time left -> position and alpha).
 */
public final class ObjectiveBanner {
    private static final double TOTAL = 7, EDGE = 0.6;            // seconds on screen; seconds spent sliding in and out
    private static final int W = 180, PAD = 8;
    private static final Color BOX = new Color(0x0b, 0x07, 0x10, 215), RULE = new Color(0xb3, 0x9d, 0x7d, 90), DIM = Pal.c(0x786c6c);
    private String room, title;
    private double left;                                           // seconds still to show

    /** A new objective: the banner starts again from the left edge. */
    public void show(String room, String title) { this.room = room; this.title = title; left = TOTAL; }
    /** Counts down (Session only calls this while the banner can be seen). */
    public void tick(double dt) { if (left > 0) left -= dt; }
    public boolean visible() { return left > 0 && title != null; }

    /** 0 -> 1 while sliding in, 1 while resting, 1 -> 0 while sliding out. */
    private double presence() {
        double in = Math.min(1, (TOTAL - left) / EDGE), out = Math.min(1, left / EDGE);
        return Math.min(ease(in), ease(out));
    }
    private static double ease(double t) { double u = 1 - Fx.clamp(t, 0, 1); return 1 - u * u * u; }      // fast at first, soft landing

    /** Draws the banner with its top left corner at (x, y). */
    public void draw(Graphics2D g, int x, int y) {
        if (!visible()) return;
        Graphics2D og = (Graphics2D) g.create();
        og.setFont(Fx.SMALL);
        double p = presence();
        List<String> lines = Fx.wrap(og, title, W - PAD - 14);
        int h = 20 + lines.size() * Fx.LINE + 8;
        int px = x - (int) ((W + 6) * (1 - p));                    // slides in from off the left edge
        og.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, p * 1.2))));

        og.setColor(BOX); og.fillRect(px, y, W, h);
        og.setColor(Pal.GOLD); og.fillRect(px, y, 2, h);                              // the gold edge
        diamond(og, px + PAD + 3, y + 8, 3, Pal.GOLD);
        Fx.text(og, "NEW OBJECTIVE", px + PAD + 10, y + 11, Fx.GOLD);
        double hw = Fx.width(og, "NEW OBJECTIVE");
        if (room != null && PAD + 10 + hw + 10 + Fx.width(og, room) < W - 6)           // the room, right aligned, if it fits
            Fx.text(og, room, px + W - 6 - Fx.width(og, room), y + 11, DIM);
        og.setColor(RULE); og.fillRect(px + PAD, y + 16, W - PAD - 6, 1);
        for (int i = 0; i < lines.size(); i++) Fx.text(og, lines.get(i), px + PAD + 2, y + 27 + i * Fx.LINE, Fx.PALE);

        int barW = (int) ((W - PAD - 6) * Fx.clamp(left / TOTAL, 0, 1));              // the time bar runs down along the bottom
        og.setColor(new Color(0xb3, 0x9d, 0x7d, 40)); og.fillRect(px + PAD, y + h - 4, W - PAD - 6, 1);
        og.setColor(Pal.GOLD); og.fillRect(px + PAD, y + h - 4, barW, 1);
        og.dispose();
    }

    /** A small filled diamond centred on (cx, cy), r pixels from the middle to each point. */
    public static void diamond(Graphics2D g, int cx, int cy, int r, Color c) {
        g.setColor(c);
        g.fillPolygon(new int[]{cx, cx + r, cx, cx - r}, new int[]{cy - r, cy, cy + r, cy}, 4);
    }
}
