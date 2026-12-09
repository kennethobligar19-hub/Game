package tools;


import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tools.Canvas.P;

/**
 * Art for the end of the game: the shadow chase, the emptied living room, the picture in the frame and the boss room.
 *
 * Run from the project folder:   java -cp out tools.MakeEndgameArt
 * Needs res/images/player/mc.png and the Past room art in res/images/past/ (with their _over depth layers).
 * Writes res/images/endgame/
 *     shadow.png            the chasing shadow: an unnameable wobbling mass with mismatched red eyes (same layout as mc.png)
 *     boss.png              the giant shadow: the same mass, 4 frames of 64x96 side by side
 *     mc_shadow.png         the MC's own shadow (his front frame, flat dark, 16x32): what the boss shrinks into when it is beaten
 *     crate.png, chair.png  furniture that falls (the chase)
 *     shard.png             a light shard of the chase (8x8)
 *     door_west.png, door_east.png   a door in a side wall (cut from the Past living room)
 *     empty_living.png (+ _over.png/.txt)  the living room after that night, 320x192: only the table and the empty photo frame
 *     tangled.png (+ _over.png/.txt)       the boss room, 320x192: pieces of every room, mixed up
 *     piece1..4.png         the four pieces of the pane at 3x (90x90 each, in their place in the frame)
 *     picture.png           the picture behind the glass (PLACEHOLDER), 90x90
 *
 * Rules as everywhere (docs/ART_AND_SOUND.md): only palette colours graded like the Past (the MC's own colours and the red eyes are
 * the one exception, as in the mirror), alpha 0 or 255, 1 art pixel = 1 game pixel (the pieces and the boss are drawn at 3x, like the
 * mirror reflection).
 *
 * INHERITANCE: extends ArtTool.   ABSTRACTION: each picture has its own method (shadowSheet, boss, mcShadow, emptyLivingRoom, tangled, ...).
 * POLYMORPHISM: emptyLivingRoom and tangled return the same Result (picture, depth layer, lines), so main writes both with one loop.
 * COMPOSITION: a Result HAS a picture, its depth layer and the lines of the _over.txt; a PastRoom HAS its art and its standing objects.
 * ENCAPSULATION: the boss room's random choices live in one PyRandom (seed 404), nothing else touches it.
 * DSA: PyRandom (Mersenne Twister, same numbers as the old Python tool) picks the strips and blocks; a List of candidate floor blocks
 * (rectangles that touch no standing object); a List sorted palette + "nearest colour" search (min of squared distance) keeps the colours inside the palette.
 */
public final class MakeEndgameArt extends ArtTool {
    private static final Path PAST = res("res", "images", "past");
    private static final Path OUT = res("res", "images", "endgame");

    /** A finished picture with its depth layer (_over.png) and the lines of its _over.txt. */
    static final class Result {
        private final Img image;
        private final Img over;
        private final List<String> lines;
        Result(Img image, Img over, List<String> lines) { this.image = image; this.over = over; this.lines = lines; }
        Img image() { return image; }
        Img over() { return over; }
        List<String> lines() { return lines; }
    }

    /** The standing objects of a Past room: the rows of <stem>_over.txt (x, y, w, h, base) and the _over.png they are cut from. */
    static final class PastRoom {
        private final Img art;
        private final List<int[]> rects;
        private final Img over;
        PastRoom(Img art, List<int[]> rects, Img over) { this.art = art; this.rects = rects; this.over = over; }
        Img art() { return art; }
        List<int[]> rects() { return rects; }
        Img over() { return over; }
    }

    private static Img past(String name) throws IOException { return Img.load(PAST.resolve(name)); }

    private static Img overOf(String stem) throws IOException { return past(stem + "_over.png"); }

