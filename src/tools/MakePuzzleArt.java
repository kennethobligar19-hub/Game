package tools;

import static tools.Canvas.ell;
import static tools.Canvas.minus;
import static tools.Canvas.rect;
import static tools.Canvas.union;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tools.Canvas.P;

/**
 * Puzzle art for the Past house: the inventory / pickup sprites and the two mirror reflections.
 * Run from the project folder:   java -cp out tools.MakePuzzleArt
 * Writes  res/images/items/*.png   i_<id>.png = 16x16 inventory icon (also the sprite on the floor when the item is the same size)
 *                           w_<id>.png = the smaller sprite that sits on furniture in a room
 *         res/images/ui/mirror_wrong.png   the shadow with red eyes (what the fog hides until the three things are placed)
 *         res/images/ui/mirror_truth.png   the MC's real sprite (shown part by part as the hair tie, ID and shoes are placed). Needs res/images/player/mc.png
 *
 * Rules (docs/ART_AND_SOUND.md): only the 32 palette colours, graded like the Past rooms (Palette), alpha only 0 or 255, 1 px dark outline,
 * light from the top-left, 1 art pixel = 1 game pixel (the mirror reflection is the one thing at 3x).
 * The memory-fragment pieces (pane_pieces) are used again by MakeEndgameArt: the four pieces cut from one pane fit together.
 *
 * INHERITANCE: extends ArtTool.   ABSTRACTION: item(name) says which sprite, the switch inside knows how it is drawn.
 * COMPOSITION: each sprite is a Canvas (a grid of letters) that becomes an Img.   ENCAPSULATION: sprites are only built through Canvas methods.
 * DSA: a String[] of sprite names (the build order) and one switch from a name to its maker; HashSet cell sets (union, difference) for the shapes; int[] tables for the cracks of the pane.
 */
public final class MakePuzzleArt extends ArtTool {
    // ---- the items ----
    /** The blue tie from the MC's topknot, as an elastic loop. */
    static Canvas hairtieIcon() {
        Canvas c = new Canvas(16, 16);
        c.shape(minus(ell(8, 8.5, 6.0, 5.2), ell(8, 8.5, 3.9, 3.1)), 'I', 'H', 'J');                  // the band
        c.shape(union(rect(4, 10, 2, 2), rect(10, 11, 3, 2)), 'L');                                    // darker twist where it is wrapped
        c.set(4, 6, 'Q'); c.set(5, 5, 'H'); c.set(6, 4, 'H');                                          // shine
        c.outline('M');
        return c;
    }

    static Canvas hairtieWorld() {
        Canvas c = new Canvas(8, 8);
        c.shape(minus(ell(4, 4, 3.2, 2.9), ell(4, 4, 1.4, 1.1)), 'I', 'H', 'J');
        c.set(2, 2, 'Q');
        c.outline('M');
        return c;
    }

    /** The ID that hangs on the MC's chest, on its lanyard. */
    static Canvas idIcon() {
        Canvas c = new Canvas(16, 16);
        int[][] strap = {{4, 0}, {5, 0}, {5, 1}, {6, 1}, {6, 2}, {7, 2}, {11, 0}, {10, 0}, {10, 1}, {9, 1}, {9, 2}, {8, 2}};
        for (int[] p : strap) c.set(p[0], p[1], 'R');
        c.shape(rect(6, 3, 4, 2), 'S', 'P', 'R');                                                      // the clip
        c.shape(rect(3, 5, 10, 10), 'P', 'Q', 'S');                                                    // the card
        c.shape(rect(5, 7, 3, 4), 'R'); c.set(6, 8, 'P');                                              // the photo
        c.shape(union(rect(9, 7, 3, 1), rect(9, 9, 3, 1), rect(5, 12, 7, 1)), 'R');                    // the lines of text
        c.outline('M');
        return c;
    }

    /** The ID lying on the sofa, its lanyard curled beside it. */
    static Canvas idWorld() {
        Canvas c = new Canvas(12, 8);
        c.shape(rect(1, 1, 7, 6), 'P', 'Q', 'S');
        c.shape(rect(2, 2, 2, 3), 'R');
        c.shape(union(rect(5, 3, 2, 1), rect(5, 5, 2, 1)), 'R');
        int[][] lanyard = {{8, 2}, {9, 2}, {10, 3}, {10, 4}, {9, 5}, {8, 5}};
        for (int[] p : lanyard) c.set(p[0], p[1], 'R');
        c.outline('M');
        return c;
    }

