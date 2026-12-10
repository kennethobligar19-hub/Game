package game.story.art;

import game.ui.fx.Fx;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * The MC's phone, held up at the right side of the screen at the end. First its camera: the MC photographs the document on the
 * desk. Then the article: the photo shrinks into an attachment at the top of it, and the words come one letter at a time while the
 * keys light up. The room with the MC in it stays in view beside it.
 * ABSTRACTION: Pictures asks for the camera or the article as it is after so many seconds.
 * DSA: an ArrayList of the lines typed so far, of which the last few are shown.
 */
public final class PhoneArt {
    private PhoneArt() { }

    private static final int X = 206, Y = 5, W = 110, H = 182;              // the phone on the 320x192 play area
    private static final int MIDDLE = X + W / 2;
    private static final int ROWS = 6;                                       // lines of the article the screen shows at once
    private static final int SCREEN_X = X + 4, SCREEN_Y = Y + 10, SCREEN_W = W - 8, SCREEN_H = H - 16;
    private static final int THUMB_X = X + 10, THUMB_Y = Y + 16, THUMB_W = 20, THUMB_H = 32;   // the attached photo, small
    /** Seconds the camera takes to close in on the document; then the player can take the picture. */
    public static final double AIM = 1.2;
    /** Seconds the photo takes to shrink into the article. */
    public static final double ATTACH = 0.8;
    private static final int LETTERS_PER_S = 24;
    private static final int[] KEYS = {10, 9, 7};                            // keys in each row of the keyboard
    // the palette's own colours, not the Past's faded ones: this is the Present
    private static final Color CASE = new Color(0x140e0c), SCREEN = new Color(0xd5b9aa), BOARD = new Color(0x917a70),
            GREY = new Color(0x7b665f), LIT = new Color(0xc9a15a), WOOD = new Color(0x5a3a26), GRAIN = new Color(0x3b2417),
            INK = new Color(0x483d3c), STAMP = new Color(0x6b3a37);
    /** What the article says (our own words for the document's description of it). */
    private static final String ARTICLE = "My father was given one word, and it became his whole story. He was more than what they said he did. "
            + "He tied my hair. He told me to stay where it was safe. He wrote down what he saw, because he could not pretend he had not seen it. "
            + "This is for everyone who needed to hear it, and never did.";

    /** What the camera saw: the document lying on the desk. */
    private static final BufferedImage PHOTO = photo();

    /** Seconds it takes to type the whole article. */
    public static double typingTime() { return ARTICLE.length() / (double) LETTERS_PER_S; }

    /**
     * The camera. Aiming, `t` seconds after it came up, the corners close in on the document and wait. Once the picture is
     * `taken`, `t` counts from the click: the button goes in and the screen flashes.
     */
    public static void camera(Graphics2D g, double t, boolean taken) {
        body(g);
        g.drawImage(PHOTO, SCREEN_X, SCREEN_Y, null);
        int out = taken ? 0 : (int) Math.round(10 * Math.max(0, 1 - t / AIM));   // how far the corners still have to come
        g.setColor(taken ? SCREEN : LIT);
        for (int side = 0; side < 4; side++) {
            int cx = side % 2 == 0 ? SCREEN_X + 12 - out : SCREEN_X + SCREEN_W - 13 + out;
            int cy = side < 2 ? SCREEN_Y + 16 - out : SCREEN_Y + SCREEN_H - 40 + out;
            g.fillRect(side % 2 == 0 ? cx : cx - 9, cy, 10, 2);
            g.fillRect(cx, side < 2 ? cy : cy - 8, 2, 10);
        }
        int by = SCREEN_Y + SCREEN_H - 28;                                    // the bar with the shutter button
        g.setColor(CASE); g.fillRect(SCREEN_X, by, SCREEN_W, 28);
        g.setColor(SCREEN); g.fillOval(MIDDLE - 10, by + 4, 20, 20);
        g.setColor(CASE); g.fillOval(MIDDLE - 8, by + 6, 16, 16);
        int r = taken && t < 0.2 ? 4 : 6;                                     // it goes in as it is pressed
        g.setColor(SCREEN); g.fillOval(MIDDLE - r, by + 14 - r, 2 * r, 2 * r);
        double flash = taken ? 1 - t / 0.45 : 0;
        if (flash > 0) {
            g.setColor(new Color(SCREEN.getRed(), SCREEN.getGreen(), SCREEN.getBlue(), (int) (255 * Math.min(1, flash))));
            g.fillRect(SCREEN_X, SCREEN_Y, SCREEN_W, SCREEN_H);
        }
    }

