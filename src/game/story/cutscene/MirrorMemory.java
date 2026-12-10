package game.story.cutscene;

import game.story.art.Figures;
import game.ui.Icons;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import game.ui.views.Backdrop;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * The bathroom mirror's memory, seen in the glass itself: the same wooden mirror as the puzzle, close up. First the reflection is
 * only the MC, moving as the MC moves; then it ripples and shows another day. The child sits with their hair down while Tatay ties
 * it up with the blue tie; a message comes; surprised, he turns aside to get his phone, says he has to go, and walks out of the picture. The glass
 * twists, mists over, and is left with the piece of the memory and a riddle for the next puzzle.
 * Everything is the game's own sprites at 3x, as in the puzzle: the child is the MC's sheet made smaller with the bun let down, Tatay's smile and
 * surprise are a few pixels painted over his face, and the hands that move are cut out of his own sprite.
 * ABSTRACTION: a shot names a beat ("the message arrives"); only this class knows what that looks like.
 * ENCAPSULATION: all that is kept between frames is private: where his hands are and the last picture, so a new beat starts from them.
 * DSA: the beat is drawn into a buffer, then copied to the glass row by row, each row slid along a sine wave (the ripple).
 */
public final class MirrorMemory {
    private MirrorMemory() { }

    /** The beats, in the order they are seen. OFF = the mirror is not on screen. */
    public static final int OFF = 0, SELF = 1, CHANGING = 2, HAIR_DOWN = 3, TYING = 4, TIED = 5, MESSAGE = 6, TURNED = 7,
            TELLING = 8, LEAVING = 9, TWISTING = 10, MISTED = 11, RIDDLE = 12;

    /** What is written on the glass at the end: the next puzzle is the shadow on the kitchen table, then the water. */
    private static final String[] RIDDLE_LINES = {
        "Where we ate, a shadow sits alone.",
        "Show it this light and watch it flee,",
        "then pour till eight stands on its own,",
        "and what was kept will be your key."};
    public static final double TWIST = 3.0;                                 // seconds the memory takes to twist away into mist
    private static final double TYPE_PER_S = 28;                     // letters of the riddle written each second

    /** The glass, on the 320x192 play area: the same size and place as in the puzzle (ui/views/MirrorView: 100 x 118 at 94,12 on the page). */
    private static final int GW = 100, GH = 118, GX = Screen.PAGE_X + 94, GY = Screen.PAGE_Y + 12;
    private static final int K = 3;                                  // the people are drawn at 3x, as the puzzle draws the MC
    /** The middle of the child, sitting in front, and of Tatay, standing right behind them so his arms need not stretch. */
    private static final int CHILD_MID = GW / 2, DAD_MID = GW / 2;
    private static final int TATAY_X = DAD_MID - 8 * K, TATAY_Y = 4, SEAT = 103;
    /** Where the MC stands in the glass at the start: where the puzzle's reflection stands. */
    private static final int SELF_Y = 11;

    private static final Color SLEEVE = new Color(0x7a6448), SLEEVE_EDGE = new Color(0x2e261e), INK = new Color(0x140e0c),
            PALE = new Color(0xd5b9aa), WOOD = new Color(0x7d553a), WOOD_DARK = new Color(0x43291a);

    private static final int FW = 16, FH = 32;
    // the child sitting: head and shoulders over the feet (Figures.crouch), hair down, tied up, and turned to watch him go
    private static final BufferedImage CHILD_SHEET_DOWN = Figures.child(hairDown(Figures.MC));
    private static final BufferedImage CHILD_DOWN = Figures.crouch(CHILD_SHEET_DOWN);
    private static final BufferedImage CHILD_TIED = Figures.crouch(Figures.CHILD);
    private static final BufferedImage CHILD_WATCHING = Figures.crouch(Figures.CHILD.getSubimage(0, 2 * FH, FW, FH));
    private static final BufferedImage TATAY = Figures.TATAY.getSubimage(0, 0, FW, FH);
    private static final BufferedImage TATAY_SMILING = smiling(TATAY);
    private static final BufferedImage TATAY_SURPRISED = surprised(TATAY);