    private static List<int[]> overRects(String stem) throws IOException {
        List<int[]> rows = new ArrayList<>();
        for (String line : Files.readAllLines(PAST.resolve(stem + "_over.txt"))) {
            if (line.isBlank()) continue;
            String[] t = line.trim().split("\\s+");
            int[] r = new int[t.length];
            for (int i = 0; i < t.length; i++) r[i] = Integer.parseInt(t[i]);
            rows.add(r);
        }
        return rows;
    }

    private static int rgba(char letter) { return Palette.argb(letter); }

    /** A picture read from rows of palette letters ('.' = empty). */
    private static Img fromMap(String[] rows) { return Canvas.fromMap(rows).image(); }

    // ---- the shadow: an unnameable mass (not a copy of the MC) ----
    /** One lump of the mass: its centre, its radius, how far it wobbles (ax, ay) and where in the wobble it starts. */
    private static final class Ball {
        private final double x;
        private final double y;
        private final double r;
        private final double ax;
        private final double ay;
        private final double ph;
        Ball(double x, double y, double r, double ax, double ay, double ph) { this.x = x; this.y = y; this.r = r; this.ax = ax; this.ay = ay; this.ph = ph; }
        double x() { return x; }
        double y() { return y; }
        double r() { return r; }
        double ax() { return ax; }
        double ay() { return ay; }
        double ph() { return ph; }
    }

    /** One red eye: its corner and size. The eyes do not match, on purpose. */
    private static final class Eye {
        private final int x;
        private final int y;
        private final int w;
        private final int h;
        Eye(int x, int y, int w, int h) { this.x = x; this.y = y; this.w = w; this.h = h; }
        int x() { return x; }
        int y() { return y; }
        int w() { return w; }
        int h() { return h; }
    }

    private static final int FRAMES = 4;           // frames of one wobble loop
    private static final double BODY = 0.35, SMOKE = 0.14;   // field levels: a single lump is solid out to its radius, smoky a little past it

