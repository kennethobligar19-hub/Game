package game.story;

import game.Images;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * The MC on the floor: flat on their back with their eyes shut, then propped up on one elbow. These two are drawn here and put
 * over the first two stand-up frames of res/images/story/mc_fall.png (the others are used as they are). The head is the MC's
 * own, taken from the walk sheet, so it is the same person; the body is drawn pixel by pixel below, in the sheet's colours.
 * ABSTRACTION: Cutscene asks for the fall sheet; how its frames are made is only here.
 * DSA: each body is a grid of letters, and a letter is looked up in a colour table; the lying head is the side view turned a
 * quarter (pixel (x, y) goes to (y, 15 - x)).
 */
final class WakeArt {
    private WakeArt() { }

    private static final int CELL = 32, HEAD_W = 16;
    /** The letters of the grids below, and the colour of each (all from the MC's walk sheet). */
    private static final String LETTERS = "oJjhwWskpqb";
    private static final int[] COLOURS = {
        0x101025,   // o: outline
        0x252241,   // J: jacket
        0x0a0a38,   // j: jacket in shadow
        0x3f3f74,   // h: jacket in the light
        0x6c7c9e,   // w: shirt
        0x949eb5,   // W: shirt in the light
        0xb5a698,   // s: skin
        0x867882,   // k: skin in shadow
        0x292e2d,   // p: trousers
        0x1b1f1e,   // q: trousers in shadow
        0x0b0e0d,   // b: shoes
    };

    /** Flat on their back, head to the left, one knee a little raised. Starts at column 11. */
    private static final String[] LYING = {
        "....ooooo............",
        "...oWWWWho...oo......",
        "..owwwwJJhoooppo.....",
        ".okJJJJJJJJJoppqo..o.",
        "okkJhhhhhJJJqpqppoobo",
        "okJJJJJJJhssqpoqppobb",
        ".oJjjjjjjjskoppoqpqbb",
        ".ojjjjjjjjjjoqqqqqqbb",
        "..oooooooooooooooooo.",
    };

    /** Propped on one elbow, legs still along the floor. Starts at column 0. */
    private static final String[] PROPPED = {
        "......ohJJwwwJJo................",
        ".....ohJJJwWwJJJo...............",
        "....ohJooJwwwJJJJo..............",
        "....oJJoojJJwJJJJJoo............",
        "....oJo.ojJJwJJJJJJJoooo........",
        "...oJJo..ojjJJJJJJJpppppoooooo..",
        "...oJjo...ojjjJJJJppppppppppobbo",
        "...okko....ojjjjjjqqqqqpppppobbo",
        "..okssko....oooooooqqqqqqqqqobbo",
        "..oooooo...........ooooooooooooo",
    };

    /** res/images/story/mc_fall.png with the two floor frames drawn over its stand-up row. */
    static BufferedImage fallSheet() {
        BufferedImage old = Images.load("res/images/story/mc_fall.png");
        if (old == null) return null;
        BufferedImage out = new BufferedImage(old.getWidth(), old.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < old.getHeight(); y++) {
            for (int x = 0; x < old.getWidth(); x++) {
                boolean redrawn = y >= CELL && x < 2 * CELL;
                if (!redrawn) out.setRGB(x, y, old.getRGB(x, y));
            }
        }
        Graphics2D g = out.createGraphics();
        g.drawImage(lying(), 0, CELL, null);
        g.drawImage(propped(), CELL, CELL, null);
        g.dispose();
        return out;
    }

    static BufferedImage lying() {
        BufferedImage out = new BufferedImage(CELL, CELL, BufferedImage.TYPE_INT_ARGB);
        paint(out, LYING, 11, CELL - LYING.length);
        for (int y = 0; y < 13; y++) {                                    // the head: the right-facing frame, face up
            for (int x = 0; x < HEAD_W; x++) {
                int argb = Figures.MC.getRGB(x, 2 * CELL + y);
                if ((argb >>> 24) == 0) continue;
                int rgb = argb & 0xffffff;
                if (rgb == 0xffffff || rgb == 0xacacac) argb = 0xffa7998d;      // the eye is shut
                out.setRGB(y, CELL - HEAD_W + (HEAD_W - 1 - x), argb);
            }
        }
        return out;
    }

    static BufferedImage propped() {
        BufferedImage out = new BufferedImage(CELL, CELL, BufferedImage.TYPE_INT_ARGB);
        paint(out, PROPPED, 0, CELL - PROPPED.length);
        Graphics2D g = out.createGraphics();                              // the head: the front frame, eyes open
        g.drawImage(Figures.MC.getSubimage(0, 0, HEAD_W, 14), 2, CELL - PROPPED.length - 12, null);
        g.dispose();
        return out;
    }

    private static void paint(BufferedImage out, String[] rows, int left, int top) {
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                int colour = LETTERS.indexOf(rows[y].charAt(x));
                if (colour >= 0 && left + x < CELL) out.setRGB(left + x, top + y, 0xff000000 | COLOURS[colour]);
            }
        }
    }
}
