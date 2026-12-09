package game.story.scenes;

import game.story.Script;

import game.Sound;
import game.entity.Actor;
import game.ui.hud.DialogueBox;
import game.ui.fx.Fx;
import game.Images;
import game.ui.Input;
import game.ui.fx.Pal;
import game.ui.Screen;
import game.world.Direction;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * The two endings, one for each choice at the front door (ui/hud/ChoiceBox, engine/Session). Each is a short scene on the whole screen;
 * when it ends, GameFlow goes back to the title menu.
 *   - LEAVE_IT (leave the truth behind): the OUTSIDE of the apartment building at dusk (res/images/ending/apartment.png, made by
 *     tools/MakeEndingArt) with the MC's mother waiting by its door. She turns to the MC and says three lines (APT_1 to APT_3).
 *   - LEAK_IT (let the truth out): a newspaper page laid out like a clipping circled in red pen: a black banner with the headline
 *     (only the truth about the father), a subhead, the photo (res/images/endgame/picture.png, the placeholder photo) and a typewriter
 *     column, with columns of small newspaper text around it. The red pen circles it. Below the circle, smaller, comes the news
 *     that the mother is dead. It is drawn here (palette colours).
 * The newspaper's words are DRAFT constants below (the team can change them).
 *
 * ENCAPSULATION: the clock and the pieces are private; GameFlow calls update(), draw() and done().
 * DSA: a timeline (one clock, Fx.crossed for the sounds); the pen circle is a parametric ellipse with a wobble, drawn up to the
 * clock's progress; the smaller item comes in by ordered dithering (the Bayer matrix) over a picture of it drawn once.
 * COMPOSITION: HAS a DialogueBox (the mother's lines), an Actor (the mother) and the pictures.
 */
public final class Ending {
    public enum Kind { LEAVE_IT, LEAK_IT }

    // the newspaper's words (DRAFT)
    public static final String HEADLINE = "TRUTH REVEALED", SUBHEAD = "The 'Encounter' Was a Killing!";
    public static final String[] STORY = {"Leaked papers show", "the 'encounter' that", "ended a man's life", "years ago was staged.", "", "Police have been", "sent a copy."};
    public static final String ITEM_HEAD = "WIDOW FOUND DEAD IN HER APARTMENT";
    public static final String ITEM_LINE = "Police say she lived alone. She was the wife of the man in this story.";

    private static final double FADE_IN = 1.5, FADE_OUT = 1.5, HOLD_AFTER = 1.6;
    private static final double TURN_AT = 1.9, TALK_AT = 2.6;                                  // the outside of the apartment
    private static final double HEAD_AT = 1.0, CIRCLE_AT = 2.4, CIRCLE_DRAW = 1.4, ITEM_AT = 5.0, ITEM_DITHER = 1.6, NEWS_END = 12.5;   // the newspaper
    private static final int W = Screen.TOTAL_W, H = Screen.VIEW_H;
    private static final int BOX_X = 52, BOX_Y = 6, BOX_W = 248, BOX_H = 140;                   // the circled article
    private static final int ITEM_X = 20, ITEM_Y = 162, ITEM_W = 312, ITEM_H = 28;             // the mother's item, under the circle
    private static final Color PAGE = Pal.c(0xac958b), PANEL = Pal.c(0xd5b9aa), BARS = Pal.c(0x917a70), RULE = Pal.c(0x7b665f),
            INK = Pal.c(0x281f1f), BANNER = Pal.c(0x140e0c), PEN = Pal.SIREN_RED;
    private static final Font BANNER_FONT = new Font(Font.MONOSPACED, Font.BOLD, 20), SUB_FONT = new Font(Font.MONOSPACED, Font.BOLD, 11);

    private final Kind kind;
    private double t, outT = -1;
    private final BufferedImage outside = Images.loadOrBlank("res/images/ending/apartment.png", 320, 192);
    private final BufferedImage photo = Images.loadOrBlank("res/images/endgame/picture.png", 90, 90);
    private final BufferedImage mamaSheet = Images.load("res/images/npc/mother_walk.png");
    private final Actor mama = new Actor(mamaSheet, 155, 146);                                  // at the foot of the steps, her feet on the pavement
    private final DialogueBox box = new DialogueBox();
    private boolean talked;
    private BufferedImage page, item;                                                          // the newspaper's page and the item, drawn once

    public Ending(Kind kind) { this.kind = kind; mama.face(Direction.NORTH); }

    public Kind kind() { return kind; }
    public boolean done() { return outT >= FADE_OUT; }
    /** The line on screen now (null between lines), for the tests. */
    public String line() { return box.text(); }

    public void update(double dt, Input in) {
        Sound.music(kind == Kind.LEAVE_IT ? "music/present_room" : null);
        Sound.endFrame();
        t += dt;
        if (outT >= 0) { outT += dt; return; }
        if (kind == Kind.LEAVE_IT) apartment(dt, in); else newspaper(dt, in);
    }

    private void apartment(double dt, Input in) {
        if (Fx.crossed(t, dt, TURN_AT)) mama.face(Direction.SOUTH);                            // she was watching the door; she sees the MC
        if (!talked && t >= TALK_AT) { box.show(Script.beat("APT_1")); talked = true; }
        if (talked && (in.tapAct() || in.clicked())) box.skip();
        box.tick(dt);
        if (talked && box.idle()) { if (t >= lastLineEnd(dt)) outT = 0; }
    }

    private double idleSince = -1;
    /** The time the last line ended plus a pause (the scene then fades out). */
    private double lastLineEnd(double dt) { if (idleSince < 0) idleSince = t; return idleSince + HOLD_AFTER; }

    private void newspaper(double dt, Input in) {
        if (Fx.crossed(t, dt, HEAD_AT)) Sound.play("boss_paper");
        if (Fx.crossed(t, dt, ITEM_AT)) Sound.play("boss_paper", 0.6);
        boolean skip = t > ITEM_AT + ITEM_DITHER && (in.tapAct() || in.clicked());
        if (t >= NEWS_END || skip) outT = 0;
    }

    // ------------------------------------------------------------------ drawing (screen coordinates, 352 x 192)
    public void draw(Graphics2D g) {
        g.setColor(Color.BLACK); g.fillRect(0, 0, W, H);
        if (kind == Kind.LEAVE_IT) drawApartment(g); else drawNewspaper(g);
        double dark = outT >= 0 ? outT / FADE_OUT : Math.max(0, 1 - t / FADE_IN);
        if (dark > 0) { g.setColor(new Color(0, 0, 0, Fx.darkAlpha(dark))); g.fillRect(0, 0, W, H); }
    }

    private void drawApartment(Graphics2D g) {
        Graphics2D ag = (Graphics2D) g.create();
        ag.translate((W - 320) / 2, 0);
        ag.drawImage(outside, 0, 0, null);
        mama.draw(ag);
        box.draw(ag, true);
        ag.dispose();
    }

    private void drawNewspaper(Graphics2D g) {
        if (page == null) page = drawPage();
        g.drawImage(page, 0, 0, null);
        if (t >= HEAD_AT) drawArticle(g);
        drawPen(g, Math.max(0, Math.min(1, (t - CIRCLE_AT) / CIRCLE_DRAW)));
        if (t >= ITEM_AT) {                                                                     // below the circle, smaller: the mother
            if (item == null) item = drawItem();
            double p = Math.min(1, (t - ITEM_AT) / ITEM_DITHER);
            g.drawImage(dithered(item, p), ITEM_X, ITEM_Y, null);
        }
    }

    /** The page behind everything: columns of small grey text (bars, not words) and the empty panel where the article goes. */
    private static BufferedImage drawPage() {
        BufferedImage im = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setColor(PAGE); g.fillRect(0, 0, W, H);
        long seed = 7;
        for (int col = 0; col < 3; col++) {                                                      // left, right, and the strip along the bottom
            int x0 = col == 0 ? 3 : col == 1 ? 308 : 0, x1 = col == 0 ? 46 : col == 1 ? 349 : W - 1;
            int y0 = col == 2 ? 150 : 0;
            for (int y = y0; y < H; y += 5) {
                int x = x0;
                while (x < x1) {
                    seed = seed * 6364136223846793005L + 1442695040888963407L;
                    int len = 3 + (int) ((seed >>> 33) % 9);
                    g.setColor(BARS); g.fillRect(x, y, Math.min(len, x1 - x), 2);
                    x += len + 2;
                }
            }
        }
        g.setColor(RULE); g.fillRect(48, 0, 1, H); g.fillRect(304, 0, 1, H); g.fillRect(0, 150, W, 1);
        g.setColor(PANEL); g.fillRect(BOX_X, BOX_Y, BOX_W, BOX_H);
        g.setColor(RULE); g.drawRect(BOX_X, BOX_Y, BOX_W - 1, BOX_H - 1);
        g.dispose();
        return im;
    }

    /** The circled article: the black banner with the headline, the subhead, the photo and the typewriter column. */
    private void drawArticle(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(BANNER); g.fillRect(BOX_X + 4, BOX_Y + 5, BOX_W - 8, 28);
        g.setFont(BANNER_FONT);
        Fx.plain(g, HEADLINE, BOX_X + BOX_W / 2.0 - Fx.width(g, HEADLINE) / 2, BOX_Y + 26, PANEL);
        g.setFont(SUB_FONT);
        Fx.plain(g, SUBHEAD, BOX_X + 10, BOX_Y + 52, INK);
        int px = BOX_X + 10, py = BOX_Y + 62;                                                   // the photo in a pale frame
        g.setColor(PAGE); g.fillRect(px, py, 80, 80);
        g.setColor(RULE); g.drawRect(px, py, 79, 79);
        g.drawImage(photo, px + 4, py + 4, 72, 72, null);
        g.setFont(Fx.SMALL);
        int right = BOX_X + BOX_W - 10, y = BOX_Y + 70;
        for (String row : STORY) { Fx.plain(g, row, right - Fx.width(g, row), y, INK); y += 11; }
    }

    /** The red pen: a hand-drawn loop round the article that starts to overlap itself, drawn as far as `p` (0..1). */
    private void drawPen(Graphics2D g, double p) {
        if (p <= 0) return;
        double cx = BOX_X + BOX_W / 2.0, cy = BOX_Y + BOX_H / 2.0 - 1, rx = BOX_W / 2.0 + 48, ry = BOX_H / 2.0 + 14;
        double from = Math.toRadians(-140), sweep = Math.toRadians(400) * p;
        Path2D path = new Path2D.Double();
        for (double a = 0; a <= sweep; a += Math.toRadians(3)) {
            double th = from + a, k = 1 + 0.012 * Math.sin(3 * th) + 0.007 * a / Math.PI;
            double c = Math.cos(th), s = Math.sin(th);                                          // a squarish oval (power 3.2), as a hand draws it round a box
            double x = cx + Math.signum(c) * Math.pow(Math.abs(c), 2 / 3.2) * rx * k, y = cy + Math.signum(s) * Math.pow(Math.abs(s), 2 / 3.2) * ry * (k + 0.015 * Math.cos(2 * th));
            if (a == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        Graphics2D pg = (Graphics2D) g.create();
        pg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pg.setColor(PEN); pg.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        pg.draw(path);
        pg.dispose();
    }

    /** The smaller item under the circle, drawn once on a clear picture: its own pale box, a heading and one line. */
    private BufferedImage drawItem() {
        BufferedImage im = new BufferedImage(ITEM_W, ITEM_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(PANEL); g.fillRect(0, 0, ITEM_W, ITEM_H);
        g.setColor(RULE); g.drawRect(0, 0, ITEM_W - 1, ITEM_H - 1);
        g.setFont(Fx.SMALL);
        int y = 12;
        for (String r : Fx.wrap(g, ITEM_HEAD, ITEM_W - 12)) { Fx.plain(g, r, 6, y, INK); y += 9; }
        g.setFont(Fx.TINY);
        for (String r : Fx.wrap(g, ITEM_LINE, ITEM_W - 12)) { Fx.plain(g, r, 6, y + 3, INK); y += 7; }
        g.dispose();
        return im;
    }

    /** `src` with only the pixels the Bayer matrix lets through at this progress (0..1): a dither coming in. */
    private static BufferedImage dithered(BufferedImage src, double p) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int limit = (int) Math.round(p * 16);
        for (int y = 0; y < src.getHeight(); y++)
            for (int x = 0; x < src.getWidth(); x++)
                if (Fx.BAYER[y & 3][x & 3] < limit) out.setRGB(x, y, src.getRGB(x, y));
        return out;
    }
}