    private static final String[] SHOE = {"..UUUU......",
                                          ".UTTTTU.....",
                                          ".UTTTTTUUU..",
                                          ".UTVTTTTTTU.",
                                          ".UTTTTTTTTTU",
                                          ".UVVVVVVVVVU",
                                          "..UUUUUUUUU."};
    private static final String[] SHOE_W = {".UUU..", "UTTTU.", "UTTTTU", "UVVVVU", ".UUUU."};

    /** Draws a picture of letters onto the canvas at (ox, oy); '.' leaves what is there. */
    private static void stamp(Canvas c, String[] rows, int ox, int oy) {
        for (int y = 0; y < rows.length; y++) for (int x = 0; x < rows[y].length(); x++) if (rows[y].charAt(x) != '.') c.set(ox + x, oy + y, rows[y].charAt(x));
    }

    /** The MC's black shoes, a pair. */
    static Canvas shoesIcon() {
        Canvas c = new Canvas(16, 16);
        stamp(c, SHOE, 3, 1);                                                                          // the back one, then the front one
        stamp(c, SHOE, 1, 8);
        return c;
    }

    /** A pair of shoes lying by the chair. */
    static Canvas shoesWorld() {
        Canvas c = new Canvas(12, 8);
        stamp(c, SHOE_W, 0, 0);
        stamp(c, SHOE_W, 6, 3);
        return c;
    }

    // the three kitchen vessels that sit on the table (same shapes as the water puzzle screen)
    static Canvas pitcher() {
        Canvas c = new Canvas(11, 12);
        c.shape(rect(1, 4, 7, 8), 's', 'u', 'p'); c.shape(rect(2, 1, 5, 3), 's', 'u', 'p'); c.shape(rect(8, 5, 1, 5), 'p');
        c.shape(rect(2, 6, 1, 5), 'u');
        c.outline();
        return c;
    }

    static Canvas mug() {
        Canvas c = new Canvas(9, 8);
        c.shape(rect(1, 1, 6, 6), 's', 'u', 'p'); c.shape(rect(7, 2, 1, 4), 'p'); c.shape(rect(2, 3, 1, 3), 'u');
        c.outline();
        return c;
    }

    static Canvas pot() {
        Canvas c = new Canvas(13, 9);
        c.shape(rect(1, 2, 10, 6), 'o', 'q', 'm'); c.shape(rect(1, 2, 10, 1), 'r'); c.shape(union(rect(0, 3, 1, 2), rect(11, 3, 1, 2)), 'n');
        c.shape(rect(2, 4, 1, 3), 'q');
        c.outline();
        return c;
    }

    private static final String[] CUP = {"................",
                                         "................",
                                         "...OOOOOOOOOO...",
                                         "...OtssssssrO...",
                                         "...OusssssssO...",
                                         "...OusssssssO...",
                                         "...OusssssssO...",
                                         "...OusssssssO...",
                                         "...OusssssssO...",
                                         "....OusssssO....",
                                         "....OusssssO....",
                                         "....OusssssO....",
                                         "....OtyyyyyO....",
                                         "....OOOOOOOO....",
                                         "................",
                                         "................"};
    private static final String[] CUP_W = {"................",
                                           "................",
                                           "...OOOOOOOOOO...",
                                           "...OtssssssrO...",
                                           "...OusssssssO...",
                                           "...OusssssssO...",
                                           "...OuuuuuuuuO...",
                                           "...OuCCCCCCCO...",
                                           "...OuCCCCCBBO...",
                                           "....OuCCCCBO....",
                                           "....OuCCCBBO....",
                                           "....OuCCCBBO....",
                                           "....OtBBBBBO....",
                                           "....OOOOOOOO....",
                                           "................",
                                           "................"};
    private static final String[] NOTE = {"................",
                                          "....OOOOO.......",
                                          "...OuuuuuOOO....",
                                          "..OuutuuuuuuO...",
                                          "..OutuunnnuuO...",
                                          "..OuuuuuuuutO...",
                                          "...OuunnnnuuO...",
                                          "..OuutuuuuuuO...",
                                          "..OuuuunnnuuO...",
                                          "..OtuuuuuuutO...",
                                          "...OuunnuuuuO...",
                                          "..OuuuuuuutuO...",
                                          "...OtuuuuuuO....",
                                          "....OOOtuOO.....",
                                          "........OO......",
                                          "................"};

