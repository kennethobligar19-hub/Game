package tools;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The title menu's picture (ui/TitleScreen draws it), after the key art of the team's proposal, redrawn in the game's pixel style:
 * a close-up of a dark plank door with TUKTOK gouged into it, the O a brass peephole with an eye looking out, red drips running
 * from the letters and three claw marks at the top right.
 *
 * Run from the project folder:   java -cp out tools.MakeTitleArt
 * Writes  res/images/title/backdrop.png        the door (352 x 192, the whole window)
 *         res/images/title/backdrop_blink.png  the same with the eye in the peephole shut
 *
 * Only the original 32 room colours (docs/ART_AND_SOUND.md); alpha is only 255. Everything is computed (no random numbers), so ToolsCheck
 * can rebuild it and compare.
 *
 * INHERITANCE: extends ArtTool.   ABSTRACTION: run() says what is built; door(), gouge(), drips(), peephole() say how.
 * DSA: the wood is a value-noise field (a hashed lattice, smoothly interpolated) quantized to a colour ramp with the 4x4 Bayer matrix;
 * the gouges are a boolean[][] mask stamped by a tapering brush along each stroke, then shaded by neighbour tests.
 */
public final class MakeTitleArt extends ArtTool {
    private static final Path OUT = res("res", "images", "title");
    private static final int W = 352, H = 192;
    /** The wood, dark to light. */
    private static final char[] RAMP = {'K', 'O', '3', '4', '5', '6'};
    private static final int PLANK = 44, PLANK_X0 = 6;                       // plank width, where the first seam is
    private static final int TOP = 58, LETTER_H = 48;                         // the letters' top and height
    private static final int EYE_X = 300, EYE_Y = TOP + 24, EYE_R = 16;       // the peephole (the O)

    private static int col(char letter) { return Palette.original(letter); }

    // ------------------------------------------------------------------ the wood

    /** A repeatable pseudo-random number in 0..1 for a lattice point. */
    private static double hash(int x, int y) {
        long h = x * 374761393L + y * 668265263L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        return ((h ^ (h >>> 16)) & 0xffff) / 65535.0;
    }

