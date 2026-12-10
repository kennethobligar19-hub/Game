package game.story.cutscene;

import game.story.art.Figures;
import game.story.art.PhoneArt;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * What is drawn over the 320x192 play area in a cutscene: the full screens where no room is seen (black, eyes that will not focus,
 * the riddle the first memory leaves, the title card and THE END), and the phone at the side of the room while the MC photographs the document and types on it.
 * Everything else in a cutscene happens in the rooms, seen from above.
 * ABSTRACTION: a shot names a picture by its number; only this class knows how it looks.
 * ENCAPSULATION: nothing is kept between frames: a picture is a function of its number and, for those that move, the seconds it has been up.
 */
public final class Pictures {
    private Pictures() { }

    public static final int NONE = 0, BLACK = 1, BLUR = 2, TITLE = 3, THE_END = 4, PHONE = 5, RIDDLE = 6, CAMERA = 7, SHUTTER = 8,
            STATIC = 9, RIDDLE_CHASE = 10, OLD_PHOTO = 11, NEWSPAPER = 12, RIDDLE_KEY = 13;
    /** What the voice leaves behind when the first memory has broken: a riddle for the next puzzle, the bathroom mirror. */
    private static final String[] RIDDLE_LINES = {
        "Where steam still clings to silver glass,",
        "a stranger wears your face.",
        "Wipe the fog and look inside,",
        "for three of yours have left their place."};
    /** What the argument leaves behind: the key that is about to fall, and the locked office it opens (Tatay's desk, his pencil). */
    private static final String[] KEY_RIDDLE_LINES = {
        "Where Tatay's quiet pencil sleeps,",
        "behind a door kept shut and tight,",
        "the key that fell beside your hand",
        "will wake a truth that shunned the light."};
    /** What is left when the office memory has broken: what to do in the chase (run, the three lights, the glowing door, the bedroom). */
    private static final String[] CHASE_RIDDLE_LINES = {
        "When the dark comes hunting, do not hide: run.",
        "Three small lights will keep your own alive;",
        "gather them, then find the door that glows.",
        "The last one waits where you once hid."};
    /** Said plainly under the riddle once it is written out. */
    private static final String CHASE_HINT = "Hold Shift to sprint. Do not let it touch you.";
    private static final double TYPE_PER_S = 28;                     // letters of the riddle written each second
    private static final int W = Screen.VIEW_W, H = Screen.VIEW_H;
    public static final String TAGLINE = "Some memories are buried to protect us. Others are buried to protect the lie.";

    static void draw(Graphics2D g0, int id, double t) {
        if (id == NONE) return;
        Graphics2D g = (Graphics2D) g0.create();
        g.setClip(0, 0, W, H);
        switch (id) {
            case BLACK: fill(g, Color.BLACK); break;
            case BLUR: blur(g, t); break;
            case TITLE: title(g, t); break;
            case THE_END: theEnd(g, t); break;
            case PHONE: PhoneArt.draw(g, t); break;
            case CAMERA: PhoneArt.camera(g, t, false); break;
            case SHUTTER: PhoneArt.camera(g, t, true); break;
            case RIDDLE: riddle(g, t, RIDDLE_LINES); break;
            case RIDDLE_KEY: riddle(g, t, KEY_RIDDLE_LINES); break;
            case RIDDLE_CHASE: riddle(g, t, CHASE_RIDDLE_LINES); hint(g, t, CHASE_RIDDLE_LINES, CHASE_HINT); break;
            case STATIC: noise(g, t); break;
            case OLD_PHOTO: photo(g, t); break;
            case NEWSPAPER: newspaper(g, t); break;
            default: break;
        }
        g.dispose();
    }

    private static void fill(Graphics2D g, Color c) { g.setColor(c); g.fillRect(0, 0, W, H); }

    /** Eyes that will not focus: black, with soft bands drifting across. */
    private static void blur(Graphics2D g, double t) {
        fill(g, Color.BLACK);
        for (int i = 0; i < 7; i++) {
            int y = (int) ((i * 31 + t * 9) % H);
            g.setColor(new Color(Pal.MID.getRed(), Pal.MID.getGreen(), Pal.MID.getBlue(), 18 + (int) (14 * Math.sin(t * 2 + i))));
            for (int k = 0; k < 6; k++) g.fillRect((int) (Math.sin(t + i + k) * 12) - 12, y + k * 2, W + 24, 1 + k % 2);
        }
    }

    /** The riddle on black, written out a letter at a time. */
    private static void riddle(Graphics2D g, double t, String[] lines) {
        fill(g, Color.BLACK);
        g.setFont(Fx.SMALL);
        int left = (int) (t * TYPE_PER_S), y = 70;
        for (String line : lines) {
            int n = Math.max(0, Math.min(left, line.length()));
            left -= n;
            Fx.textC(g, line.substring(0, n), W / 2.0, y, Fx.PALE);
            y += 15;
        }
    }

