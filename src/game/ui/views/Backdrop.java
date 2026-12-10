package game.ui.views;

import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;


/**
 * The backgrounds of the puzzle screens. Each one shows what you would see where the puzzle is, drawn from the room art's own
 * materials: the kitchen's cabinets and tiles, the office's dark wood panelling and bookshelves, the bedroom's wallpaper, window and
 * rug, the bathroom's small wall tiles and window. Only palette colours (Pal.c), no transparency, edges dithered with the same
 * 4x4 pattern as the room vignette. Each backdrop is drawn once into a 288 x 180 image and then blitted at 1:1.
 */
public final class Backdrop {
    private Backdrop() {}
    public static final String KITCHEN = "kitchen", OFFICE = "office", BEDROOM = "bedroom", RADIO_FLOOR = "radio_floor", BEDROOM_WINDOW = "bedroom_window", BATHROOM = "bathroom", DESK = "desk";
    private static final int W = Screen.PAGE_W, H = Screen.PAGE_H;
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    /** Draws the named backdrop (cached) at the top-left of the current page. */
    public static void draw(Graphics2D g, String name) {
        BufferedImage img = CACHE.get(name);
        if (img == null) { img = build(name); CACHE.put(name, img); }
        g.drawImage(img, 0, 0, null);
    }

    private static BufferedImage build(String name) {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        switch (name) {
            case KITCHEN: kitchen(g); break;
            case OFFICE: office(g); break;
            case RADIO_FLOOR: radioFloor(g); break;
            case BEDROOM: bedroom(g, false); break;
            case BEDROOM_WINDOW: bedroom(g, true); break;
            case BATHROOM: bathroom(g); break;
            default: desk(g); break;
        }
        vignette(g);
        g.dispose();
        return img;
    }

    // ------------------------------------------------------------------ small helpers
    private static void fill(Graphics2D g, int rgb, int x, int y, int w, int h) { g.setColor(Pal.c(rgb)); g.fillRect(x, y, w, h); }

    /** Scatters single pixels of a colour over an area (a fixed pattern, so it never flickers). */
    private static void speckle(Graphics2D g, int rgb, int x, int y, int w, int h, int every) {
        g.setColor(Pal.c(rgb));
        for (int j = y; j < y + h; j++) for (int i = x; i < x + w; i++) if ((((i * 73856093) ^ (j * 19349663)) >>> 7) % every == 0) g.fillRect(i, j, 1, 1);
    }