    // his front frames without the hanging arms (they are drawn posed), and the two hands cut from the sprite itself
    private static final BufferedImage BODY = armless(TATAY), BODY_SMILING = armless(TATAY_SMILING), BODY_SURPRISED = armless(TATAY_SURPRISED);
    private static final BufferedImage HAND_L = TATAY.getSubimage(1, 20, 3, 3), HAND_R = TATAY.getSubimage(12, 20, 3, 3);
    /** Where his hands hang in the sprite (glass pixels). */
    private static final double[] REST_L = {TATAY_X + 2.5 * K, TATAY_Y + 21.5 * K}, REST_R = {TATAY_X + 13.5 * K, TATAY_Y + 21.5 * K};
    private static final double MOVE = 0.45;                         // seconds a hand takes to reach its new place
    private static final double BLEND = 0.3;                         // seconds one beat dissolves into the next

    private static final BufferedImage glass = new BufferedImage(GW, GH, BufferedImage.TYPE_INT_ARGB);
    private static final BufferedImage before = new BufferedImage(GW, GH, BufferedImage.TYPE_INT_ARGB);
    private static final double[] left = REST_L.clone(), right = REST_R.clone(), leftFrom = REST_L.clone(), rightFrom = REST_R.clone();
    private static int last = OFF;

    static void draw(Graphics2D g0, int beat, double t) {
        if (beat == OFF) return;
        if (beat != last) changeTo(beat);
        Graphics2D g = (Graphics2D) g0.create();
        g.setClip(0, 0, Screen.VIEW_W, Screen.VIEW_H);
        fill(g, Color.BLACK, 0, 0, Screen.VIEW_W, Screen.VIEW_H);
        Graphics2D page = (Graphics2D) g.create();
        page.translate(Screen.PAGE_X, Screen.PAGE_Y);
        Backdrop.draw(page, Backdrop.BATHROOM);
        page.dispose();
        fill(g, Pal.c(0x3a2a20), GX - 7, GY - 7, GW + 14, GH + 14);                  // the frame, as in the puzzle
        fill(g, Pal.c(0x6a5040), GX - 5, GY - 5, GW + 10, GH + 10);

        Graphics2D in = glass.createGraphics();
        picture(in, beat, t);
        if (beat != SELF && beat != MISTED && t < BLEND) {          // the mist is already there when MISTED starts                             // the last beat dissolves away
            in.setComposite(AlphaComposite.SrcOver.derive((float) (1 - t / BLEND)));
            in.drawImage(before, 0, 0, null);
        }
        in.dispose();
        ripple(g, beat, t);
        if (beat == RIDDLE) writing(g, t);
        shine(g);
        g.dispose();
    }

    /** Keeps the last picture and where the hands were, for the new beat to start from. */
    private static void changeTo(int beat) {
        Graphics2D g = before.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.drawImage(glass, 0, 0, null);
        g.dispose();
        if (beat == SELF || beat == CHANGING) {                      // the memory opens with the hands already at the hair
            set(left, hairLeft()); set(right, hairRight());
        }
        set(leftFrom, left); set(rightFrom, right);
        last = beat;
    }

    private static void set(double[] to, double[] from) { to[0] = from[0]; to[1] = from[1]; }

    // ------------------------------------------------------------------ what is in the glass
    private static void picture(Graphics2D g, int beat, double t) {
        if (beat == SELF) { self(g, t); return; }
        if (beat == CHANGING) { changing(g, t); return; }
        if (beat == MISTED) { mist(g, t); return; }
        if (beat == RIDDLE) { riddle(g, t); return; }
        if (beat == TWISTING) { twisting(g, t); return; }
        memory(g, beat, t);
    }

    /** The empty room clouding over; it ends on exactly the picture MISTED begins with. */
    private static void twisting(Graphics2D g, double t) {
        memory(g, LEAVING, 10);
        Graphics2D m = (Graphics2D) g.create();
        m.setComposite(AlphaComposite.SrcOver.derive((float) ease((t / TWIST - 0.25) / 0.7)));
        mist(m, Math.min(0, t - TWIST));
        m.dispose();
    }

    /** How strong the distortion is during the twist: nothing, rising to full in the middle, and settling to nothing again. */
    private static double swell(double t) {
        double s = Math.sin(Math.PI * Math.max(0, Math.min(1, t / TWIST)));
        return s * s;
    }

