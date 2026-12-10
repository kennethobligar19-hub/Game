package game.story.art;

import java.awt.image.BufferedImage;

/**
 * The MC sitting in the armchair, seen from the side, facing the coffee table: awake, or passed out with the head dropped forward
 * and the eyes shut. The MC sits down into the seat: the thighs lie along the cushion, the shins hang over its front edge to the
 * floor, and a hand rests in the lap. The head and body are the MC's own, taken from the walk sheet, so it is the same person;
 * the legs and the resting arm are drawn pixel by pixel below, in the sheet's colours.
 * ABSTRACTION: a scene asks for the MC awake or asleep; how the picture is put together is only here.
 * DSA: the legs and the arm are grids of letters, and a letter is looked up in a colour table.
 */
public final class ChairArt {
    private ChairArt() { }

    private static final int W = 24, H = 40;
    private static final int FRAME_W = 16, FACING_EAST = 64;          // the right-facing row of the walk sheet starts at y = 64
    private static final int HEAD_H = 13, BODY_H = 9;                 // rows of that frame: the head, then the body down to the hips
    private static final int BODY_X = 1, BODY_Y = 5;                  // where that frame sits in this picture
    private static final int NECK_X = 8;                              // the point of the frame the head tips about
    private static final String LETTERS = "olpqhnjJsk";
    private static final int[] COLOURS = {
        0x0b0e0d,   // o: outline of the trousers and shoes
        0x3b3b3b,   // l: trousers in the light
        0x292e2d,   // p: trousers
        0x1a1d1c,   // q: trousers in shadow (the far leg)
        0x666164,   // h: shine on a shoe
        0x101025,   // n: outline of the jacket
        0x252241,   // j: sleeve
        0x3f3f74,   // J: sleeve in the light
        0xb5a698,   // s: skin
        0x867882,   // k: skin in shadow
    };
    /** The thigh along the seat, the short shin over its front edge and the shoe: as short as the standing MC's own legs. */
    private static final String[] LEGS = {
        ".llllllllloo.",
        "opppppppppppo",
        "opppppppppppo",
        ".oqqqqqqopppo",
        "........oppo.",
        "........oqpo.",
        "........oqqoo",
        "........oqqho",
        "........ooooo",
    };
    private static final int LEGS_X = 6, LEGS_Y = 25;
    /** The near arm, from the shoulder down to the hand resting on the thigh. */
    private static final String[] ARM = {
        ".nnn.......",
        "nJjjn......",
        "nJjjn......",
        ".nJjjn.....",
        ".nJjjjnnn..",
        "..njjjjjssn",
        "...nnnnnskn",
        "........nn.",
    };
    private static final int ARM_X = 6, ARM_Y = 19;

    private static final int JACKET_SHADE = 0xff0a0a38;

    /** The standing frame's hanging hands (skin and its edge): painted over, since this arm rests in the lap. */
    private static boolean isHand(int rgb) { return rgb == 0xb5a698 || rgb == 0xa7998d || rgb == 0x45283c || rgb == 0x614358; }

    public static BufferedImage awake() { return sitting(0, 0, 0, false); }
    /** The head hangs forward over the chest, the face turned down to the lap. */
    public static BufferedImage asleep() { return sitting(40, 1, 2, true); }

    /** The MC in the chair, the head tipped `tilt` degrees forward about the neck and then moved by (nodX, nodY). */
    private static BufferedImage sitting(int tilt, int nodX, int nodY, boolean eyesShut) {
        BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        for (int y = HEAD_H; y < HEAD_H + BODY_H; y++) {
            for (int x = 0; x < FRAME_W; x++) {
                int argb = Figures.MC.getRGB(x, FACING_EAST + y);
                if ((argb >>> 24) == 0) continue;
                out.setRGB(BODY_X + x, BODY_Y + y, isHand(argb & 0xffffff) ? JACKET_SHADE : argb);
            }
        }
        paint(out, LEGS, LEGS_X, LEGS_Y);
        paint(out, ARM, ARM_X, ARM_Y);
        head(out, Math.toRadians(tilt), nodX, nodY, eyesShut);        // the head last: when it drops it covers the collar
        return out;
    }

    /**
     * The head, turned about the neck so the face points down.
     * DSA: an inverse rotation: each pixel of the picture is turned back to find which pixel of the upright head lands on it,
     * so the turned head has no holes.
     */
    private static void head(BufferedImage out, double angle, int nodX, int nodY, boolean eyesShut) {
        double cos = Math.cos(angle), sin = Math.sin(angle);
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                double dx = x + 0.5 - (BODY_X + NECK_X + nodX), dy = y + 0.5 - (BODY_Y + HEAD_H + nodY);
                int fromX = (int) Math.floor(NECK_X + dx * cos + dy * sin), fromY = (int) Math.floor(HEAD_H - dx * sin + dy * cos);
                if (fromX < 0 || fromX >= FRAME_W || fromY < 0 || fromY >= HEAD_H) continue;
                int argb = Figures.MC.getRGB(fromX, FACING_EAST + fromY);
                if ((argb >>> 24) == 0) continue;
                int rgb = argb & 0xffffff;
                if (eyesShut && (rgb == 0xffffff || rgb == 0xacacac)) argb = 0xffa7998d;
                out.setRGB(x, y, argb);
            }
        }
    }

    private static void paint(BufferedImage out, String[] rows, int left, int top) {
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                int colour = LETTERS.indexOf(rows[y].charAt(x));
                if (colour >= 0) out.setRGB(left + x, top + y, 0xff000000 | COLOURS[colour]);
            }
        }
    }
}