    /** The mass at one moment of its wobble: where the lumps run together (summed smooth fields (metaballs)) the body is, around it a smoky edge. */
    private static Img mass(int w, int h, List<Ball> balls, double phase, double shiftX, List<Eye> eyes) {
        boolean[][] body = new boolean[h][w];
        boolean[][] smoke = new boolean[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double f = 0;
                for (Ball b : balls) {
                    double bx = b.x() + shiftX * (1 - b.y() / h) + b.ax() * Math.sin(2 * Math.PI * (phase + b.ph()));        // the top leans most
                    double by = b.y() + b.ay() * Math.cos(2 * Math.PI * (phase * 2 + b.ph()));
                    double reach = 1.6 * b.r(), d2 = (x + 0.5 - bx) * (x + 0.5 - bx) + (y + 0.5 - by) * (y + 0.5 - by);
                    if (d2 < reach * reach) f += Math.pow(1 - d2 / (reach * reach), 2);       // a lump fades out smoothly at 1.6 x its radius
                }
                body[y][x] = f >= BODY;
                smoke[y][x] = f >= SMOKE && f < BODY && (x + y) % 2 == 0;                  // a dithered fringe, like drifting smoke
            }
        }
        Img im = new Img(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (body[y][x]) {
                    boolean rim = x == 0 || y == 0 || !body[y][x - 1] || !body[y - 1][x];     // a faint rim on the top-left, like the old silhouette
                    im.set(x, y, rgba(rim ? 'k' : 'j'));
                } else if (smoke[y][x]) {
                    im.set(x, y, rgba('k'));
                }
            }
        }
        for (Eye e : eyes) {
            for (int dy = -1; dy <= e.h(); dy++) {                                       // a dark red glow around the eye, on a checker
                for (int dx = -1; dx <= e.w(); dx++) {
                    boolean core = dx >= 0 && dy >= 0 && dx < e.w() && dy < e.h();
                    int x = e.x() + dx, y = e.y() + dy;
                    if (!im.inside(x, y)) continue;
                    if (core) im.set(x, y, rgba('e'));
                    else if ((x + y) % 2 == 0 && Img.alpha(im.get(x, y)) != 0) im.set(x, y, rgba('g'));
                }
            }
        }
        return im;
    }

    /** The chasing shadow: 4 rows (down, left, right, up) x 4 frames of 16x32, the same layout as mc.png, so Shadow.java needs no change. */
    private static Img shadowSheet() {
        List<Ball> balls = List.of(
            new Ball(8, 27, 5.0, 1.6, 0.6, 0.0), new Ball(8, 20, 3.8, 1.4, 1.0, 0.2), new Ball(8, 13, 3.2, 1.6, 1.2, 0.5),
            new Ball(9, 7, 3.0, 1.8, 1.4, 0.7), new Ball(11, 2.5, 1.6, 1.2, 1.2, 0.3), new Ball(4, 17, 1.8, 1.4, 1.0, 0.9),
            new Ball(2.5, 24, 1.8, 1.0, 1.0, 0.4), new Ball(13, 22, 2.0, 1.2, 1.2, 0.1), new Ball(14.5, 27, 1.8, 1.0, 1.0, 0.6),
            new Ball(3, 31, 1.6, 1.0, 0.4, 0.8), new Ball(12, 31, 1.8, 1.0, 0.4, 0.3), new Ball(7.5, 31, 1.6, 1.0, 0.4, 0.0));
        double[] lean = {0, -2.2, 2.2, 0};                                                // down, left, right, up: the top leans the way it goes
        Img sheet = new Img(16 * FRAMES, 32 * 4);
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < FRAMES; col++) {
                List<Eye> eyes = new ArrayList<>();                                   // row 3 faces away: no eyes
                if (row == 0) eyes = List.of(new Eye(6, 11, 2, 2), new Eye(10, 8, 2, 1), new Eye(8, 16, 1, 1));
                else if (row == 1) eyes = List.of(new Eye(3, 10, 2, 2), new Eye(6, 14, 1, 1));
                else if (row == 2) eyes = List.of(new Eye(11, 10, 2, 2), new Eye(9, 14, 1, 1));
                sheet.paste(mass(16, 32, balls, col / (double) FRAMES, lean[row], eyes), col * 16, row * 32);
            }
        }
        return sheet;
    }

    /** The boss: the same unnameable thing, giant. FRAMES frames side by side, each BOSS_W x BOSS_H, writhing and blinking its eyes out of step. */
    private static final int BOSS_W = 64, BOSS_H = 96;

    private static Img boss() {
        List<Ball> balls = List.of(
            new Ball(32, 64, 18, 2.0, 1.5, 0.0), new Ball(29, 42, 14, 3.0, 2.0, 0.25), new Ball(36, 24, 8, 3.0, 3.0, 0.5),
            new Ball(38, 14, 3.5, 2.0, 3.0, 0.1), new Ball(42, 8, 3.0, 2.5, 2.5, 0.2), new Ball(48, 3, 2.2, 2.5, 2.0, 0.3),
            new Ball(22, 18, 3.0, 2.0, 2.0, 0.6), new Ball(19, 12, 2.2, 2.0, 2.0, 0.7),
            new Ball(15, 48, 5.5, 2.0, 2.0, 0.3), new Ball(9, 58, 4.5, 2.5, 2.0, 0.4), new Ball(6, 68, 3.5, 2.5, 1.5, 0.5),
            new Ball(5, 78, 3.0, 2.5, 1.5, 0.6), new Ball(4, 88, 2.2, 2.0, 1.5, 0.7),
            new Ball(50, 44, 5.5, 2.0, 2.0, 0.8), new Ball(56, 37, 4.2, 2.5, 2.0, 0.9), new Ball(60, 28, 3.4, 2.5, 2.0, 0.0),
            new Ball(60, 19, 2.6, 2.0, 2.0, 0.1), new Ball(57, 11, 2.0, 2.0, 2.0, 0.15),
            new Ball(14, 36, 3.2, 2.0, 2.0, 0.2), new Ball(8, 30, 2.6, 2.5, 2.0, 0.3), new Ball(4, 24, 2.0, 2.0, 2.0, 0.4),
            new Ball(32, 82, 16, 2.0, 1.0, 0.5),
            new Ball(14, 91, 3.0, 1.5, 1.5, 0.6), new Ball(24, 94, 2.6, 1.5, 1.5, 0.7), new Ball(34, 94, 3.0, 1.5, 1.5, 0.8),
            new Ball(44, 92, 2.6, 1.5, 1.5, 0.9), new Ball(52, 91, 3.0, 1.5, 1.5, 0.0));
        Img sheet = new Img(BOSS_W * FRAMES, BOSS_H);
        for (int f = 0; f < FRAMES; f++) {
            List<Eye> eyes = new ArrayList<>(List.of(new Eye(24, 34, 4, 5), new Eye(36, 30, 5, 6), new Eye(31, 42, 2, 3), new Eye(45, 41, 2, 2)));
            if (f % 2 == 0) eyes.add(new Eye(18, 44, 2, 2));                              // some eyes open and shut, out of step
            else eyes.add(new Eye(40, 52, 2, 2));
            if (f == 2) eyes.remove(2);
            sheet.paste(mass(BOSS_W, BOSS_H, balls, f / (double) FRAMES, 0, eyes), f * BOSS_W, 0);
        }
        return sheet;
    }

    /** The MC's own shadow: his front frame as a flat dark silhouette, no eyes. The boss shrinks into this when it is beaten. */
    private static Img mcShadow() throws IOException {
        Img mc = Img.load(res("res", "images", "player", "mc.png")).crop(0, 0, 16, 32);
        Img out = new Img(16, 32);
        for (int y = 0; y < 32; y++) for (int x = 0; x < 16; x++) if (mc.isSolid(x, y)) out.set(x, y, rgba(!mc.isSolid(x - 1, y) || !mc.isSolid(x, y - 1) ? 'k' : 'j'));
        return out;
    }

    private static final String[] SHARD = {   // 8x8 light shard of the chase: pale glass, a cool shade on the right
        "...O....",
        "..OuO...",
        "..OuCO..",
        ".OuuCBO.",
        ".OuCCBO.",
        "..OCBO..",
        "..OBO...",
        "...O....",
    };

    private static final String[] CRATE = {   // 16x16 wooden crate, light from the top-left
        "OOOOOOOOOOOOOOOO",
        "O66666666666665O",
        "O6GG6666666G655O",
        "O6G66666666G655O",
        "O66O5555555O655O",
        "O65O6666666O555O",
        "O65O6666666O555O",
        "O65OOOOOOOOO555O",
        "O65O6666666O555O",
        "O65O6666666O555O",
        "O65O6666666O555O",
        "O66O5555555O655O",
        "O6G66666666G655O",
        "O65555555555554O",
        "O44444444444444O",
        "OOOOOOOOOOOOOOOO",
    };

    // ---- the emptied living room ----
    /** Dithered darkening towards the edges (no semi-transparent pixels), like the room art. */
    private static void vignette(Img im, double strength, char dark, double start) {
        int w = im.width(), h = im.height();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double dx = Math.abs(x - w / 2.0) / (w / 2.0), dy = Math.abs(y - h / 2.0) / (h / 2.0);
                double v = Math.max(0.0, (Math.max(dx, dy) - start) / (1 - start)) * strength;
                if (v * 16 > Palette.BAYER[y % 4][x % 4] + 0.5) im.set(x, y, rgba(dark));
            }
        }
    }

    /**
     * The living room after that night: everything gone but the low table in the middle, the empty photo frame standing on it.
     * Cut from the Past living room: its wallpaper (a clean strip between the window and the plant) and its planks (a clean patch
     * above the rug) repeated over the whole room; its side walls with the doorways, and the bottom wall with the front door, kept.
     */
    private static Result emptyLivingRoom() throws IOException {
        Img lr = past("living_room.png");
        int w = lr.width(), h = lr.height();
        Img im = new Img(w, h);
        Img wall = lr.crop(250, 0, 262, WALL_H), floor = lr.crop(72, 52, 248, 84);
        for (int x = 0; x < w; x += wall.width()) im.paste(wall, x, 0);
        for (int y = WALL_H, row = 0; y < h; y += floor.height(), row++) {                    // each row of the patch shifted, so it
            for (int x = -(row * 67) % floor.width(); x < w; x += floor.width()) im.paste(floor, x, y);   // does not line up
        }
        darker(im, 0.8);                                                     // the lamps are off: only the table stays lit
        im.paste(lr.crop(0, WALL_H, 8, h), 0, WALL_H);                     // the side walls and their doorways
        im.paste(lr.crop(w - 4, WALL_H, w, h), w - 4, WALL_H);
        im.paste(lr.crop(0, h - 3, w, h), 0, h - 3);                       // the bottom wall
        im.paste(lr.crop(136, 180, 184, h), 136, 180);                     // and the front door in it
        // the table and the photo frame standing on it, empty: its glass is missing
        Img table = overOf("living_room").crop(TABLE_X, TABLE_Y, TABLE_X + 48, TABLE_Y + 32);
        im.alphaComposite(table, TABLE_X, TABLE_Y);
        Img frame = fromMap(new String[]{
            "OOOOOOOOO",
            "OG66666GO",
            "O6OOOOO5O",
            "O6OAAAO5O",
            "O6OAAAO5O",
            "O6OAAAO5O",
            "O6OAAAO5O",
            "O6OOOOO5O",
            "OG55555GO",
            "OOOOOOOOO",
            "..O...O.."});
        im.alphaComposite(frame, TABLE_X + 20, TABLE_Y - 4);
        vignette(im, 0.7, 'O', 0.7);
        // depth layer: the table with the frame
        int top = TABLE_Y - 4;
        Img over = new Img(w, h);
        over.paste(im.crop(TABLE_X, top, TABLE_X + 48, TABLE_Y + 32), TABLE_X, top);
        return new Result(im, over, List.of(TABLE_X + " " + top + " 48 " + (TABLE_Y + 32 - top) + " " + (TABLE_Y + 32)));
    }
    private static final int WALL_H = 33, TABLE_X = 136, TABLE_Y = 100;   // the back wall's height; the table, where it stands in the room

    /** Thin side walls and the bottom edge below the back wall: `edge` on the outermost line, `inner` on the rest. */
    private static void sideWalls(Img im, char inner, char edge) {
        int w = im.width(), h = im.height();
        for (int y = 32; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (x < 4 || x >= w - 4) im.set(x, y, rgba(x == 3 || x == w - 4 ? edge : inner));
            }
        }
        for (int y = h - 4; y < h; y++) for (int x = 0; x < w; x++) im.set(x, y, rgba(y > h - 4 ? inner : edge));
    }

    private static void fill(Img im, char letter) { im.fillRect(0, 0, im.width(), im.height(), rgba(letter)); }

    // ---- the boss room ----
    private static final List<Integer> PALETTE = Palette.gradedRoomColours();      // the graded room colours, sorted

    private static int nearest(double r, double g, double b) {
        int best = PALETTE.get(0);
        double bestD = Double.MAX_VALUE;
        for (int q : PALETTE) {
            double d = (Img.r(q) - r) * (Img.r(q) - r) + (Img.g(q) - g) * (Img.g(q) - g) + (Img.b(q) - b) * (Img.b(q) - b);
            if (d < bestD) { bestD = d; best = q; }                                // the first of equal ones wins, like min()
        }
        return best;
    }

    /** Every pixel moved to the graded palette colour nearest to a darker, colder copy of it (so the palette stays closed). */
    private static void darker(Img im, double f) {
        Map<Integer, Integer> cache = new HashMap<>();
        for (int y = 0; y < im.height(); y++) {
            for (int x = 0; x < im.width(); x++) {
                int c = im.get(x, y);
                if (Img.alpha(c) == 0) continue;
                int key = Img.rgb(c);
                Integer near = cache.get(key);
                if (near == null) { near = nearest(Img.r(c) * f, Img.g(c) * f * 0.95, Img.b(c) * f * 1.08); cache.put(key, near); }
                im.set(x, y, Img.argb(near));
            }
        }
    }

    private static final String[] ROOMS = {"living_room", "kitchen", "fathers_office", "mc_bedroom", "bathroom"};

    /** The furniture dropped into the boss room: where it comes from (room, the object's x, y in that room's _over.txt), where it goes, flipped? */
    private static final class Furniture {
        private final String room;
        private final int ox;
        private final int oy;
        private final int tx;
        private final int ty;
        private final boolean flip;
        Furniture(String room, int ox, int oy, int tx, int ty, boolean flip) { this.room = room; this.ox = ox; this.oy = oy; this.tx = tx; this.ty = ty; this.flip = flip; }
        String room() { return room; }
        int ox() { return ox; }
        int oy() { return oy; }
        int tx() { return tx; }
        int ty() { return ty; }
        boolean flip() { return flip; }
    }

    // Keep in step with TangledRoom.java only through tangled_over.txt: the room makes a solid at the foot of every object listed there.
    private static final List<Furniture> FURNITURE = List.of(
        new Furniture("mc_bedroom", 32, 32, 30, 60, false),        // the bed
        new Furniture("living_room", 136, 140, 226, 134, true),    // the sofa
        new Furniture("living_room", 196, 92, 250, 60, true),      // an armchair
        new Furniture("fathers_office", 118, 50, 206, 96, true),   // the office chair
        new Furniture("bathroom", 104, 90, 84, 120, false),        // a bathroom stool
        new Furniture("mc_bedroom", 104, 112, 110, 150, true),     // the bedroom plant
        new Furniture("living_room", 8, 0, 60, 120, true));        // a bookshelf, fallen into the middle of the floor

    private static final class FloorBlock {
        private final String room;
        private final int x;
        private final int y;
        FloorBlock(String room, int x, int y) { this.room = room; this.x = x; this.y = y; }
        String room() { return room; }
        int x() { return x; }
        int y() { return y; }
    }

    /** The wall band: 32 px wide strips of the five back walls, side by side, in a random order. */
    private static void wallBand(Img im, Map<String, PastRoom> rooms, PyRandom rnd) {
        List<String> roomNames = List.of(ROOMS);
        for (int x = 0; x < im.width(); x += 32) {
            Img a = rooms.get(rnd.choice(roomNames)).art();
            int sx = rnd.range(8, a.width() - 40) / 8 * 8;
            im.paste(a.crop(sx, 0, sx + 32, 32), x, 0);
        }
    }

    /** The floor: 32x32 blocks of the five floors (only where nothing stands), mixed up, some turned over. */
    private static void floorBlocks(Img im, Map<String, PastRoom> rooms, PyRandom rnd) {
        List<FloorBlock> cand = new ArrayList<>();
        for (String r : ROOMS) {
            PastRoom room = rooms.get(r);
            for (int y = 40; y < room.art().height() - 44; y += 8) {
                for (int x = 12; x < room.art().width() - 44; x += 8) {
                    boolean free = true;
                    for (int[] o : room.rects()) if (!(x + 32 <= o[0] || o[0] + o[2] <= x || y + 32 <= o[1] || o[1] + o[3] <= y)) { free = false; break; }
                    if (free) cand.add(new FloorBlock(r, x, y));
                }
            }
        }
        for (int y = 32; y < im.height(); y += 32) {
            for (int x = 0; x < im.width(); x += 32) {
                FloorBlock c = rnd.choice(cand);
                Img block = rooms.get(c.room()).art().crop(c.x(), c.y(), c.x() + 32, c.y() + 32);
                if (rnd.random() < 0.35) block = block.flipH();
                if (rnd.random() < 0.2) block = block.flipV();
                im.paste(block, x, y);
            }
        }
    }

    /** Tears: a few rows slide sideways. */
    private static void tears(Img im, PyRandom rnd) {
        int w = im.width(), h = im.height();
        for (int n = 0; n < 9; n++) {
            int y0 = rnd.range(32, h - 8), hgt = rnd.range(2, 6);
            int sh = rnd.choice(List.of(-1, 1)) * rnd.range(4, 13);
            Img band = im.crop(0, y0, w, y0 + hgt);
            im.paste(band, sh, y0);
            im.paste(band, sh > 0 ? sh - w : sh + w, y0);
        }
    }

    private static Result tangled() throws IOException {
        PyRandom rnd = new PyRandom(404);
        int w = 320, h = 192;
        Img im = new Img(w, h);
        fill(im, 'K');
        Map<String, PastRoom> rooms = new LinkedHashMap<>();
        for (String r : ROOMS) rooms.put(r, new PastRoom(past(r + ".png"), overRects(r), overOf(r)));
        wallBand(im, rooms, rnd);
        floorBlocks(im, rooms, rnd);
        tears(im, rnd);
        sideWalls(im, 'O', 'O');
        // the furniture, then the whole room darker and colder, with a strong dithered vignette
        Img over = new Img(w, h);
        List<String> lines = new ArrayList<>();
        List<Img> pieces = new ArrayList<>();
        for (Furniture f : FURNITURE) {
            PastRoom room = rooms.get(f.room());
            int[] o = null;
            for (int[] r : room.rects()) if (r[0] == f.ox() && r[1] == f.oy()) { o = r; break; }
            if (o == null) throw new IllegalStateException("no object at " + f.ox() + "," + f.oy() + " in " + f.room());
            Img piece = room.over().crop(o[0], o[1], o[0] + o[2], o[1] + o[3]);
            if (f.flip()) piece = piece.flipH();
            im.alphaComposite(piece, f.tx(), f.ty());
            pieces.add(piece);
            lines.add(f.tx() + " " + f.ty() + " " + o[2] + " " + o[3] + " " + (f.ty() + o[3]));
        }
        darker(im, 0.72);
        vignette(im, 1.0, 'K', 0.74);
        for (int n = 0; n < pieces.size(); n++) {                                  // the depth layer is cut from the finished picture
            Img piece = pieces.get(n);
            Furniture f = FURNITURE.get(n);
            for (int j = 0; j < piece.height(); j++) {
                for (int i = 0; i < piece.width(); i++) {
                    if (Img.alpha(piece.get(i, j)) != 0 && im.inside(f.tx() + i, f.ty() + j)) over.set(f.tx() + i, f.ty() + j, im.get(f.tx() + i, f.ty() + j));
                }
            }
        }
        return new Result(im, over, lines);
    }

    // ---- the pane and the picture ----
    /** Piece k of the pane in its own place on a 30x30 sheet, glass coloured like the fragment sprites, then at 3x. */
    private static Img piece(int k) {
        Set<P> cells = MakePuzzleArt.panePieces().get(k);
        Canvas c = new Canvas(30, 30);
        c.shape(cells, 'C', 'u', 'B');
        for (int i = 0; i < 10; i++) {                                              // a glint across the glass
            for (int[] g : new int[][]{{6 + i, 20 - i}, {7 + i, 20 - i}}) if (cells.contains(new P(g[0], g[1])) && c.get(g[0], g[1]) == 'C') c.set(g[0], g[1], 's');
        }
        return c.image().scale(3);
    }

    private static final String[] PHOTO = {   // 30x30 PLACEHOLDER: a faded photo of a grown-up holding a small child's hand, in front of the house
        "tttttttttttttttttttttttttttttt",
        "tuuuuuuuuuuuuuuuuuuuuuuuuuuuut",
        "tuuuuuuuuuuuuuuuuuuuuGGGuuuuut",
        "tuuuuuuuuuuuuuuuuuuuGGGGGuuuut",
        "tuuuuuu55555555uuuuuuGGGuuuuut",
        "tuuuuu5555555555uuuuuuuuuuuuut",
        "tuuuu555555555555uuuuuuuuuuuut",
        "tuuuu4ttt4tt4ttt4uuuuuuuuuuuut",
        "tuuuu4tAt4tt4tAt4uuuxxuuuuuuut",
        "tuuuu4ttt4tt4ttt4uuxsuxuuuuuut",
        "tuuuu44444OO44444uuxssxuuuuuut",
        "tuuuu4ttt4OO4ttt4uuuxxuuuuuuut",
        "tuuuu4ttt4OO4ttt4uuyyyyuuuuuut",
        "tuuuu44444OO44444uyyyyyyuuuuut",
        "tsssssssssssssssssyyyyyyysssst",
        "tssssssssssssssssyyyyyyyyyssst",
        "tsssssssssssssssssyyyyyysmmsst",
        "tssssssssssssssssssyyyyymsumst",
        "tssssssssssssssssssyyyyymuumst",
        "tssssssssssssssssssyyyyyyAAAst",
        "tsssssssssssssssssyyyyyyyAAAst",
        "tssssssssssssssssssmmsmmsAAAst",
        "tssssssssssssssssssmmsmmsmsmst",
        "tssssssssssssssssssmmsmmsmsmst",
        "tssssssssssssssssssmmsmmsmsmst",
        "tsssssssssssssssssOOOsOOOOOOst",
        "tsssssssssssssssssssssssssssst",
        "tsssssssssssssssssssssssssssst",
        "tsssssssssssssssssssssssssssst",
        "tttttttttttttttttttttttttttttt",
    };

    private static Img picture() {
        Img im = fromMap(PHOTO);
        Set<P> cells = new HashSet<>();                                             // only where there is glass (the chipped corners stay empty)
        for (Set<P> piece : MakePuzzleArt.panePieces()) cells.addAll(piece);
        for (int y = 0; y < 30; y++) for (int x = 0; x < 30; x++) if (!cells.contains(new P(x, y))) im.set(x, y, 0);
        return im.scale(3);
    }

    @Override
    void run(String[] args) throws Exception {
        Files.createDirectories(OUT);
        shadowSheet().save(OUT.resolve("shadow.png"));
        boss().save(OUT.resolve("boss.png"));
        mcShadow().save(OUT.resolve("mc_shadow.png"));
        fromMap(CRATE).save(OUT.resolve("crate.png"));
        fromMap(SHARD).save(OUT.resolve("shard.png"));
        overOf("kitchen").crop(82, 86, 98, 118).save(OUT.resolve("chair.png"));
        Img lr = past("living_room.png");
        lr.crop(0, 48, 8, 80).save(OUT.resolve("door_west.png"));
        lr.crop(312, 48, 320, 80).save(OUT.resolve("door_east.png"));
        Result[] rooms = {emptyLivingRoom(), tangled()};
        String[] names = {"empty_living", "tangled"};
        for (int i = 0; i < rooms.length; i++) {                                    // one loop for both: they are both a Result
            rooms[i].image().save(OUT.resolve(names[i] + ".png"));
            rooms[i].over().save(OUT.resolve(names[i] + "_over.png"));
            Files.writeString(OUT.resolve(names[i] + "_over.txt"), joinLines(rooms[i].lines()));
        }
        for (int k = 0; k < 4; k++) piece(k).save(OUT.resolve("piece" + (k + 1) + ".png"));
        picture().save(OUT.resolve("picture.png"));
        System.out.println("wrote " + String.join(", ", MakeStoryArt.pngNames(OUT)));
    }

    public static void main(String[] args) throws Exception { new MakeEndgameArt().run(args); }
}