    /** The reflection melting into the other day, under the ripple. */
    private static void changing(Graphics2D g, double t) {
        self(g, 3 + t);
        BufferedImage other = new BufferedImage(GW, GH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D o = other.createGraphics();
        memory(o, CHANGING, 0);
        o.dispose();
        Graphics2D c = (Graphics2D) g.create();
        c.setComposite(AlphaComposite.SrcOver.derive((float) ease((t - 0.2) / 0.8)));
        c.drawImage(other, 0, 0, null);
        c.dispose();
    }

    /** Only the reflection: the MC breathing, glancing to one side and back. */
    private static void self(Graphics2D g, double t) {
        wall(g, Pal.c(0x5c5a63), Pal.c(0x504e57));
        int row = t > 1.1 && t < 1.7 ? 1 : t > 1.7 && t < 2.3 ? 2 : 0;
        int bob = Math.sin(t * 3) > 0.3 ? 1 : 0;
        BufferedImage f = Figures.MC.getSubimage(0, row * FH, FW, FH);
        figure(g, f, GW / 2 - 8 * K, SELF_Y + bob);
    }

    /** The other day: the child sitting in front, Tatay behind them. */
    private static void memory(Graphics2D g, int beat, double t) {
        wall(g, new Color(0x7b665f), new Color(0x675550));
        boolean tied = beat >= TIED;
        boolean front = beat != TURNED && beat != LEAVING;                        // side on, the sprite's own arms are used
        pose(beat, t);

        // Tatay: behind the child until he leaves
        int tx = TATAY_X, ty = TATAY_Y;
        BufferedImage dad = BODY;
        if (beat == TYING || beat == TIED) dad = BODY_SMILING;
        if (beat == MESSAGE) dad = BODY_SURPRISED;
        if (beat == MESSAGE) ty -= (int) Math.round(Math.sin(Math.min(1, t / 0.3) * Math.PI) * K);   // the sound makes him start
        if (beat == TURNED) dad = Figures.TATAY.getSubimage(FW, 2 * FH, FW, FH);        // turned aside, getting his phone
        if (beat == LEAVING) {
            tx += (int) (15.5 * K * (t < 0.5 ? t * t : t - 0.25));                      // he sets off gently
            dad = Figures.TATAY.getSubimage(((int) (t * 6) % 4) * FW, 2 * FH, FW, FH);
        }
        figure(g, dad, tx, ty);
        boolean leftRests = near(left, REST_L), rightRests = near(right, REST_R);
        if (front && leftRests) arm(g, true, left, ty - TATAY_Y);                       // a hanging arm is behind the child
        if (front && rightRests) arm(g, false, right, ty - TATAY_Y);

        // the child on a stool; they watch him go
        fill(g, WOOD_DARK, CHILD_MID - 23, SEAT - 5, 46, 8);
        fill(g, WOOD, CHILD_MID - 21, SEAT - 4, 42, 4);
        fill(g, WOOD_DARK, CHILD_MID - 18, SEAT + 3, 4, 7); fill(g, WOOD_DARK, CHILD_MID + 14, SEAT + 3, 4, 7);
        BufferedImage child = !tied ? CHILD_DOWN : beat == LEAVING && t > 0.5 ? CHILD_WATCHING : CHILD_TIED;
        int h = child.getHeight() * K;
        g.drawImage(child, CHILD_MID - 8 * K, SEAT - h, FW * K, h, null);

        if (front && !leftRests) arm(g, true, left, ty - TATAY_Y);
        if (front && !rightRests) arm(g, false, right, ty - TATAY_Y);

        int top = SEAT - CHILD_TIED.getHeight() * K;                                    // the top of the child's head, where the knot goes
        if (beat == HAIR_DOWN) tie(g, (int) right[0], (int) right[1]);
        if (beat == TYING) {                                                            // the tie passes from one hand to between both
            double k = ease(t / MOVE);
            tie(g, (int) (right[0] + (left[0] - right[0]) * k / 2), (int) (right[1] + (left[1] - right[1]) * k / 2));
        }
        if (beat == TIED && t < 0.8) sparkle(g, CHILD_MID + 3 * K, top + 4, t);
        if (beat == MESSAGE) exclaim(g, DAD_MID + 7 * K, 8, t);
    }

    // the hands stay close to his shoulders, over the top of the child's head
    private static double[] hairLeft() { return new double[]{DAD_MID - 3.5 * K, TATAY_Y + 20.5 * K}; }
    private static double[] hairRight() { return new double[]{DAD_MID + 3.5 * K, TATAY_Y + 20.5 * K}; }

    /** Moves the hands from where the last beat left them toward where this one wants them. */
    private static void pose(int beat, double t) {
        double[] l = REST_L, r = REST_R;
        if (beat == CHANGING || beat == HAIR_DOWN) { l = hairLeft(); r = hairRight(); }
        if (beat == TYING) {
            double x = Math.sin(t * 7) * 0.75 * K, y = Math.cos(t * 7) * 0.5 * K;
            l = new double[]{DAD_MID - 2 * K + x, TATAY_Y + 20.5 * K + y};
            r = new double[]{DAD_MID + 2 * K - x, TATAY_Y + 20.5 * K - y};
        }
        if (beat == TIED) r = hairRight();                                              // done: a hand rests on their head
        double k = ease(t / MOVE);
        if (beat == TURNED || beat == LEAVING) k = 1;
        for (int i = 0; i < 2; i++) {
            left[i] = leftFrom[i] + (l[i] - leftFrom[i]) * k;
            right[i] = rightFrom[i] + (r[i] - rightFrom[i]) * k;
        }
    }

    /** Smooth start and stop, 0..1. */
    private static double ease(double u) { u = Math.max(0, Math.min(1, u)); return u * u * (3 - 2 * u); }

    private static boolean near(double[] a, double[] b) { return Math.hypot(a[0] - b[0], a[1] - b[1]) < 1.5 * K; }

    /** A sprite frame at 3x. */
    private static void figure(Graphics2D g, BufferedImage f, int x, int y) { g.drawImage(f, x, y, FW * K, FH * K, null); }

    /** A tiled wall behind them. */
    private static void wall(Graphics2D g, Color tile, Color line) {
        fill(g, tile, 0, 0, GW, GH);
        for (int y = 12; y < GH; y += 24) fill(g, line, 0, y, GW, 2);
        for (int y = 0; y < GH; y += 24) for (int x = ((y / 24) % 2) * 16 + 6; x < GW; x += 32) fill(g, line, x, y - 10, 2, 22);
    }

    /** The blue hair tie, between his fingers. */
    private static void tie(Graphics2D g, int x, int y) { g.drawImage(Icons.img("w_hairtie"), x - 6, y - 14, 12, 12, null); }

    /**
     * One of Tatay's arms, on his own pixel grid: a sleeve in the sprite's colours bent at the elbow, ending in the sprite's hand.
     * `at` is the middle of the hand in glass pixels; `dy` lifts the shoulder with the body.
     */
    private static void arm(Graphics2D g0, boolean isLeft, double[] at, int dy) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(TATAY_X, TATAY_Y + dy);
        g.scale(K, K);
        if (near(at, isLeft ? REST_L : REST_R)) {                    // hanging: the sprite's own arm, untouched
            int from = isLeft ? 0 : 12;
            g.drawImage(TATAY.getSubimage(from, 17, 4, 6), from, 17, null);
            g.dispose();
            return;
        }
        int sx = isLeft ? 4 : 11, sy = 18;
        int hx = (int) Math.floor((at[0] - TATAY_X) / K), hy = (int) Math.floor((at[1] - TATAY_Y) / K);
        double out = Math.min(2, Math.hypot(hx - sx, hy - sy) / 4);
        int ex = (int) Math.round((sx + hx) / 2.0 + (isLeft ? -out : out)), ey = (int) Math.round((sy + hy) / 2.0 + out / 2);
        for (int pass = 0; pass < 2; pass++) {                       // the outline, then the cloth inside it
            Color c = pass == 0 ? SLEEVE_EDGE : SLEEVE;
            int size = pass == 0 ? 4 : 2;
            limb(g, c, size, sx, sy, ex, ey);
            limb(g, c, size, ex, ey, hx, hy);
        }
        g.drawImage(isLeft ? HAND_L : HAND_R, hx - 1, hy - 1, null);
        g.dispose();
    }