    /** Papa's papers from the safe: two sheets, one behind the other, ruled with lines of writing. */
    private static final String[] PAPERS = {"................",
                                            "....OOOOOOOOOO..",
                                            "....OuuuuuuuuuO.",
                                            "..OOOOOOOOOOuuO.",
                                            "..OuuuuuuuuOuuO.",
                                            "..OutnnnnnuOuuO.",
                                            "..OuuuuuuuuOuuO.",
                                            "..OunnnnnuuOtuO.",
                                            "..OuuuuuuuuOOOO.",
                                            "..OunnnnnnuuO...",
                                            "..OuuuuuuuuuO...",
                                            "..OutnnnuuuuO...",
                                            "..OuuuuuuuutO...",
                                            "..OOOOOOOOOOO...",
                                            "................",
                                            "................"};

    static Canvas key() {
        Canvas c = new Canvas(16, 16);
        c.shape(minus(ell(4, 6, 3.6, 3.6), ell(4, 6, 1.5, 1.5)), 'G', 'u', '6');                       // the bow
        c.shape(rect(7, 5, 8, 2), 'G', 'u', '6');                                                      // the shaft
        c.shape(union(rect(10, 7, 2, 3), rect(13, 7, 2, 2)), 'G', 'u', '6');                           // the teeth
        c.outline();
        return c;
    }

    /** The notes button in the inventory tab: a spiral notebook (its own sprite; it is NOT the crumpled-paper icon). */
    static Canvas notebook(boolean active) {
        char cover = active ? 'G' : '5', chi = active ? 'u' : '6', clo = active ? '6' : '4';
        Canvas c = new Canvas(22, 19);
        c.shape(rect(4, 2, 17, 15), 'u', 't', 's');                                                    // the pages, seen at the right and bottom edge
        c.shape(rect(3, 1, 16, 14), cover, chi, clo);                                                  // the cover
        c.shape(rect(3, 1, 3, 14), active ? '6' : clo, cover, clo);                                    // the spine strip
        for (int y : new int[]{3, 7, 11}) {                                                            // the spiral rings sticking out on the left
            c.shape(rect(0, y, 5, 1), 'z', 'u', 'p');
            c.set(5, y, 'O');
        }
        c.shape(rect(9, 4, 8, 6), 'u', 't', 's');                                                      // the label
        for (int x = 10; x < 16; x++) c.set(x, 6, 'n');
        for (int x = 10; x < 14; x++) c.set(x, 8, 'n');
        c.shape(rect(18, 1, 1, 14), 'm');                                                              // the elastic band
        c.shape(rect(13, 16, 2, 3), '7', '1', '2');                                                    // the bookmark ribbon
        c.outline();
        return c;
    }

    /**
     * The memory fragments: pieces of one jagged pane of glass (4 pieces), cut from a single 30x30 pane so the four fit together.
     * Piece 0 = top left, 1 = top right, 2 = bottom left, 3 = bottom right.
     */
    static List<Set<P>> panePieces() {
        int[] jv = {0, 0, 1, 1, 2, 2, 1, 0, -1, -1, -2, -2, -1, 0, 1, 2, 2, 1, 0, -1, -2, -1, 0, 1, 1, 0, -1, -1, 0, 0};   // how the vertical crack wanders
        int[] jh = {0, -1, -1, 0, 1, 2, 2, 1, 0, -1, -2, -2, -1, 0, 1, 1, 2, 2, 1, 0, -1, -1, 0, 1, 2, 1, 0, 0, -1, 0};   // how the horizontal crack wanders
        List<Set<P>> cells = new ArrayList<>();
        for (int i = 0; i < 4; i++) cells.add(new HashSet<>());
        for (int y = 0; y < 30; y++) {
            for (int x = 0; x < 30; x++) {
                boolean chipped = (x < 2 && y < 2 - x) || (x > 27 && y < x - 27) || (x < 2 && y > 27 + x - 1) || (x > 27 && y > 56 - x);   // chipped corners
                if (chipped) continue;
                boolean left = x < 15 + jv[y], top = y < 15 + jh[x];
                cells.get((left ? 0 : 1) + (top ? 0 : 2)).add(new P(x, y));
            }
        }
        return cells;
    }