    /** A plain line under a riddle, faded in once the riddle is written out. */
    private static void hint(Graphics2D g, double t, String[] lines, String hint) {
        int letters = 0;
        for (String l : lines) letters += l.length();
        double a = Fx.clamp((t - letters / TYPE_PER_S - 0.3) / 0.6, 0, 1);
        if (a <= 0) return;
        Graphics2D hg = (Graphics2D) g.create();
        hg.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) a));
        hg.setFont(Fx.SMALL);
        Fx.textC(hg, hint, W / 2.0, 70 + lines.length * 15 + 10, Pal.GOLD);
        hg.dispose();
    }

    /**
     * The screen breaking into static: grey snow in the house's dark colours, torn into bands that slide sideways, with a red
     * band now and then (the eyes, smeared), thinning out to black at the end. It changes every 1/30 s.
     * DSA: a hash of (x, y, frame) per pixel into one int array, put on screen with a single drawImage.
     */
    private static void noise(Graphics2D g, double t) {
        int frame = (int) (t * 30);
        int[] px = new int[W * H];
        double fade = Math.max(0, 1 - Math.max(0, t - 0.5) / 0.4);          // the last moments sink to black
        for (int y = 0; y < H; y++) {
            int band = y / 6, shift = Math.floorMod(band * 131 + frame * 57, 9) < 3 ? Math.floorMod(band * 17 + frame * 29, 40) - 20 : 0;
            boolean red = Math.floorMod(band * 37 + frame * 11, 23) == 0;
            for (int x = 0; x < W; x++) {
                int h = mix((x + shift) * 73856093 ^ y * 19349663 ^ frame * 83492791) & 255;
                int v = (int) ((h < 150 ? h / 6 : h < 230 ? 40 + (h - 150) : 140 + (h - 230) * 3) * fade);
                int r = v, gr = (int) (v * 0.86), b = (int) (v * 0.92);
                if (red) { r = Math.min(255, v + 90); gr = v / 4; b = v / 3; }
                px[y * W + x] = 0xff000000 | r << 16 | gr << 8 | b;
            }
        }
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, W, H, px, 0, W);
        g.drawImage(img, 0, 0, null);
    }

    /** A well-mixed hash of an int (so the snow has no pattern in it). */
    private static int mix(int h) { h ^= h >>> 16; h *= 0x7feb352d; h ^= h >>> 15; h *= 0x846ca68b; return h ^ h >>> 16; }

    /** A close look at the old photograph (Tatay and the child by the house): the room sinks back, the photo fades up. */
    private static void photo(Graphics2D g, double t) {
        double a = Fx.clamp(t / 0.8, 0, 1);
        g.setColor(new Color(0, 0, 0, (int) (170 * a)));
        g.fillRect(0, 0, W, H);
        g.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) a));
        int size = Figures.OLD_PHOTO.getWidth();
        int x = (W - size) / 2, y = 18;
        papers(g, W / 2, y + size - 12);
        g.drawImage(Figures.OLD_PHOTO, x, y, null);
    }

    /** Tatay's document: a few sheets fanned out under the photo, the top one with a heading, lines of type and a red stamp. */
    private static void papers(Graphics2D g, int cx, int top) {
        int pw = 104, ph = 62;
        int[][] offsets = {{-11, 5}, {9, 2}, {0, 0}};
        for (int[] o : offsets) {
            int x = cx - pw / 2 + o[0], y = top + o[1];
            g.setColor(new Color(0, 0, 0, 90)); g.fillRect(x + 2, y + 2, pw, ph);
            g.setColor(Pal.LIGHT); g.fillRect(x, y, pw, ph);
            g.setColor(Pal.MID); g.drawRect(x, y, pw - 1, ph - 1);
        }
        int x = cx - pw / 2;
        g.setColor(Pal.DARK); g.fillRect(x + 8, top + 16, 46, 3);
        g.setColor(Pal.MID);
        for (int i = 0; i < 8; i++) g.fillRect(x + 8, top + 23 + i * 4, i % 4 == 3 ? 54 : pw - 16 - (i * 7) % 9, 1);
        g.setColor(new Color(150, 40, 36));
        g.drawRect(x + pw - 34, top + 44, 26, 11);
        g.fillRect(x + pw - 30, top + 49, 18, 2);
    }

    // ---------- the morning paper (the ending where the MC let the truth out) ----------

    private static final String PAPER_NAME = "THE DAILY TANGLAW";
    private static final String[] HEADLINE = {"Journalist Shot At His Door:", "He Never Fought Back"};
    private static final String SUBHEAD = "And it seems he is not the only one!";
    private static BufferedImage greyPhoto;

    /** The morning paper on a dark table: it drops into view and settles; the headline, the subheading, his photograph, the columns. */
    private static void newspaper(Graphics2D g, double t) {
        fill(g, Pal.DARK);
        double in = Fx.clamp(t / 0.9, 0, 1), ease = 1 - (1 - in) * (1 - in) * (1 - in);
        int px = 26, pw = W - 52, ph = H - 14, py = 7 - (int) Math.round((1 - ease) * 14);
        Graphics2D pg = (Graphics2D) g.create();
        pg.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) in));
        pg.setColor(new Color(0, 0, 0, 90)); pg.fillRect(px + 3, py + 4, pw, ph);              // its shadow on the table
        pg.setColor(Pal.LIGHT); pg.fillRect(px, py, pw, ph);
        pg.setColor(Pal.MID); pg.drawRect(px, py, pw - 1, ph - 1);
        pg.setColor(Pal.DARK);
        // the masthead, the date line, the rules
        pg.setFont(new Font(Font.SERIF, Font.BOLD, 15));
        centred(pg, PAPER_NAME, py + 18);
        pg.fillRect(px + 8, py + 22, pw - 16, 1);
        pg.setFont(Fx.SMALL);
        pg.setColor(Pal.INK);
        pg.drawString("VOL. XXIV  NO. 112", px + 9, py + 29);
        String right = "MORNING EDITION";
        pg.drawString(right, px + pw - 9 - pg.getFontMetrics().stringWidth(right), py + 29);
        pg.setColor(Pal.DARK);
        pg.fillRect(px + 8, py + 31, pw - 16, 1);
        pg.fillRect(px + 8, py + 33, pw - 16, 1);
        // the headline and the subheading
        pg.setFont(new Font(Font.SERIF, Font.BOLD, 13));
        centred(pg, HEADLINE[0], py + 47);
        centred(pg, HEADLINE[1], py + 60);
        pg.setFont(new Font(Font.SERIF, Font.ITALIC, 10));
        centred(pg, SUBHEAD, py + 73);
        pg.fillRect(px + 8, py + 78, pw - 16, 1);
        // his photograph, in grey, with a caption; the columns beside and under it
        int photo = 58, fx = px + 10, fy = py + 84;
        pg.drawImage(greyPhoto(), fx, fy, photo, photo, null);
        pg.setColor(Pal.MID); pg.drawRect(fx - 1, fy - 1, photo + 1, photo + 1);
        for (int i = 0; i < 2; i++) pg.fillRect(fx, fy + photo + 4 + i * 4, i == 0 ? photo : photo - 18, 2);
        int colX = fx + photo + 10, colW = (px + pw - 10 - colX - 8) / 2;
        for (int c = 0; c < 2; c++) {
            int cx = colX + c * (colW + 8);
            for (int y = fy; y < py + ph - 8; y += 4) {
                int len = (y - fy) / 4 % 7 == 6 ? colW * 2 / 3 : colW - ((y * 7 + c * 13) % 5);
                pg.fillRect(cx, y, len, 2);
            }
        }
        for (int y = fy + photo + 14; y < py + ph - 8; y += 4) pg.fillRect(fx, y, photo - ((y * 3) % 6), 2);
        pg.dispose();
    }

    private static void centred(Graphics2D g, String s, int baseline) {
        g.drawString(s, (float) (W / 2.0 - g.getFontMetrics().getStringBounds(s, g).getWidth() / 2), baseline);
    }

    /** The old photograph, as newsprint shows it: grey, a little faded. */
    private static BufferedImage greyPhoto() {
        if (greyPhoto != null) return greyPhoto;
        BufferedImage src = Figures.OLD_PHOTO;
        greyPhoto = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) for (int x = 0; x < src.getWidth(); x++) {
            int argb = src.getRGB(x, y), v = ((argb >> 16 & 255) * 30 + (argb >> 8 & 255) * 59 + (argb & 255) * 11) / 100;
            v = 70 + v * 150 / 255;
            greyPhoto.setRGB(x, y, argb & 0xff000000 | v << 16 | v << 8 | v);
        }
        return greyPhoto;
    }

    private static void title(Graphics2D g, double t) {
        fill(g, Color.BLACK);
        double a = Fx.clamp(t / 2, 0, 1);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 38));
        g.setColor(new Color(Pal.LIGHT.getRed(), Pal.LIGHT.getGreen(), Pal.LIGHT.getBlue(), (int) (a * 255)));
        g.drawString("TUKTOK", (float) (W / 2.0 - g.getFontMetrics().getStringBounds("TUKTOK", g).getWidth() / 2), 82);
        if (t > 2) {
            g.setFont(Fx.SMALL);
            Fx.textWrapC(g, TAGLINE, W / 2.0, 108, 230, false, Pal.GOLD);
        }
    }

    private static void theEnd(Graphics2D g, double t) {
        fill(g, Color.BLACK);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 22));
        g.setColor(Pal.LIGHT);
        g.drawString("THE END", (float) (W / 2.0 - g.getFontMetrics().getStringBounds("THE END", g).getWidth() / 2), 96);
        if (t > 1) {
            g.setFont(Fx.SMALL);
            Fx.textC(g, "ENTER: main menu", W / 2.0, 130, Pal.MID);
        }
    }
}
