package game.story.art;

import game.entity.Actor;
import game.media.Images;
import game.ui.fx.Pal;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * The pictures of the people in the memories, all made from the sprite sheets the game already has: the child is the MC's own
 * sheet made smaller (so the child looks like the MC, and is neither a boy nor a girl), a crouch is a figure with its middle
 * taken out, and a figure that is only half remembered is its shape in one pale colour.
 * ABSTRACTION: a scene asks for "the child", never how the picture is made.
 * DSA: nearest-neighbour sampling of each 16x32 frame (the colours stay in the palette).
 */
public final class Figures {
    private Figures() { }

    private static final int FW = 16, FH = 32;
    public static final BufferedImage MC = Images.loadOrBlank("res/images/player/mc.png", 64, 128);
    public static final BufferedImage TATAY = Images.loadOrBlank("res/images/npc/father_walk.png", 64, 128);
    static final BufferedImage NANAY = Images.loadOrBlank("res/images/npc/mother_walk.png", 64, 128);
    public static final BufferedImage shadow = Images.loadOrBlank("res/images/endgame/shadow.png", 16, 32);
    public static final BufferedImage SHADE = Images.loadOrBlank("res/images/endgame/mc_shadow.png", 16, 32);
    public static final BufferedImage CHILD = child(MC);
    /** The MC walking while holding their head (the opening). */
    static final BufferedImage HURTING = Images.loadOrBlank("res/images/story/mc_headache.png", 64, 128);
    /** The stranger at the door that night: the chase's shadow with blue eyes (its red core and glow swapped), so not the MC's. */
    public static final BufferedImage STRANGER =Actor.recoloured(Images.loadOrBlank("res/images/endgame/shadow.png", 64, 128),
            new int[]{0xdc1824, Pal.STRANGER_EYE.getRGB() & 0xffffff}, new int[]{0x560a16, Pal.STRANGER_GLOW.getRGB() & 0xffffff});

    public static Actor mc(int x, int y) { return new Actor(MC, x, y); }
    public static Actor hurting(int x, int y) { return new Actor(HURTING, x, y); }
    public static Actor child(int x, int y) { return new Actor(CHILD, x, y); }
    public static Actor tatay(int x, int y) { return new Actor(TATAY, x, y); }
    public static Actor nanay(int x, int y) { return new Actor(NANAY, x, y); }
    public static Actor stranger(int x, int y) { return new Actor(STRANGER, x, y); }

