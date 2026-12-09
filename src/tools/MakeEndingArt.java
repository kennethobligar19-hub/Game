package tools;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The picture for the ending where the MC leaves the truth behind: the OUTSIDE of the apartment building at dusk (brick, lit windows,
 * the door with two steps, a street lamp). The mother is not in the picture: story/scenes/Ending draws her over it (res/images/npc/mother_walk.png).
 *
 * Run from the project folder:   java -cp out tools.MakeEndingArt
 * Writes  res/images/ending/apartment.png   (320 x 192)
 *
 * Only the original 32 room colours (docs/ART_AND_SOUND.md), alpha only 255. Nothing is random, so ToolsCheck can rebuild it and compare.
 *
 * INHERITANCE: extends ArtTool.   ABSTRACTION: run() says what is built; apartment() says how.
 * DSA: the dusk sky, the light from the lamp and the door and the dark corners are ordered dithering (the 4x4 Bayer matrix): a pixel is the
 * lit colour or the plain one, never a blend, so the picture keeps its 32 colours.
 */
public final class MakeEndingArt extends ArtTool {
    private static final Path OUT = res("res", "images", "ending");
    private static final int W = 320, H = 192, HORIZON = 148;

    private static int c(char letter) { return Palette.original(letter); }
    private static void rect(Img im, int x, int y, int w, int h, char l) { im.fillRect(x, y, w, h, c(l)); }
    private static boolean bayer(int x, int y, double level) { return Palette.BAYER[y & 3][x & 3] < Math.round(level * 16); }

    static Img apartment() {
        Img im = new Img(W, H);
        // the dusk sky: dark at the top, warm at the horizon, each band a dither into the next
        char[] stops = {'A', 'B', '7', 'G'};
        for (int y = 0; y < HORIZON; y++) for (int x = 0; x < W; x++) {
            double pos = y * 3.0 / HORIZON; int i = Math.min(2, (int) pos);
            im.set(x, y, c(bayer(x, y, pos - i) ? stops[i + 1] : stops[i]));
        }
        // the building next door on the left, only a dark shape with two lit windows
        rect(im, 0, 44, 52, HORIZON + 8 - 44, 'v');
        rect(im, 0, 44, 52, 2, 'O');
        for (int[] w : new int[][]{{10, 58}, {32, 58}, {10, 92}, {32, 92}}) { rect(im, w[0], w[1], 10, 14, 'W'); if (w[0] == 32 && w[1] == 92) rect(im, w[0] + 1, w[1] + 1, 8, 12, 'G'); }
        // the apartment building: brick, rows of mortar, a roof edge
        rect(im, 64, 16, 200, 132, 'n');
        for (int y = 18; y < 148; y++) for (int x = 64; x < 264; x++) {
            boolean row = (y - 18) % 6 == 0, seam = ((x - 64) + ((y - 18) / 6 % 2) * 6) % 12 == 0;
            if (row || seam) im.set(x, y, c('m'));
        }
        rect(im, 60, 12, 208, 6, 'W'); rect(im, 60, 12, 208, 1, 'x');
        // windows: 4 across, 2 rows; some lit warm (a dither of two golds), the rest dark glass with a cross
        for (int row = 0; row < 2; row++) for (int col = 0; col < 4; col++) {
            int wx = 78 + col * 44, wy = 28 + row * 40;
            rect(im, wx - 2, wy - 2, 30, 30, 'W');
            boolean lit = (row == 0 && (col == 1 || col == 3)) || (row == 1 && col == 0);
            for (int y = wy; y < wy + 26; y++) for (int x = wx; x < wx + 26; x++)
                im.set(x, y, c(lit ? (bayer(x, y, (y - wy) / 26.0) ? '6' : 'G') : (bayer(x, y, 0.3) ? 'B' : 'A')));
            rect(im, wx + 12, wy, 2, 26, 'W'); rect(im, wx, wy + 12, 26, 2, 'W');
            rect(im, wx - 4, wy + 28, 34, 3, 'x');
        }
        // the entrance: a dark frame, a wooden door with a lit pane, the number plate, a lamp over it
        rect(im, 140, 94, 40, 54, 'W');
        rect(im, 144, 98, 32, 50, 'x'); rect(im, 144, 98, 32, 2, 'y');
        rect(im, 148, 102, 24, 12, 'G'); rect(im, 159, 102, 2, 12, 'W');
        rect(im, 148, 120, 10, 24, 'w'); rect(im, 162, 120, 10, 24, 'w');
        rect(im, 170, 124, 2, 4, 'G');                                                // the handle
        rect(im, 154, 84, 12, 8, 'W'); rect(im, 155, 85, 10, 6, 'u');                 // the plate
        rect(im, 158, 86, 4, 4, 'O');
        rect(im, 158, 90, 4, 2, 'W');
        // the pavement: slabs with seams, a kerb and the road
        for (int y = 148; y < H; y++) for (int x = 0; x < W; x++) {
            int row = (y - 148) / 14;
            boolean seamRow = (y - 148) % 14 == 0, seamCol = (x + row * 23) % 46 == 0;
            im.set(x, y, c(seamRow || seamCol ? 'o' : (((x + row * 23) / 46) % 2 == 0 ? 'r' : 'q')));
        }
        rect(im, 134, 148, 52, 4, 'z'); rect(im, 138, 152, 44, 3, 'y');               // two steps to the door
        rect(im, 0, 176, W, 4, 'z'); rect(im, 0, 180, W, H - 180, 'm');               // the kerb and the road
        for (int x = 8; x < W; x += 40) rect(im, x, 187, 20, 2, 'q');
        // the street lamp on the right
        rect(im, 288, 70, 3, 106, 'W'); rect(im, 280, 66, 19, 4, 'W'); rect(im, 283, 70, 13, 4, 'G');
        // the lights: a dithered glow round the lamp, the door's plate and the lit windows, pavement and wall catching it
        double[][] lights = {{289, 74, 56}, {160, 90, 46}};
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            double best = 0;
            for (double[] l : lights) { double d = Math.hypot(x - l[0], y - l[1]) / l[2]; if (d < 1) best = Math.max(best, 1 - d); }
            if (best <= 0 || !bayer(x, y, best * 0.5)) continue;
            int p = im.get(x, y);
            if (p == c('n')) im.set(x, y, c('6')); else if (p == c('r')) im.set(x, y, c('z')); else if (p == c('q')) im.set(x, y, c('r'));
            else if (p == c('m')) im.set(x, y, c('p')); else if (p == c('x')) im.set(x, y, c('y'));
        }
        // dark corners (a vignette): the darker colour in a dither towards the edges
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            double d = Math.hypot((x - W / 2.0) / (W / 2.0), (y - H / 2.0) / (H / 2.0));
            if (d > 0.9 && bayer(x, y, (d - 0.9) / 0.5)) im.set(x, y, c('O'));
        }
        return im;
    }

    @Override
    void run(String[] args) throws Exception {
        Files.createDirectories(OUT);
        apartment().save(OUT.resolve("apartment.png"));
        System.out.println("res/images/ending: apartment.png");
    }

    public static void main(String[] args) throws Exception { new MakeEndingArt().run(args); }
}