    static Canvas fragment(int k) {
        Set<P> cells = panePieces().get(k);
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE;
        for (P p : cells) { x0 = Math.min(x0, p.x()); y0 = Math.min(y0, p.y()); }
        Set<P> mine = new HashSet<>();
        for (P p : cells) mine.add(new P(p.x() - x0 + 1, p.y() - y0 + 1));
        Canvas c = new Canvas(20, 20);
        c.shape(mine, 'C', 'u', 'B');
        for (int i = 0; i < 6; i++) {                                                                  // a glint across the glass
            for (int[] g : new int[][]{{3 + i, 11 - i}, {4 + i, 11 - i}}) {
                if (mine.contains(new P(g[0], g[1])) && c.get(g[0], g[1]) == 'C') c.set(g[0], g[1], (g[1] == 11 - i && g[0] == 3 + i) ? 't' : 's');
            }
        }
        for (int[] g : new int[][]{{12, 14}, {13, 13}, {11, 8}, {7, 14}, {14, 9}}) {
            if (mine.contains(new P(g[0], g[1])) && c.get(g[0], g[1]) == 'C') c.set(g[0], g[1], 'B');
        }
        c.outline();
        return c;
    }

    /** The names of the sprites made here (each is res/images/items/NAME.png), in the order they are built. */
    private static final String[] ITEM_NAMES = {
        "frag1", "frag2", "frag3", "frag4", "notebook", "notebook_hi",
        "i_hairtie", "i_id", "i_shoes", "i_key", "i_cup", "i_cup_water", "i_note", "i_papers",
        "w_hairtie", "w_id", "w_shoes", "w_pitcher", "w_mug", "w_pot"};

    /** Draws the sprite called `name` (one of ITEM_NAMES). */
    private static Canvas item(String name) {
        switch (name) {
            case "frag1": return fragment(0);
            case "frag2": return fragment(1);
            case "frag3": return fragment(2);
            case "frag4": return fragment(3);
            case "notebook": return notebook(false);
            case "notebook_hi": return notebook(true);
            case "i_hairtie": return hairtieIcon();
            case "i_id": return idIcon();
            case "i_shoes": return shoesIcon();
            case "i_key": return key();
            case "i_cup": return Canvas.fromMap(CUP);
            case "i_cup_water": return Canvas.fromMap(CUP_W);
            case "i_note": return Canvas.fromMap(NOTE);
            case "i_papers": return Canvas.fromMap(PAPERS);
            case "w_hairtie": return hairtieWorld();
            case "w_id": return idWorld();
            case "w_shoes": return shoesWorld();
            case "w_pitcher": return pitcher();
            case "w_mug": return mug();
            case "w_pot": return pot();
            default: throw new IllegalArgumentException("no sprite called " + name);
        }
    }
    private static final String[] OLD_FILES = {"i_bear", "i_towel", "w_towel"};                        // sprites of the earlier mirror items, removed

    // ---- the mirror reflections (100 x 118, the glass of MirrorView) ----
    // The MC's real front sprite (frame 0 of res/images/player/mc.png, 16x32) is shown at 3x (48x96), centred on the glass. Its three parts are the
    // three bands of the mirror: the head (rows 0-14), the body (rows 15-23) and the legs with the shoes (rows 24-31). Until a band is cleared
    // it shows the SHADOW of the same figure (a flat dark silhouette) with red eyes; once the right thing is placed it shows the real sprite.
    private static final int GW = 100, GH = 118;
    private static final int K3 = 3, FX = 26, FY = 11;                  // scale of the sprite, and where its top-left corner sits on the glass