    /** The child's walk sheet: every frame of the MC's, about three quarters of the height, standing on the same line. */
    public static BufferedImage child(BufferedImage sheet) {
        BufferedImage out = new BufferedImage(sheet.getWidth(), sheet.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int w = 14, h = 23;
        for (int fy = 0; fy + FH <= sheet.getHeight(); fy += FH) {
            for (int fx = 0; fx + FW <= sheet.getWidth(); fx += FW) {
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) out.setRGB(fx + (FW - w) / 2 + x, fy + FH - h + y, sheet.getRGB(fx + x * FW / w, fy + y * FH / h));
                }
            }
        }
        return out;
    }

    /**
     * Asleep in bed: the head and shoulders of the front frame, at the top of a picture `tall` high, so that whoever lies there is
     * drawn after the bed (their feet line is at the bed's foot) while only the head shows on the pillow.
     */
    public static BufferedImage asleep(BufferedImage sheet, int rows, int tall) {
        BufferedImage f = sheet.getSubimage(0, 0, FW, FH);
        int top = 0;
        while (top < FH - 1 && blankRow(f, top)) top++;
        BufferedImage out = new BufferedImage(FW, tall, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < rows && top + y < FH; y++) for (int x = 0; x < FW; x++) out.setRGB(x, y, f.getRGB(x, top + y));
        return out;
    }

    /** Huddled up: the front frame with the lower body folded away (head and shoulders over the feet). */
    public static BufferedImage crouch(BufferedImage sheet) {
        BufferedImage f = sheet.getSubimage(0, 0, FW, FH);
        int top = 0;
        while (top < FH - 1 && blankRow(f, top)) top++;
        int bottom = FH - 1;
        while (bottom > top && blankRow(f, bottom)) bottom--;
        int upper = (bottom - top + 1) * 62 / 100, feet = 3;
        BufferedImage out = new BufferedImage(FW, upper + feet, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < FW; x++) {
            for (int y = 0; y < feet; y++) out.setRGB(x, upper + y, f.getRGB(x, bottom - feet + 1 + y));
            for (int y = 0; y < upper; y++) out.setRGB(x, y, f.getRGB(x, top + y));
        }
        return out;
    }

    // ---------- sitting ----------

    private static final int PANTS = 0xff222235, PANTS_LIT = 0xff34344f, PANTS_EDGE = 0xff0a0a1c, SHOE = 0xff121218;
    private static final int SKIN = 0xffb5a698, SLEEVE = 0xff252241, EDGE = 0xff0a0a38;

    /**
     * Sitting on the floor, facing front, knees drawn up: the head and body of the front frame, the two knees in front of the
     * belly with the hands resting on them, and the feet showing under the knees.
     */
    public static BufferedImage sitting(BufferedImage sheet) { return sitting(sheet, true); }

    private static BufferedImage sitting(BufferedImage sheet, boolean handsOnKnees) {
        BufferedImage f = sheet.getSubimage(0, 0, FW, FH);
        int top = 0;
        while (top < FH - 1 && blankRow(f, top)) top++;
        int bottom = FH - 1;
        while (bottom > top && blankRow(f, bottom)) bottom--;
        int tall = bottom - top + 1, upper = tall * 72 / 100, feet = 2;
        BufferedImage out = new BufferedImage(FW, upper + feet, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < upper; y++) for (int x = 0; x < FW; x++) out.setRGB(x, y, f.getRGB(x, top + y));
        // how wide the body is at the chest, without the arms: the knees fit inside it
        int row = upper * 55 / 100, l = FW, r = -1;
        for (int x = 0; x < FW; x++) if ((out.getRGB(x, row) >>> 24) != 0) { l = Math.min(l, x); r = Math.max(r, x); }
        if (r < l) return out;
        int mid = (l + r + 1) / 2, kneeTop = upper - Math.max(3, tall * 4 / 31), kw = Math.max(3, (r - l + 1) / 2 - 1);
        int[] knees = { mid - kw, mid + 1 };                              // each knee's left edge; a line of shadow between them
        for (int k : knees) {
            for (int y = kneeTop; y < upper; y++) {
                for (int x = k; x < k + kw; x++) {
                    boolean side = x == k || x == k + kw - 1;
                    if (y == kneeTop && side) continue;                   // rounded on top
                    out.setRGB(x, y, y == kneeTop || side ? PANTS_EDGE : y == kneeTop + 1 ? PANTS_LIT : PANTS);
                }
            }
            if (handsOnKnees) out.setRGB(k + kw / 2, kneeTop, SKIN);       // a hand resting on each knee
            for (int y = upper; y < upper + feet; y++) {                   // the feet, under the knees
                for (int x = k; x < k + kw; x++) {
                    boolean side = x == k || x == k + kw - 1, last = y == upper + feet - 1;
                    if (!(last && side)) out.setRGB(x, y, last || side ? PANTS_EDGE : SHOE);
                }
            }
        }
        out.setRGB(mid, upper - 1, PANTS_EDGE);
        return out;
    }

    /** The child sitting on the floor, knees up, both hands pressed over their ears. */
    public static BufferedImage coveringEars() {
        BufferedImage sheet = new BufferedImage(MC.getWidth(), MC.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        g.drawImage(MC, 0, 0, null);
        g.dispose();
        for (int y = 17; y <= 23; y++) for (int x = 0; x < FW; x++) if (x <= 3 || x >= 12) sheet.setRGB(x, y, 0);   // the arms at the sides, gone
        for (int side = 0; side < 2; side++) {
            int ax = side == 0 ? 2 : 12;                                // the upper arm, raised along the head
            for (int y = 12; y <= 17; y++) { sheet.setRGB(ax, y, side == 0 ? EDGE : SLEEVE); sheet.setRGB(ax + 1, y, side == 0 ? SLEEVE : EDGE); }
            for (int y = 9; y <= 11; y++) for (int x = ax; x <= ax + 1; x++) sheet.setRGB(x, y, SKIN);   // the hand, over the ear
        }
        return sitting(child(sheet), false);
    }

    private static boolean blankRow(BufferedImage f, int y) {
        for (int x = 0; x < f.getWidth(); x++) if ((f.getRGB(x, y) >>> 24) != 0) return false;
        return true;
    }

    /** What can be held up in both hands. */
    public static final int PAPER = 0, PHOTO = 1, PHONE = 2, KEY = 3;
    /** The office key, as the bag shows it. */
    private static final BufferedImage KEY_ICON = Images.loadOrBlank("res/images/items/i_key.png", 16, 16);
    /** The old photograph of Tatay with the child in front of the house. */
    public static final BufferedImage OLD_PHOTO = Images.loadOrBlank("res/images/endgame/picture.png", 90, 90);

    /** The palette's own colours, not the Past's faded ones: these are seen in memories and in the Present. */
    public static final Color DARK = new Color(0x140e0c);
    private static final Color PALE = new Color(0xd5b9aa), MID = new Color(0x7b665f), GOLD = new Color(0xc9a15a), SCREEN = new Color(0x6d8283);

    /** The front frame of a sheet with a small thing held at the chest: the paper, the photograph or the phone. */
    public static BufferedImage holding(BufferedImage sheet, int what) {
        BufferedImage out = new BufferedImage(FW, FH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(sheet.getSubimage(0, 0, FW, FH), 0, 0, null);
        if (what == PAPER) {                                            // a sheet with three lines of writing
            box(g, 3, 17, 10, 10, DARK, PALE);
            g.setColor(MID);
            for (int y = 19; y <= 23; y += 2) g.fillRect(5, y, 6, 1);
        } else if (what == PHOTO) {                                     // a wooden frame round a face
            box(g, 3, 18, 10, 9, DARK, GOLD);
            g.setColor(MID); g.fillRect(5, 20, 6, 5);
            g.setColor(PALE); g.fillRect(7, 21, 2, 2);
        } else if (what == KEY) {                                       // the office key from the bag, at half size
            g.drawImage(KEY_ICON, 4, 17, 8, 8, null);
        } else {                                                        // a dark phone, its screen lit
            box(g, 5, 18, 6, 9, DARK, DARK);
            g.setColor(SCREEN); g.fillRect(6, 19, 4, 6);
        }
        g.dispose();
        return out;
    }

    private static void box(Graphics2D g, int x, int y, int w, int h, Color edge, Color inside) {
        g.setColor(edge); g.fillRect(x, y, w, h);
        g.setColor(inside); g.fillRect(x + 1, y + 1, w - 2, h - 2);
    }
}
