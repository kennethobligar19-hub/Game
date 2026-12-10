package game.story;

import game.Images;
import game.entity.Actor;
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
final class Figures {
    private Figures() { }

    private static final int FW = 16, FH = 32;
    static final BufferedImage MC = Images.loadOrBlank("res/images/player/mc.png", 64, 128);
    static final BufferedImage TATAY = Images.loadOrBlank("res/images/npc/father_walk.png", 64, 128);
    static final BufferedImage NANAY = Images.loadOrBlank("res/images/npc/mother_walk.png", 64, 128);
    static final BufferedImage TATAY_SOFA = Images.loadOrBlank("res/images/npc/father_sofa.png", 16, 26);
    /** Trauma: the first frame of the towering figure, and the same at twice the size for when it lunges. */
    static final BufferedImage TRAUMA = Images.loadOrBlank("res/images/endgame/boss.png", 256, 96).getSubimage(0, 0, 64, 96);
    static final BufferedImage TRAUMA_LOOMING = twice(TRAUMA);
    static final BufferedImage SHADE = Images.loadOrBlank("res/images/endgame/mc_shadow.png", 16, 32);
    static final BufferedImage CHILD = child(MC);
    /** The MC walking while holding their head (the opening). */
    static final BufferedImage HURTING = Images.loadOrBlank("res/images/story/mc_headache.png", 64, 128);
    /** The stranger at the door that night: the chase's shadow with blue eyes (its red core and glow swapped), so not the MC's. */
    static final BufferedImage STRANGER = Actor.recoloured(Images.loadOrBlank("res/images/endgame/shadow.png", 64, 128),
            new int[]{0xdc1824, Pal.STRANGER_EYE.getRGB() & 0xffffff}, new int[]{0x560a16, Pal.STRANGER_GLOW.getRGB() & 0xffffff});

    static Actor mc(int x, int y) { return new Actor(MC, x, y); }
    static Actor hurting(int x, int y) { return new Actor(HURTING, x, y); }
    static Actor child(int x, int y) { return new Actor(CHILD, x, y); }
    static Actor tatay(int x, int y) { return new Actor(TATAY, x, y); }
    static Actor nanay(int x, int y) { return new Actor(NANAY, x, y); }
    static Actor stranger(int x, int y) { return new Actor(STRANGER, x, y); }
    static Actor trauma(int x, int y) {
        Actor a = new Actor(SHADE, x, y);
        a.sit(TRAUMA);
        return a;
    }

    private static BufferedImage twice(BufferedImage f) {
        BufferedImage out = new BufferedImage(f.getWidth() * 2, f.getHeight() * 2, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < out.getHeight(); y++) for (int x = 0; x < out.getWidth(); x++) out.setRGB(x, y, f.getRGB(x / 2, y / 2));
        return out;
    }

    /** The child's walk sheet: every frame of the MC's, about three quarters of the height, standing on the same line. */
    private static BufferedImage child(BufferedImage sheet) {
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
    static BufferedImage asleep(BufferedImage sheet, int rows, int tall) {
        BufferedImage f = sheet.getSubimage(0, 0, FW, FH);
        int top = 0;
        while (top < FH - 1 && blankRow(f, top)) top++;
        BufferedImage out = new BufferedImage(FW, tall, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < rows && top + y < FH; y++) for (int x = 0; x < FW; x++) out.setRGB(x, y, f.getRGB(x, top + y));
        return out;
    }

    /** Huddled up: the front frame with the lower body folded away (head and shoulders over the feet). */
    static BufferedImage crouch(BufferedImage sheet) {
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

    private static boolean blankRow(BufferedImage f, int y) {
        for (int x = 0; x < f.getWidth(); x++) if ((f.getRGB(x, y) >>> 24) != 0) return false;
        return true;
    }

    /** What can be held up in both hands. */
    static final int PAPER = 0, PHOTO = 1, PHONE = 2;

    /** The palette's own colours, not the Past's faded ones: these are seen in memories and in the Present. */
    static final Color DARK = new Color(0x140e0c);
    private static final Color PALE = new Color(0xd5b9aa), MID = new Color(0x7b665f), GOLD = new Color(0xc9a15a), SCREEN = new Color(0x6d8283);

    /** The front frame of a sheet with a small thing held at the chest: the paper, the photograph or the phone. */
    static BufferedImage holding(BufferedImage sheet, int what) {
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

    /** A palette colour you can see the room through (for a figure only half remembered). */
    static int faded(java.awt.Color c) { return 150 << 24 | c.getRGB() & 0xffffff; }

    /** The shape of a sheet in one colour (ARGB): someone remembered only as a figure. */
    static BufferedImage silhouette(BufferedImage sheet, int argb) {
        BufferedImage out = new BufferedImage(sheet.getWidth(), sheet.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < sheet.getHeight(); y++) for (int x = 0; x < sheet.getWidth(); x++) if ((sheet.getRGB(x, y) >>> 24) != 0) out.setRGB(x, y, argb);
        return out;
    }
}