    /** The article `t` seconds after it came up: the photo drops into place above it, then the words are typed. */
    public static void draw(Graphics2D g, double t) {
        body(g);
        g.setFont(Fx.TINY);
        g.setColor(BOARD); g.drawRect(SCREEN_X + 3, THUMB_Y - 3, SCREEN_W - 7, THUMB_H + 5);   // the attachment's box
        if (t >= ATTACH) {
            Fx.plain(g, "document.jpg", THUMB_X + THUMB_W + 6, THUMB_Y + 12, CASE);
            Fx.plain(g, "attached", THUMB_X + THUMB_W + 6, THUMB_Y + 22, GREY);
            clip(g, SCREEN_X + SCREEN_W - 13, THUMB_Y + 15);
        }

        g.setFont(Fx.SMALL);
        List<String> typed = new ArrayList<>();
        int left = (int) (Math.max(0, t - ATTACH) * LETTERS_PER_S);          // letters so far
        for (String line : Fx.wrap(g, ARTICLE, W - 18)) {
            if (left <= 0) break;
            typed.add(line.substring(0, Math.min(line.length(), left)));
            left -= line.length() + 1;                                       // and the space the wrap took away
        }
        boolean typing = left <= 0;
        double y = THUMB_Y + THUMB_H + 12;
        for (int i = Math.max(0, typed.size() - ROWS); i < typed.size(); i++) {      // older lines scroll off the top
            Fx.plain(g, typed.get(i), X + 9, y, CASE);
            if (i == typed.size() - 1 && ((int) (t * 3)) % 2 == 0) { g.setColor(CASE); g.fillRect((int) (X + 10 + Fx.width(g, typed.get(i))), (int) y - 6, 2, 7); }
            y += Fx.LINE + 1;
        }

        int top = Y + H - 62;
        g.setColor(BOARD); g.fillRect(X + 4, top, W - 8, 56);                // the keyboard
        int pressed = typing ? (int) (t * 12) * 11 % 26 : -1, key = 0;
        for (int row = 0; row < KEYS.length; row++) {
            for (int i = 0; i < KEYS[row]; i++, key++) {
                g.setColor(key == pressed ? LIT : CASE);
                g.fillRect(MIDDLE - KEYS[row] * 10 / 2 + i * 10 + 1, top + 5 + row * 13, 8, 11);
            }
        }
        g.setColor(CASE); g.fillRect(MIDDLE - 22, top + 45, 44, 8);          // the space bar

        double u = Math.min(1, t / ATTACH);                                  // the photo, on its way from the whole screen to its box
        u = u * u * (3 - 2 * u);
        int px = (int) Math.round(SCREEN_X + (THUMB_X - SCREEN_X) * u), py = (int) Math.round(SCREEN_Y + (THUMB_Y - SCREEN_Y) * u);
        int pw = (int) Math.round(SCREEN_W + (THUMB_W - SCREEN_W) * u), ph = (int) Math.round(SCREEN_H + (THUMB_H - SCREEN_H) * u);
        g.drawImage(PHOTO, px, py, pw, ph, null);
        g.setColor(CASE); g.drawRect(px - 1, py - 1, pw + 1, ph + 1);
    }

    /** The phone itself, with an empty screen. */
    private static void body(Graphics2D g) {
        g.setColor(CASE); g.fillRoundRect(X, Y, W, H, 14, 14);
        g.setColor(SCREEN); g.fillRect(SCREEN_X, SCREEN_Y, SCREEN_W, SCREEN_H);
        g.setColor(GREY); g.fillRect(MIDDLE - 12, Y + 4, 24, 3);             // the speaker
    }

    /** A paperclip, its top left corner at (x, y). */
    private static void clip(Graphics2D g, int x, int y) {
        g.setColor(GREY);
        g.drawRect(x, y, 4, 11);
        g.drawLine(x + 2, y + 3, x + 2, y + 8);
    }

    /** The desk's wood with the document on it: a heading, lines of writing, a red stamp and a signature. */
    private static BufferedImage photo() {
        BufferedImage img = new BufferedImage(SCREEN_W, SCREEN_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(WOOD); g.fillRect(0, 0, SCREEN_W, SCREEN_H);
        g.setColor(GRAIN);
        for (int y = 14; y < SCREEN_H; y += 27) g.fillRect(0, y, SCREEN_W, 2);
        int x = 17, y = 20, w = SCREEN_W - 34, h = 104;
        g.setColor(CASE); g.fillRect(x + 3, y + 3, w, h);                    // its shadow
        g.setColor(SCREEN); g.fillRect(x, y, w, h);
        g.setColor(INK);
        g.fillRect(x + 12, y + 8, w - 24, 5);                                // the heading
        int[] lengths = {52, 48, 54, 30, 50, 54, 44, 52, 22};
        for (int i = 0; i < lengths.length; i++) g.fillRect(x + 7, y + 21 + i * 7, lengths[i], 2);
        g.setColor(STAMP);
        g.drawOval(x + w - 28, y + h - 28, 20, 20);
        g.drawOval(x + w - 27, y + h - 27, 18, 18);
        g.fillRect(x + w - 24, y + h - 20, 13, 4);
        g.setColor(INK);
        for (int i = 0; i < 24; i++) g.fillRect(x + 8 + i, y + h - 13 + (int) Math.round(Math.sin(i * 1.1) * 3), 1, 2);   // signed
        g.dispose();
        return img;
    }
}