    static Img mcFront() throws java.io.IOException {
        return Img.load(res("res", "images", "player", "mc.png")).crop(0, 0, 16, 32).scale(K3);
    }

    /** The empty glass: a cool grey-green with a diagonal glint and a darker rim, so the dark shadow reads against it. */
    static Img glassBackground() {
        Canvas c = new Canvas(GW, GH);
        c.shape(rect(0, 0, GW, GH), 'B');
        for (int y = 0; y < GH; y++) {
            for (int x = 0; x < GW; x++) {
                if ((x + y * 2) % 47 < 3 && x < 70 && y < 80) c.set(x, y, 'C');                       // a glint streak
                if (x < 2 || y < 2 || x >= GW - 2 || y >= GH - 2 || ((x + y) % 2 == 0 && (x < 5 || x >= GW - 5 || y >= GH - 4))) c.set(x, y, 'A');
            }
        }
        return c.image();
    }

    /** A flat oval under the feet so the figure stands on the glass. */
    static void floorShadow(Img im, char tone) {
        for (P p : ell(50, FY + 32 * K3 + 1, 17, 3)) if ((p.x() + p.y()) % 2 == 0 && im.inside(p.x(), p.y())) im.set(p.x(), p.y(), Palette.argb(tone));
    }

    /** The MC as they really are: the original sprite. */
    static Img truthReflection() throws java.io.IOException {
        Img im = glassBackground();
        floorShadow(im, 'A');
        im.alphaComposite(mcFront(), FX, FY);
        return im;
    }

    /** A shadow in the MC's shape, with red eyes. */
    static Img wrongReflection() throws java.io.IOException {
        Img im = glassBackground();
        floorShadow(im, 'A');
        Img sh = flatShadow(mcFront());
        int[][] eyes = {{5 * K3, 10 * K3}, {9 * K3, 10 * K3}};                                         // the two eyes of the sprite, at 3x
        for (int[] e : eyes) drawEye(sh, e[0], e[1]);
        im.alphaComposite(sh, FX, FY);
        return im;
    }

    /** The sprite's shape, flat dark, with a faint lit edge top-left. */
    private static Img flatShadow(Img spr) {
        Img sh = new Img(spr.width(), spr.height());
        for (int y = 0; y < spr.height(); y++) {
            for (int x = 0; x < spr.width(); x++) {
                if (!spr.isSolid(x, y)) continue;
                boolean rim = !spr.isSolid(x - 1, y) || !spr.isSolid(x, y - 1);
                sh.set(x, y, Palette.argb(rim ? 'k' : 'j'));
            }
        }
        return sh;
    }

    /** One red eye at (x0, y0): a glow (a checker of dark red around it), then a red core in a darker rim. */
    private static void drawEye(Img sh, int x0, int y0) {
        for (int dy = -2; dy < 6; dy++) {
            for (int dx = -2; dx < 8; dx++) {
                int gx = x0 + dx, gy = y0 + dy;
                if ((gx + gy) % 2 == 0 && Img.alpha(sh.get(gx, gy)) > 0) sh.set(gx, gy, Palette.argb('g'));
            }
        }
        for (int dy = 0; dy < 4; dy++) {
            for (int dx = 0; dx < 6; dx++) {
                boolean rim = dy == 0 || dy == 3 || dx == 0 || dx == 5;
                sh.set(x0 + dx, y0 + 1 + dy, Palette.argb(rim ? 'f' : 'e'));
            }
        }
    }

    @Override
    void run(String[] args) throws Exception {
        Path items = res("res", "images", "items");
        Files.createDirectories(items);
        Files.createDirectories(res("res", "images", "ui"));
        for (String name : OLD_FILES) Files.deleteIfExists(items.resolve(name + ".png"));
        for (String name : ITEM_NAMES) item(name).image().save(items.resolve(name + ".png"));
        wrongReflection().save(res("res", "images", "ui", "mirror_wrong.png"));
        truthReflection().save(res("res", "images", "ui", "mirror_truth.png"));
        System.out.println("built " + ITEM_NAMES.length + " item sprites and 2 reflections");
    }

    public static void main(String[] args) throws Exception { new MakePuzzleArt().run(args); }
}