    /** Smooth value noise: the lattice values blended with a smoothstep. */
    private static double noise(double x, double y) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        double fx = x - x0, fy = y - y0, sx = fx * fx * (3 - 2 * fx), sy = fy * fy * (3 - 2 * fy);
        double a = hash(x0, y0), b = hash(x0 + 1, y0), c = hash(x0, y0 + 1), d = hash(x0 + 1, y0 + 1);
        return (a + (b - a) * sx) * (1 - sy) + (c + (d - c) * sx) * sy;
    }

    /** How lit the door is here: warm in the middle of the right part, dark toward the edges (and the left, under the title panel). */
    private static double light(int x, int y) {
        double d = Math.hypot((x - 250) / 150.0, (y - 86) / 105.0);
        return Math.max(0, 1 - d * d * 0.85);
    }

    private static Img door() {
        Img img = new Img(W, H);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int plank = Math.floorDiv(x - PLANK_X0, PLANK), inPlank = Math.floorMod(x - PLANK_X0, PLANK);
            // long flame-like streaks of grain: noise stretched along the plank, different on every plank
            double grain = 0.6 * noise(x / 3.0 + plank * 17, y / 14.0) + 0.4 * noise(x / 1.5 + plank * 31, y / 5.0);
            double v = 0.18 + 0.62 * light(x, y) + 0.32 * (grain - 0.5);
            if (inPlank <= 1 || inPlank >= PLANK - 1) v -= 0.22;                 // the plank edges go darker toward the seam
            v += (Palette.BAYER[y & 3][x & 3] / 16.0 - 0.47) * 0.2;
            int i = (int) Math.max(0, Math.min(RAMP.length - 1, Math.floor(v * RAMP.length)));
            if (inPlank == 0) i = 0;                                            // the seam itself
            img.set(x, y, col(RAMP[i]));
        }
        return img;
    }

    // ------------------------------------------------------------------ the gouges

    /** A stroke from (x0, y0) to (x1, y1): fat in the middle, pointed at both ends, with a little hand-made wobble. */
    private static void gouge(boolean[][] m, double x0, double y0, double x1, double y1, double width) {
        double len = Math.hypot(x1 - x0, y1 - y0);
        int steps = (int) Math.ceil(len * 2);
        for (int s = 0; s <= steps; s++) {
            double t = s / (double) steps, r = width / 2 * Math.pow(Math.sin(Math.PI * Math.min(1, t * 1.08)), 0.55);
            double wob = 0.6 * Math.sin(t * 9 + x0 * 0.3);
            double cx = x0 + (x1 - x0) * t + wob * (y1 - y0) / len, cy = y0 + (y1 - y0) * t - wob * (x1 - x0) / len;
            for (int y = (int) (cy - r - 1); y <= cy + r + 1; y++) for (int x = (int) (cx - r - 1); x <= cx + r + 1; x++)
                if (x >= 0 && y >= 0 && x < W && y < H && Math.hypot(x + 0.5 - cx, y + 0.5 - cy) <= r) m[y][x] = true;
        }
    }

    /** A curve (the bottom of the U) as many short gouges along a quadratic Bezier, so the width tapers only at its two ends. */
    private static void curve(boolean[][] m, double[] p0, double[] p1, double[] p2, double width) {
        int n = 24;
        for (int i = 0; i < n; i++) {
            double t = (i + 0.5) / n, r = width / 2 * Math.pow(Math.sin(Math.PI * t), 0.4);
            double x = (1 - t) * (1 - t) * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0];
            double y = (1 - t) * (1 - t) * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1];
            for (int yy = (int) (y - r - 1); yy <= y + r + 1; yy++) for (int xx = (int) (x - r - 1); xx <= x + r + 1; xx++)
                if (xx >= 0 && yy >= 0 && xx < W && yy < H && Math.hypot(xx + 0.5 - x, yy + 0.5 - y) <= r) m[yy][xx] = true;
        }
    }

    /** TUKT_K (the O is the peephole) and the three claw marks. Each letter leans a little, like the deck's. */
    private static boolean[][] letters() {
        boolean[][] m = new boolean[H][W];
        int t = TOP, b = TOP + LETTER_H;
        // T: a long slash of a bar that runs out to the left, the stem
        gouge(m, 152, t + 10, 196, t + 2, 8);   gouge(m, 175, t + 4, 173, b, 8.5);
        // U
        gouge(m, 199, t + 6, 200, b - 12, 8);   curve(m, new double[]{200, b - 14}, new double[]{202, b + 2}, new double[]{218, b - 12}, 8);
        gouge(m, 219, t + 4, 218, b - 8, 8);
        // K
        gouge(m, 232, t - 2, 231, b + 2, 8.5);  gouge(m, 258, t - 6, 234, t + 26, 8);  gouge(m, 238, t + 22, 262, b + 4, 8.5);
        // T
        gouge(m, 250, t + 6, 290, t - 4, 8);    gouge(m, 270, t + 2, 268, b + 2, 8.5);
        // K (after the O)
        gouge(m, 322, t, 320, b + 2, 8.5);      gouge(m, 344, t - 8, 323, t + 26, 8);  gouge(m, 327, t + 22, 350, b + 4, 8.5);
        // three claw marks at the top right
        for (int i = 0; i < 3; i++) gouge(m, 322 + i * 10, 4 + i * 6, 294 + i * 10, 36 + i * 6, 6);
        return m;
    }

    /** Shades the mask: dark grooves with a shadowed top-left inner wall and a lit bottom-right one, a bright rim along the top-left. */
    private static void carve(Img img, boolean[][] g) {
        for (int y = 1; y < H - 1; y++) for (int x = 1; x < W - 1; x++) {
            if (g[y][x]) {
                boolean upLeftWood = !g[y - 1][x] || !g[y][x - 1], downRightWood = !g[y + 1][x] || !g[y][x + 1];
                img.set(x, y, col(upLeftWood ? 'K' : downRightWood ? '5' : 'O'));
            } else if (g[y + 1][x] || g[y][x + 1]) {
                img.set(x, y, col(g[y + 1][x] && g[y][x + 1] ? 'G' : '6'));             // the rim catches the light (brightest in the corners)
            }
        }
    }

    /** Red drips out of the bottom of the letters, down the grain (the deck's pink, as the palette's muted reds). */
    private static void drips(Img img, boolean[][] g) {
        int[][] at = {{174, 26}, {176, 12}, {201, 18}, {217, 30}, {233, 22}, {260, 14}, {269, 34}, {321, 28}, {348, 16}};
        for (int[] d : at) {
            int x = d[0], y = H - 2;
            while (y > 0 && !g[y][x]) y--;                                      // the bottom of the groove in this column
            if (y == 0) continue;
            int end = Math.min(H - 3, y + d[1]);
            for (int yy = y - 2; yy <= end; yy++) { img.set(x, yy, col(yy < y + 3 ? '7' : '1')); img.set(x + 1, yy, col('2')); }
            img.set(x, end + 1, col('7')); img.set(x + 1, end + 1, col('1')); img.set(x, end + 2, col('2'));
        }
    }

    // ------------------------------------------------------------------ the peephole

    private static void peephole(Img img, boolean open) {
        for (int y = EYE_Y - EYE_R - 2; y <= EYE_Y + EYE_R + 2; y++) for (int x = EYE_X - EYE_R - 2; x <= EYE_X + EYE_R + 2; x++) {
            double dx = x - EYE_X, dy = y - EYE_Y, d = Math.hypot(dx, dy);
            if (d > EYE_R + 1.5) continue;
            char c;
            if (d > EYE_R + 0.5) c = 'O';                                       // a dark ring cut into the wood around it
            else if (d > EYE_R - 0.5 || (d > EYE_R - 5 && d <= EYE_R - 4)) c = 'K';   // outer and inner outline
            else if (d > EYE_R - 4) {                                           // the brass ring, lit from the top left, with rivets
                double a = Math.atan2(dy, dx), face = -(dx + dy) / (d * Math.sqrt(2));
                boolean rivet = Math.abs(Math.sin(a * 4)) < 0.16 && d > EYE_R - 3 && d < EYE_R - 1;
                c = rivet ? (face > 0 ? 'u' : '3') : face > 0.45 ? 'G' : face > -0.35 ? '6' : '4';
            } else c = lens(dx, dy, open);
            img.set(x, y, col(c));
        }
    }

    private static char lens(double dx, double dy, boolean open) {
        double half = 4.6 * (1 - (dx / 8) * (dx / 8));                        // the almond of the eye
        boolean inEye = Math.abs(dx) < 8 && Math.abs(dy) < half;
        boolean rim = Math.abs(dx) < 9 && Math.abs(dy) < half + 1 && !inEye;
        if (rim) return 'K';
        if (inEye && !open) return Math.abs(dy) < 0.6 ? 'K' : dy < 0 ? 'y' : 'o';   // the lid, with its dark seam
        if (inEye) {
            double ir = Math.hypot(dx, dy + 0.4);
            if (ir < 1.6) return 'K';                                          // pupil
            if (dx > -2.2 && dx < -1 && dy > -2.4 && dy < -1.2) return 'u';    // the wet glint
            if (ir < 3.4) return '5';                                          // a brown iris
            if (ir < 4.2) return '3';
            if ((dx > 5 && dx < 6 && dy > 0) || (dx < -5.5 && dx > -6.5 && dy < 0)) return '7';   // red veins
            return dy > 1.2 ? 's' : 't';
        }
        return dx < -3 && dy < -3 && dx + dy > -10 ? 'x' : 'W';                // dark glass, a glare on it
    }

    private static Img picture(boolean open) {
        Img img = door();
        boolean[][] g = letters();
        carve(img, g);
        drips(img, g);
        peephole(img, open);
        return img;
    }

    @Override
    void run(String[] args) throws Exception {
        java.nio.file.Files.createDirectories(OUT);
        List<String> made = new ArrayList<>();
        picture(true).save(OUT.resolve("backdrop.png"));            made.add("backdrop.png");
        picture(false).save(OUT.resolve("backdrop_blink.png"));     made.add("backdrop_blink.png");
        System.out.println("res/images/title: " + String.join(", ", made));
    }

    public static void main(String[] args) throws Exception { new MakeTitleArt().run(args); }
}