    private static void limb(Graphics2D g, Color c, int size, int x0, int y0, int x1, int y1) {
        int n = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= n; i++)
            fill(g, c, x0 + Math.round((x1 - x0) * i / (float) n) - size / 2, y0 + Math.round((y1 - y0) * i / (float) n) - size / 2, size, size);
    }

    private static void sparkle(Graphics2D g, int x, int y, double t) {
        int r = 5 + (int) (t * 15);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            fill(g, i % 2 == 0 ? Pal.LIGHT : Pal.GOLD, x + (int) (Math.cos(a) * r), y + (int) (Math.sin(a) * r), 2, 2);
        }
    }

    /** A small exclamation mark that pops up beside his head: it springs a little past its place, then settles. */
    private static void exclaim(Graphics2D g, int x, int y, double t) {
        double u = Math.min(1, t / 0.25);
        y += (int) Math.round((1 - u) * 10 - Math.sin(u * Math.PI) * 5);
        fill(g, INK, x - 2, y - 2, 8, 14); fill(g, INK, x - 2, y + 14, 8, 8);
        fill(g, Pal.GOLD, x, y, 4, 10); fill(g, Pal.GOLD, x, y + 16, 4, 4);
    }

    /** The glass gone grey with mist (the piece of the memory comes out of it). */
    private static void mist(Graphics2D g, double t) {
        fill(g, Pal.c(0x2f2626), 0, 0, GW, GH);
        for (int y = 0; y < GH; y += 2) {
            for (int x = 0; x < GW; x += 2) {
                double edge = Math.hypot((x - GW / 2.0) / (GW / 2.0), (y - GH / 2.0) / (GH / 2.0));
                double thick = edge * 11 + 2 * Math.sin(x * 0.07 + t) + 2 * Math.sin(y * 0.11 - t * 0.7);
                if (thick > Fx.BAYER[(y / 2) & 3][(x / 2) & 3]) fill(g, Pal.c(0x5c4c4a), x, y, 2, 2);
            }
        }
    }

    /** The piece of the memory on the glass, and a clear patch under it for the riddle. */
    private static void riddle(Graphics2D g, double t) {
        mist(g, t + 5.5);                                            // carries on from where MISTED left the drift
        g = (Graphics2D) g.create();
        g.setComposite(AlphaComposite.SrcOver.derive((float) ease(t / 0.9)));
        fill(g, Pal.c(0x2f2626), 3, RIDDLE_TOP - 9, GW - 6, GH - RIDDLE_TOP + 6);
        BufferedImage piece = Icons.img("frag1");
        int bob = (int) Math.round(Math.sin(t * 3) * 2), py = 17;
        g.drawImage(piece, GW / 2 - piece.getWidth() / 2, py - piece.getHeight() / 2 + bob, null);
        for (int i = 0; i < 6; i++) {
            double a = t * 2 + i * Math.PI / 3;
            fill(g, i % 2 == 0 ? Pal.LIGHT : Pal.GOLD, GW / 2 + (int) (Math.cos(a) * 17), py + (int) (Math.sin(a) * 11) + bob, 1, 1);
        }
    }

    /** Where the riddle's first line sits in the glass, and the space between its lines (it is wrapped to the glass's width). */
    private static final int RIDDLE_TOP = 37, RIDDLE_GAP = Fx.LINE;

    /** The riddle on the glass, written a letter at a time, each of its lines wrapped to fit the glass. */
    private static void writing(Graphics2D g, double t) {
        g.setFont(Fx.SMALL);
        int left = (int) (t * TYPE_PER_S), y = GY + RIDDLE_TOP;
        for (String line : RIDDLE_LINES) {
            for (String part : wrap(g, line, GW - 8)) {
                int n = Math.max(0, Math.min(left, part.length()));
                left -= n;
                Fx.textC(g, part.substring(0, n), GX + GW / 2.0, y, Fx.PALE);
                y += RIDDLE_GAP;
            }
            left -= 1;                                               // the space the line break stands for
        }
    }

    /** `line` cut at spaces into pieces no wider than `width`. */
    private static java.util.List<String> wrap(Graphics2D g, String line, int width) {
        java.util.List<String> out = new java.util.ArrayList<>();
        String now = "";
        for (String word : line.split(" ")) {
            String next = now.isEmpty() ? word : now + " " + word;
            if (!now.isEmpty() && Fx.width(g, next) > width) { out.add(now); now = word; } else now = next;
        }
        if (!now.isEmpty()) out.add(now);
        return out;
    }

    // ------------------------------------------------------------------ the glass itself
    /** Copies the picture onto the mirror, waving it while the reflection changes or twists away. */
    private static void ripple(Graphics2D g, int beat, double t) {
        double wave = 0;
        if (beat == SELF) wave = Math.max(0, t - 2.0) * 2;
        if (beat == CHANGING) wave = Math.max(0, 1 - Math.abs(t - 0.6) / 0.6) * 12 + 1;
        if (beat == HAIR_DOWN) wave = Math.max(0, 1 - t) * 3;
        if (beat == TWISTING) wave = swell(t) * 16;
        Graphics2D c = (Graphics2D) g.create();
        c.clipRect(GX, GY, GW, GH);
        fill(c, Pal.c(0x14101c), GX, GY, GW, GH);
        if (beat == TWISTING) c.drawImage(glass, GX, GY, null);      // so the slid rows leave no dark edges
        for (int y = 0; y < GH; y++) {
            int dx = (int) Math.round(Math.sin(y * 0.16 + t * 9) * wave);
            if (beat == TWISTING) dx += (int) Math.round(Math.sin(y * 0.05 - t * 4) * wave * 0.5);   // a slow, wide bend
            c.drawImage(glass, GX + dx, GY + y, GX + dx + GW, GY + y + 1, 0, y, GW, y + 1, null);
        }
        if (beat == TWISTING) {                                      // a second, faint copy that comes and goes with the wave
            c.setComposite(AlphaComposite.SrcOver.derive((float) (0.35 * swell(t))));
            c.drawImage(glass, GX - (int) Math.round(wave * 0.6), GY + (int) Math.round(wave / 4), null);
        }
        c.dispose();
    }

    /** The two slanted streaks of light that say this is glass. */
    private static void shine(Graphics2D g) {
        g.setColor(new Color(255, 255, 255, 40));
        for (int i = 0; i < 44; i++) {
            g.fillRect(GX + 4 + i, GY + 48 - i, 2, 1);
            if (i < 28) g.fillRect(GX + GW - 34 + i, GY + GH - 5 - i, 2, 1);
        }
    }

    private static void fill(Graphics2D g, Color c, int x, int y, int w, int h) { g.setColor(c); g.fillRect(x, y, w, h); }

    // ------------------------------------------------------------------ the sprites, changed a few pixels at a time
    /** The MC's sheet with the bun let down: the knot and its tie gone from the front frames, the hair falling to the shoulders. */
    private static BufferedImage hairDown(BufferedImage sheet) {
        BufferedImage out = new BufferedImage(sheet.getWidth(), sheet.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(sheet, 0, 0, null);
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(0, 0, sheet.getWidth(), 3);                       // the knot, on the front frames (the first row of the sheet)
        g.setComposite(AlphaComposite.SrcOver);
        Color edge = new Color(0x101025), hair = new Color(0x1f1b3c), light = new Color(0x3f3f74);
        for (int x = 0; x < sheet.getWidth(); x += FW) {
            fill(g, edge, x + 5, 2, 6, 1);                           // a round top to the head
            fill(g, hair, x + 5, 3, 6, 1); fill(g, light, x + 6, 3, 3, 1);
            for (int side = 0; side < 2; side++) {                   // a long lock down each side of the face, past the shoulders
                int left = x + (side == 0 ? 1 : 11);
                fill(g, edge, left, 7, 4, 17);
                fill(g, hair, left + 1, 7, 2, 16);
                fill(g, light, left + (side == 0 ? 1 : 2), 9, 1, 11);
                fill(g, edge, left + (side == 0 ? 0 : 2), 24, 2, 3);   // ragged ends
            }
        }
        g.dispose();
        return out;
    }

    /** Tatay smiling: the corners of a pale mouth turned up. */
    private static BufferedImage smiling(BufferedImage face) {
        BufferedImage out = copy(face);
        Graphics2D g = out.createGraphics();
        fill(g, PALE, 6, 13, 4, 1);
        fill(g, PALE, 5, 12, 1, 1); fill(g, PALE, 10, 12, 1, 1);
        g.dispose();
        return out;
    }

    /** Tatay slightly surprised: brows raised, eyes a little wider, a small open mouth. */
    private static BufferedImage surprised(BufferedImage face) {
        BufferedImage out = copy(face);
        Graphics2D g = out.createGraphics();
        Color hair = new Color(0x3e2a22), white = new Color(0xacacac);
        fill(g, hair, 5, 9, 2, 1); fill(g, hair, 9, 9, 2, 1);
        fill(g, INK, 5, 8, 2, 1); fill(g, INK, 9, 8, 2, 1);
        fill(g, white, 5, 9, 1, 1); fill(g, white, 10, 9, 1, 1);
        fill(g, INK, 7, 12, 2, 1);
        g.dispose();
        return out;
    }

    /** A front frame with the arms taken off its sides (rows 17-22), and the edge of the jacket drawn back in. */
    private static BufferedImage armless(BufferedImage face) {
        BufferedImage out = copy(face);
        for (int y = 17; y <= 22; y++) {
            for (int x = 0; x < FW; x++) if (x <= 3 || x >= 12) out.setRGB(x, y, 0);
            out.setRGB(4, y, SLEEVE_EDGE.getRGB());
            out.setRGB(11, y, SLEEVE_EDGE.getRGB());
        }
        return out;
    }

    private static BufferedImage copy(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }
}