    /** The darkening towards the screen edges: single dark pixels in the room vignette's 4x4 dither pattern. */
    private static void vignette(Graphics2D g) {
        final int D = 22;
        g.setColor(Pal.DARK);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int d = Math.min(Math.min(x, W - 1 - x), Math.min(y, H - 1 - y));
            if (d >= D) continue;
            int level = (D - d) * 16 / D / 2;
            if (level > Fx.BAYER[y & 3][x & 3]) g.fillRect(x, y, 1, 1);
        }
    }

    private static void books(Graphics2D g, int x, int y, int w, int h, int seed) {
        int[] spine = {0x6b3a37, 0x475a5c, 0x4a5a3c, 0xc9a15a, 0x7d553a, 0x592f2f, 0x6d8283, 0x8a6a3a, 0x483d3c};
        int cx = x + 1;
        int n = seed;
        while (cx < x + w - 3) {
            n = n * 1103515245 + 12345; int r = (n >>> 12) & 0xffff;
            int bw = 3 + r % 3, bh = h - 5 - (r >> 4) % 6;
            if (r % 11 == 0) { cx += 3; continue; }                                    // a gap
            if (cx + bw > x + w - 1) break;
            fill(g, spine[(r >> 8) % spine.length], cx, y + h - bh, bw, bh);
            fill(g, 0x140e0c, cx, y + h - bh, 1, bh);
            fill(g, 0xd5b9aa, cx + 1, y + h - bh + 2, 1, 1);
            cx += bw;
        }
    }

    // ------------------------------------------------------------------ kitchen: the wall above the table
    private static void kitchen(Graphics2D g) {
        // seen from where you stand at the table, facing the far wall: cabinets and tiles, the counter, the floor, then the table in front
        fill(g, 0xd8cdb8, 0, 0, W, 100);                                                // plaster
        for (int row = 0, y = 30; y < 76; y += 8, row++) {                               // white wall tiles in brick bond
            fill(g, 0xc2b69c, 0, y, W, 1);
            for (int x = (row % 2) * 8; x < W; x += 16) fill(g, 0xc2b69c, x, y, 1, 8);
        }
        speckle(g, 0xc2b69c, 0, 30, W, 46, 23);
        // upper cabinets, dark wood with a lighter inset panel and a brass pull
        fill(g, 0x3b2417, 0, 0, W, 30);
        for (int i = 0; i < 3; i++) {
            int x = i * 96;
            fill(g, 0x281f1f, x, 0, 1, 28); fill(g, 0x5a3a26, x + 1, 0, 94, 27);
            fill(g, 0x7d553a, x + 1, 0, 94, 1); fill(g, 0x7d553a, x + 1, 0, 1, 27);
            fill(g, 0x3b2417, x + 8, 5, 80, 17); fill(g, 0x5a3a26, x + 9, 6, 78, 15);
            fill(g, 0x7d553a, x + 9, 6, 78, 1);
            fill(g, 0xc9a15a, x + (i == 1 ? 44 : (i == 0 ? 80 : 12)), 23, 3, 4);
        }
        fill(g, 0x281f1f, 0, 27, W, 1); fill(g, 0x2f2626, 0, 28, W, 2);                 // shadow under the cabinets
        // a utensil rail with hanging spoons, to the right
        fill(g, 0x867067, 196, 38, 80, 1);
        for (int i = 0; i < 4; i++) {
            int x = 204 + i * 20;
            fill(g, 0x5c4c4a, x, 38, 1, 3);
            fill(g, 0x483d3c, x, 41, 1, 12);                                              // handle
            g.setColor(Pal.c(0x7b665f)); g.fillOval(x - 3, 53, 7, 8);                     // the bowl of a ladle
        }
        // the far counter: a light worktop and dark base cabinets
        fill(g, 0xd5b9aa, 0, 76, W, 4); fill(g, 0x9c867c, 0, 80, W, 1);
        fill(g, 0x5a3a26, 0, 81, W, 19); fill(g, 0x281f1f, 0, 81, W, 1);
        for (int i = 0; i < 6; i++) {
            int x = i * 48;
            fill(g, 0x281f1f, x, 81, 1, 17); fill(g, 0x7d553a, x + 1, 82, 46, 1);
            fill(g, 0x3b2417, x + 6, 86, 36, 10); fill(g, 0x4a3022, x + 7, 87, 34, 8);
            fill(g, 0xc9a15a, x + 21, 83, 6, 1);
        }
        fill(g, 0x281f1f, 0, 98, W, 2);                                                  // the kickboard
        // the floor: the kitchen's checker, running up to the table
        for (int y = 100; y < 128; y++) for (int x = 0; x < W; x += 16) {
            boolean dark = (x / 16 + (y - 100) / 16) % 2 == 0;
            fill(g, dark ? 0x867067 : 0xc0a69a, x, y, 16, 1);
        }
        speckle(g, 0x675550, 0, 100, W, 28, 15);
        // the table top: planks with grain, a lit front edge and a dark apron
        fill(g, 0x2f2626, 0, 124, W, 4);                                                 // the table's shadow on the floor
        fill(g, 0x8a5d3f, 0, 128, W, 52);
        for (int y = 134; y < 170; y += 9) fill(g, 0x7d553a, 0, y, W, 1);
        speckle(g, 0x7d553a, 0, 131, W, 39, 17); speckle(g, 0xa8744e, 0, 131, W, 39, 31);
        fill(g, 0xa8744e, 0, 128, W, 3); fill(g, 0x5a3a26, 0, 131, W, 1);
        fill(g, 0x4a3022, 0, 170, W, 10); fill(g, 0x3b2417, 0, 170, W, 1);
    }

    // ------------------------------------------------------------------ office: dark panelling, bookshelves, planks
    private static void office(Graphics2D g) {
        fill(g, 0x3b2417, 0, 0, W, H);
        for (int x = 0; x < W; x += 12) {                                                 // vertical wall boards
            fill(g, 0x4a3022, x + 1, 8, 10, 118);
            fill(g, 0x5a3a26, x + 1, 8, 1, 118);
            fill(g, 0x281f1f, x, 8, 1, 118);
        }
        speckle(g, 0x3b2417, 0, 8, W, 118, 9);
        fill(g, 0x281f1f, 0, 0, W, 8); fill(g, 0x5a3a26, 0, 8, W, 2);                    // crown moulding
        fill(g, 0x5a3a26, 0, 96, W, 3); fill(g, 0x281f1f, 0, 99, W, 1);                  // chair rail
        // bookshelves at both sides
        for (int s = 0; s < 2; s++) {
            int bx = s == 0 ? 4 : 224, bw = 60;
            fill(g, 0x140e0c, bx - 1, 12, bw + 2, 122);
            fill(g, 0x3b2417, bx, 13, bw, 120);
            for (int r = 0; r < 4; r++) {
                int ry = 14 + r * 30;
                fill(g, 0x2f2626, bx + 1, ry, bw - 2, 24);
                books(g, bx + 1, ry, bw - 2, 24, 7 + r * 31 + s * 101);
                fill(g, 0x7d553a, bx, ry + 24, bw, 3); fill(g, 0x281f1f, bx, ry + 27, bw, 1);
            }
        }
        // between them: a framed picture and a wall clock (they sit behind the safe or the pegs)
        fill(g, 0x140e0c, 120, 24, 48, 36); fill(g, 0x8a6a3a, 121, 25, 46, 34); fill(g, 0x2b3a3d, 125, 29, 38, 26);
        fill(g, 0x475a5c, 125, 29, 38, 10); fill(g, 0x4a5a3c, 125, 46, 38, 9);
        // baseboard and the floor
        fill(g, 0x281f1f, 0, 134, W, 2); fill(g, 0x5a3a26, 0, 136, W, 4); fill(g, 0x281f1f, 0, 140, W, 1);
        fill(g, 0x5a3a26, 0, 141, W, 39);
        for (int row = 0, y = 141; y < H; y += 10, row++) {
            fill(g, 0x3b2417, 0, y, W, 1);
            for (int x = (row % 2) * 24; x < W; x += 48) fill(g, 0x3b2417, x, y, 1, 10);
        }
        speckle(g, 0x7d553a, 0, 141, W, 39, 13); speckle(g, 0x3b2417, 0, 141, W, 39, 11);
    }

    // ------------------------------------------------------------------ bedroom: wallpaper, floor, the night window
    private static void bedroom(Graphics2D g, boolean window) {
        fill(g, 0x675550, 0, 0, W, H);
        for (int x = 0; x < W; x += 12) { fill(g, 0x5c4c4a, x, 0, 6, 138); }               // stripes
        for (int y = 6; y < 130; y += 14) for (int x = 3; x < W; x += 12) fill(g, 0x7b665f, x + ((y / 14) % 2) * 6 - 0, y, 2, 2);   // a little flower pattern
        fill(g, 0x3b2417, 0, 0, W, 3);
        fill(g, 0x483d3c, 0, 128, W, 2); fill(g, 0x7d553a, 0, 130, W, 2);                // dado rail
        if (window) {
            fill(g, 0x140e0c, 6, 14, 52, 74); fill(g, 0x5a3a26, 7, 15, 50, 72);
            fill(g, 0x2b3a3d, 11, 19, 42, 64);
            g.setColor(Pal.c(0x475a5c)); g.fillRect(11, 19, 42, 20);                      // a paler band of night sky
            g.setColor(Pal.c(0xc9a15a)); g.fillOval(34, 24, 12, 12);                      // the moon
            g.setColor(Pal.c(0x2b3a3d)); g.fillOval(38, 22, 11, 11);                      // ... just a crescent
            fill(g, 0xd5b9aa, 18, 30, 1, 1); fill(g, 0xd5b9aa, 24, 46, 1, 1); fill(g, 0xd5b9aa, 46, 52, 1, 1); fill(g, 0xd5b9aa, 15, 60, 1, 1);
            fill(g, 0x5a3a26, 31, 19, 2, 64); fill(g, 0x5a3a26, 11, 49, 42, 2);           // the cross bars
            fill(g, 0x7d553a, 4, 86, 56, 4); fill(g, 0x3b2417, 4, 90, 56, 1);              // the sill
        }
        fill(g, 0x281f1f, 0, 132, W, 1); fill(g, 0x3b2417, 0, 133, W, 5);                 // skirting
        fill(g, 0x5a3a26, 0, 138, W, 42);                                                  // floor boards
        for (int row = 0, y = 138; y < H; y += 10, row++) {
            fill(g, 0x3b2417, 0, y, W, 1);
            for (int x = (row % 2) * 20; x < W; x += 40) fill(g, 0x3b2417, x, y, 1, 10);
        }
        speckle(g, 0x7d553a, 0, 138, W, 42, 13); speckle(g, 0x3b2417, 0, 138, W, 42, 11);
        // the rug (the bedroom has one with diamonds), most of it hidden behind the puzzle
        fill(g, 0x140e0c, 56, 150, 176, 30); fill(g, 0x4b2728, 58, 152, 172, 28); fill(g, 0x6b3a37, 58, 152, 172, 1);
        for (int x = 80; x < 220; x += 40) { g.setColor(Pal.c(0x8a6a3a)); g.fillPolygon(new int[]{x, x + 10, x, x - 10}, new int[]{156, 166, 176, 166}, 4); }
    }

    // ------------------------------------------------------------------ bedroom floor: the radio stands on the rug
    private static void radioFloor(Graphics2D g) {
        // looking down at the floor from where you stand: a strip of wallpaper far away, then boards and the rug the radio sits on
        fill(g, 0x675550, 0, 0, W, 26);
        for (int x = 0; x < W; x += 12) fill(g, 0x5c4c4a, x, 0, 6, 26);
        fill(g, 0x281f1f, 0, 22, W, 1); fill(g, 0x3b2417, 0, 23, W, 4);                  // skirting
        fill(g, 0x5a3a26, 0, 27, W, 153);
        for (int row = 0, y = 27; y < H; y += 10, row++) {
            fill(g, 0x3b2417, 0, y, W, 1);
            for (int x = (row % 2) * 20; x < W; x += 40) fill(g, 0x3b2417, x, y, 1, 10);
        }
        speckle(g, 0x7d553a, 0, 27, W, 153, 13); speckle(g, 0x3b2417, 0, 27, W, 153, 11);
        // the rug: dark red with a gold border and a row of diamonds, running off the bottom
        fill(g, 0x140e0c, 14, 36, 260, 150); fill(g, 0x8a6a3a, 16, 38, 256, 146); fill(g, 0x4b2728, 20, 42, 248, 142);
        for (int x = 20; x < 268; x += 6) { fill(g, 0xc9a15a, x, 44, 2, 1); fill(g, 0xc9a15a, x, 160, 2, 1); }
        for (int x = 56; x < 250; x += 44) { g.setColor(Pal.c(0x8a6a3a)); g.fillPolygon(new int[]{x, x + 10, x, x - 10}, new int[]{156, 166, 176, 166}, 4); }
        speckle(g, 0x592f2f, 20, 42, 248, 142, 7);
        // the radio's shadow on the rug (a dither, no transparency)
        g.setColor(Pal.c(0x281f1f));
        for (int y = 140; y < 158; y++) for (int x = 34; x < 256; x++) if (((x + y) & 1) == 0 && Fx.BAYER[y & 3][x & 3] < (158 - y) * 16 / 18) g.fillRect(x, y, 1, 1);
    }

    // ------------------------------------------------------------------ bathroom: small wall tiles, the window, the sink cabinet
    private static void bathroom(Graphics2D g) {
        fill(g, 0xac958b, 0, 0, W, 134);
        g.setColor(Pal.c(0x917a70));
        for (int y = 0; y < 134; y += 8) g.fillRect(0, y, W, 1);
        for (int x = 0; x < W; x += 8) g.fillRect(x, 0, 1, 134);
        speckle(g, 0xc0a69a, 0, 0, W, 134, 9);
        fill(g, 0x7b665f, 0, 0, W, 3); fill(g, 0x5c4c4a, 0, 3, W, 1);                     // a trim along the top
        fill(g, 0x675550, 0, 118, W, 2); fill(g, 0xc0a69a, 0, 120, W, 1);                  // a band of darker tiles above the counter
        for (int x = 0; x < W; x += 8) { fill(g, 0x9c867c, x, 121, 8, 13); fill(g, 0x7b665f, x, 121, 1, 13); }
        // the little window beside the mirror (the bathroom has one), night outside
        fill(g, 0x140e0c, 216, 18, 56, 70); fill(g, 0x7b665f, 217, 19, 54, 68); fill(g, 0x2b3a3d, 221, 23, 46, 60);
        fill(g, 0x475a5c, 221, 23, 46, 14);
        fill(g, 0xd5b9aa, 232, 44, 1, 1); fill(g, 0xd5b9aa, 255, 36, 1, 1); fill(g, 0xd5b9aa, 244, 62, 1, 1);
        fill(g, 0x7b665f, 243, 23, 2, 60); fill(g, 0x7b665f, 221, 52, 46, 2);
        fill(g, 0xac958b, 213, 88, 62, 4); fill(g, 0x7b665f, 213, 92, 62, 1);             // the sill
        // the counter: white porcelain edge, then the wooden cabinet with its doors
        fill(g, 0xd5b9aa, 0, 134, W, 4); fill(g, 0x9c867c, 0, 138, W, 1);
        fill(g, 0x3b2417, 0, 139, W, 41);
        for (int i = 0; i < 2; i++) {
            int x = 6 + i * 140;
            fill(g, 0x5a3a26, x, 143, 134, 36); fill(g, 0x7d553a, x, 143, 134, 1);
            fill(g, 0x3b2417, x + 6, 148, 122, 26); fill(g, 0x4a3022, x + 7, 149, 120, 24);
        }
    }

    // ------------------------------------------------------------------ the office desk, under the crumpled paper
    private static void desk(Graphics2D g) {
        fill(g, 0x5a3a26, 0, 0, W, H);
        for (int row = 0, y = 0; y < H; y += 20, row++) {                                 // planks running across
            fill(g, 0x3b2417, 0, y, W, 1);
            for (int x = (row % 2) * 30; x < W; x += 90) fill(g, 0x3b2417, x, y, 1, 20);
        }
        speckle(g, 0x7d553a, 0, 0, W, H, 9); speckle(g, 0x3b2417, 0, 0, W, H, 8);
        fill(g, 0x140e0c, 34, 6, 220, 168); fill(g, 0x2f3a2b, 36, 8, 216, 164);         // a green leather blotter
        fill(g, 0x4a5a3c, 36, 8, 216, 1); fill(g, 0x4a5a3c, 36, 8, 1, 164);
        speckle(g, 0x4a5a3c, 36, 8, 216, 164, 29);
        fill(g, 0x140e0c, 262, 100, 3, 44); fill(g, 0xc9a15a, 262, 100, 1, 44);            // a pen
        fill(g, 0xd5b9aa, 262, 140, 3, 4);
    }
}
