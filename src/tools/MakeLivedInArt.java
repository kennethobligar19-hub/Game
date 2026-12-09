package tools;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tools.Occluders.Item;

/**
 * Past house art: the same rooms, but TIDY and LIVED IN, then colour-graded like a faded memory.
 *
 * Usage (from the project folder):
 *     java -cp out tools.MakeLivedInArt <ref_dir> [present_res_dir]
 *   ref_dir          = folder holding the original art zip contents (Kitchen_assets, Fathers_Office_assets, ...)
 *   present_res_dir  = the Present room images (default res/images/present)
 * Steps: 1) erase ruin sprites (stains, cobwebs, broken/fallen things) by copying clean floor/wall over them
 *        2) swap ransacked furniture for its tidy sprite  3) redraw everything in layer order
 *        4) grade every palette colour (violet shadows, warm faded highlights) + dithered vignette.
 * Output: res/images/past/*.png (alpha only 0/255, only graded versions of the original 32 colours) and the depth layers (Occluders).
 *
 * INHERITANCE: extends ArtTool.   ABSTRACTION: tidyRoom() says "make this room tidy"; erase, swap and redraw are separate small steps.
 * COMPOSITION: a RoomSpec HAS its layout file, the sprites to remove and the sprites to swap; a Finder HAS the sprite folders of the art pack.
 * ENCAPSULATION: the art-pack lookup (sprite folders, atlases) is private to Finder; the rest only asks sprite(name).
 * DSA: HashSet (names to remove: O(1) lookup) and HashMap (old sprite -> tidy sprite); Map name -> file, first one found wins;
 * a stable sort by (layer rank, base line) = painter's algorithm; inpaint() is a brute-force search of the best clean patch (lowest edge difference);
 * finish() caches every graded colour once (Map), so the result stays a closed palette; ordered dithering (Palette.BAYER) for the vignette.
 */
public final class MakeLivedInArt extends ArtTool {
    /** A tidied room: its picture and everything that stands in it (the depth layers are cut from these). */
    private static final class Tidy {
        private final Img image;
        private final List<Item> kept;
        Tidy(Img image, List<Item> kept) { this.image = image; this.kept = kept; }
        Img image() { return image; }
        List<Item> kept() { return kept; }
    }

    private static final class RoomSpec {
        private final String layout;
        private final Set<String> remove;
        private final Map<String, String> swap;
        RoomSpec(String layout, Set<String> remove, Map<String, String> swap) { this.layout = layout; this.remove = remove; this.swap = swap; }
        String layout() { return layout; }
        Set<String> remove() { return remove; }
        Map<String, String> swap() { return swap; }
    }

    private static Set<String> set(String... names) { return new HashSet<>(Arrays.asList(names)); }

    // png -> layout json, sprites to remove (names), sprites to swap {old: new}
    private static final Map<String, RoomSpec> ROOMS = new LinkedHashMap<>();
    static {
        ROOMS.put("living_room.png", new RoomSpec("Living_Room_320x192_files/Room_Layouts/Living_Room_layout_320x192.json",
            set("floor_stain_a", "floor_stain_b", "cobweb_corner", "cup_broken", "papers_floor_a", "papers_floor_b", "vase_broken",
                "frame_fallen", "cushion_fallen", "teacup_fallen", "plate_broken"), Map.of()));
        ROOMS.put("kitchen.png", new RoomSpec("Kitchen_assets/Room_Layouts/Kitchen_layout.json",
            set("floor_water_stain_01", "floor_grime_01", "pot_fallen", "plate_broken", "utensils_scatter", "cup_broken", "towel_kitchen", "knife_block_gap"),
            Map.of("cabinet_upper_broken", "cabinet_upper_closed", "counter_drawer_open", "counter_mid")));
        ROOMS.put("fathers_office.png", new RoomSpec("Fathers_Office_assets/Room_Layouts/Fathers_Office_layout.json",
            set("floor_water_stain_01", "floor_grime_01", "chair_office_tipped", "photos_scatter_a", "photos_scatter_b", "negatives_scatter",
                "folders_scatter", "film_roll", "canister_stack"),
            Map.of("bookshelf_office_ransacked", "bookshelf_office_a", "desk_office_ransacked", "desk_office", "chair_office_turned", "chair_office",
                "frame_landscape_broken", "frame_landscape", "filing_cabinet_drawer_open", "filing_cabinet_2")));
        ROOMS.put("mc_bedroom.png", new RoomSpec("MC_Bedroom_assets/Room_Layouts/MC_Bedroom_layout.json",
            set("floor_water_stain_01", "floor_grime_01", "pillow_loose", "blanket_fallen", "box_cardboard_open", "box_cardboard_small"),
            Map.of("study_desk_ransacked", "study_desk", "chair_study_pushed", "chair_study", "wardrobe_open", "wardrobe_closed",
                "bedside_table_open", "bedside_table", "plant_large_wilted", "plant_large")));
        ROOMS.put("bathroom.png", new RoomSpec("Bathroom_144x112_assets/Room_Layouts/Bathroom_layout_144x112.json",
            set("water_puddle", "floor_crack", "floor_stain_a", "cobweb_corner", "towel_fallen"),
            Map.of("mirror_bath_cracked", "mirror_bath")));
    }
    private static final Map<String, Integer> RANK = Map.of("WALL", 0, "FLOOR_DECAL", 1, "WALL_DECAL", 2, "OBJ_YSORT", 3, "FLOOR_PROP", 4, "OBJ_OVERLAY", 5);

    // ---- sprite lookup: sprites/*.png first, then the sheet atlases ----
    /** Knows where every sprite of the original art pack is. Folders are read in sorted order, so the result is the same on every machine. */
    private static final class Finder {
        private static final class Atlas {
            private final Path sheet;
            private final Map<String, Object> sprite;
            Atlas(Path sheet, Map<String, Object> sprite) { this.sheet = sheet; this.sprite = sprite; }
            Path sheet() { return sheet; }
            Map<String, Object> sprite() { return sprite; }
        }

        private final Path ref;
        private final Map<String, Path> sprites = new HashMap<>();      // name -> png (the first one found)
        private final Map<String, Atlas> atlases = new HashMap<>();     // name -> sheet + where on it
        private String current;                                         // folder of the room being built, so same-named sprites come from the right room

        Finder(Path ref) throws IOException {
            this.ref = ref;
            for (Path d1 : dirs(ref)) {
                for (Path d2 : dirs(d1)) {
                    for (Path png : files(d2.resolve("sprites"), ".png")) {
                        String f = png.getFileName().toString();
                        sprites.putIfAbsent(f.substring(0, f.length() - 4), png);
                    }
                    for (Path js : files(d2, ".json")) {
                        if (!js.getFileName().toString().startsWith("atlas_")) continue;
                        Map<String, Object> a = Json.obj(Json.parse(Files.readString(js)));
                        Path sheet = d2.resolve((String) a.get("sheet"));
                        for (Map.Entry<String, Object> e : Json.obj(a.get("sprites")).entrySet()) atlases.putIfAbsent(e.getKey(), new Atlas(sheet, Json.obj(e.getValue())));
                    }
                }
            }
        }

        void room(String layout) { current = layout.split("/")[0]; }

        /** The sprite called `name`, or null when the art pack has none. */
        Img sprite(String name) throws IOException {
            if (current != null) {
                for (Path d2 : dirs(ref.resolve(current))) {
                    Path png = d2.resolve("sprites").resolve(name + ".png");
                    if (Files.exists(png)) return Img.load(png);
                }
            }
            if (sprites.containsKey(name)) return Img.load(sprites.get(name));
            Atlas a = atlases.get(name);
            if (a == null) return null;
            Map<String, Object> s = a.sprite();
            int x = Json.num(s.get("x")), y = Json.num(s.get("y")), w = Json.num(s.get("w")), h = Json.num(s.get("h"));
            int fw = s.containsKey("frame_w") ? Json.num(s.get("frame_w")) : w, fh = s.containsKey("frame_h") ? Json.num(s.get("frame_h")) : h;
            return Img.load(a.sheet()).crop(x, y, x + fw, y + fh);
        }

        private static List<Path> dirs(Path p) throws IOException {
            List<Path> out = new ArrayList<>();
            for (Path f : FileList.listFiles(p)) if (Files.isDirectory(f)) out.add(f);
            return out;
        }

        /** The files in `p` whose names end with `suffix` (".json" or ".png"), sorted. */
        private static List<Path> files(Path p, String suffix) throws IOException {
            List<Path> out = new ArrayList<>();
            for (Path f : FileList.listFiles(p)) if (Files.isRegularFile(f) && f.getFileName().toString().endsWith(suffix)) out.add(f);
            return out;
        }
    }

    private static boolean overlaps(int[] a, int[] b) {   // {x, y, w, h}
        return a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
    }

    private static int diff(int a, int b) { return Math.abs(Img.r(a) - Img.r(b)) + Math.abs(Img.g(a) - Img.g(b)) + Math.abs(Img.b(a) - Img.b(b)); }

    /** Covers the sprite at `rect` ({x, y, w, h}) with clean floor or wall copied from the place nearby whose edges match best. */
    private static void inpaint(Img img, int[] rect, Img mask, List<int[]> forbidden) {
        int x = rect[0], y = rect[1], w = rect[2], h = rect[3], W = img.width(), H = img.height();
        boolean wall = y + h <= 34;
        int bestScore = -1, bestDx = 0, bestDy = 0;
        boolean found = false;
        for (int dy : wall ? new int[]{0} : range(-96, 97, 16)) {
            for (int dx = -96; dx < 97; dx += 16) {
                if (dx == 0 && dy == 0) continue;
                int sx = x + dx, sy = y + dy;
                if (sx < 8 || sy < (wall ? 0 : 36) || sx + w > W - 8 || sy + h > H - 6) continue;
                if (wall && sy + h > 30) continue;
                boolean blocked = false;
                for (int[] f : forbidden) if (overlaps(new int[]{sx, sy, w, h}, f)) { blocked = true; break; }
                if (blocked) continue;
                int score = 0;
                for (int ring = -1; ring <= w; ring++) {                       // the row above and the row below
                    for (int ry : new int[]{-1, h}) {
                        int tx = x + ring, ty = y + ry;
                        if (img.inside(tx, ty)) score += diff(img.get(tx, ty), img.get(tx + dx, ty + dy));
                    }
                }
                for (int ring = 0; ring < h; ring++) {                         // the column to the left and to the right
                    for (int rx : new int[]{-1, w}) {
                        int tx = x + rx, ty = y + ring;
                        if (img.inside(tx, ty)) score += diff(img.get(tx, ty), img.get(tx + dx, ty + dy));
                    }
                }
                if (!found || score < bestScore) { found = true; bestScore = score; bestDx = dx; bestDy = dy; }
            }
        }
        if (!found) return;
        Img src = img.copy();
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) if (Img.alpha(mask.get(i, j)) > 0 && img.inside(x + i, y + j)) img.set(x + i, y + j, src.get(x + i + bestDx, y + j + bestDy));
    }

    private static int[] range(int from, int to, int step) {
        int[] r = new int[(to - from + step - 1) / step];
        for (int i = 0; i < r.length; i++) r[i] = from + i * step;
        return r;
    }

    /**
     * The bathroom floor has stains/cracks baked in: lay the clean checker (light/dark tiles) over it.
     * Parity (which tile is light) is found by majority vote over the existing tiles.
     */
    private static void relayBathFloor(Img img, Finder finder) throws IOException {
        Img[] tiles = {finder.sprite("floor_tile_light"), finder.sprite("floor_tile_dark")};
        int[] votes = {0, 0};
        for (int row = 2; row < 7; row++) {
            for (int col = 1; col < 8; col++) {
                int[] d = new int[2];
                for (int t = 0; t < 2; t++) {
                    for (int i = 0; i < 16; i++) {
                        for (int j = 0; j < 16; j++) {
                            int p = img.get(col * 16 + i, row * 16 + j), q = tiles[t].get(i, j);
                            d[t] += Math.abs(Img.r(p) - Img.r(q)) + Math.abs(Img.g(p) - Img.g(q)) + Math.abs(Img.b(p) - Img.b(q));
                        }
                    }
                }
                boolean light = d[0] < d[1];
                votes[(col + row + (light ? 0 : 1)) % 2]++;
            }
        }
        int p = votes[0] >= votes[1] ? 0 : 1;
        for (int row = 2; row < 7; row++) for (int col = 1; col < 8; col++) img.paste(tiles[(col + row + p) % 2], col * 16, row * 16);
    }

    /** One number that orders items: the layer first, then (for OBJ_YSORT) the bottom edge. */
    private static long sortKey(Item i) {
        long rank = RANK.getOrDefault(i.layer(), 3);
        long y = i.layer().equals("OBJ_YSORT") ? i.y() + i.img().height() : 0;
        return rank * 100000L + y;
    }

    /** One room: erase the ruin, swap the ransacked furniture, redraw in layer order. Returns the picture and what stands in it. */
    private static Tidy tidyRoom(Path presentRes, String png, RoomSpec spec, Finder finder, Path ref) throws IOException {
        Img img = Img.load(presentRes.resolve(png));
        finder.room(spec.layout());
        if (png.equals("bathroom.png")) relayBathFloor(img, finder);
        List<Object> placements = Json.list(Json.obj(Json.parse(Files.readString(ref.resolve(spec.layout())))).get("placements"));
        List<Item> items = new ArrayList<>();
        for (Object o : placements) {
            Map<String, Object> q = Json.obj(o);
            String spriteField = (String) q.get("sprite"), layer = (String) q.get("layer"), n = spriteField.split(" ")[0];
            if (layer.equals("WALL/FLOOR") || n.startsWith("door") || spriteField.contains("(trigger") || n.contains("doorway")) continue;
            Img s = finder.sprite(n);
            if (s == null && n.equals("plant_large_wilted")) { s = new Img(16, 32); for (int y = 0; y < 32; y++) for (int x = 0; x < 16; x++) s.set(x, y, 0xFFFFFFFF); }
            if (s == null) continue;
            if (Boolean.TRUE.equals(q.get("flip_x"))) s = s.flipH();
            items.add(new Item(n, layer, Json.num(q.get("x")), Json.num(q.get("y")), s));
        }
        // 1) erase
        for (Item it : items) {
            if (spec.remove().contains(it.n()) || spec.swap().containsKey(it.n())) {
                List<int[]> others = new ArrayList<>();
                for (Item o : items) if (o != it) others.add(new int[]{o.x(), o.y(), o.img().width(), o.img().height()});
                inpaint(img, new int[]{it.x(), it.y(), it.img().width(), it.img().height()}, it.img(), others);
            }
        }
        if (png.equals("bathroom.png")) relayBathFloor(img, finder);
        // 2) swap
        List<Item> kept = new ArrayList<>();
        for (Item it : items) {
            if (spec.remove().contains(it.n())) continue;
            if (spec.swap().containsKey(it.n())) {
                Img s = finder.sprite(spec.swap().get(it.n()));
                if (s.width() != it.img().width() || s.height() != it.img().height()) throw new IllegalStateException("swap has another size: " + it.n());
                it = new Item(spec.swap().get(it.n()), it.layer(), it.x(), it.y(), s);
            }
            kept.add(it);
        }
        // 3) redraw in layer order (painter's algorithm; the sort is stable, so equal items keep the layout's order)
        for (int i = 1; i < kept.size(); i++) {                          // stable insertion sort by (layer rank, y-sort line)
            Item cur = kept.get(i);
            int at = i;
            while (at > 0 && sortKey(kept.get(at - 1)) > sortKey(cur)) { kept.set(at, kept.get(at - 1)); at--; }
            kept.set(at, cur);
        }
        for (Item it : kept) img.alphaComposite(it.img(), it.x(), it.y());
        return new Tidy(img, kept);
    }

    /** Every palette colour is graded once (and once darker for the vignette), so the result stays a closed palette. */
    private static Img finish(Img img) {
        int W = img.width(), H = img.height();
        Img out = new Img(W, H);
        Map<Long, Integer> cache = new HashMap<>();
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int c = img.get(x, y);
                if (Img.alpha(c) < 128) continue;                                     // stays (0, 0, 0, 0)
                double dx = (x - W / 2.0) / (W / 2.0), dy = (y - H / 2.0) / (H / 2.0);
                double v = Math.max(0.0, (dx * dx + dy * dy) - 0.45) * 0.75;           // 0 centre .. ~0.55 corners
                boolean dark = v * 16 > Palette.BAYER[y % 4][x % 4];
                long key = ((long) Img.rgb(c) << 1) | (dark ? 1 : 0);
                Integer g = cache.get(key);
                if (g == null) { g = Palette.grade(Img.rgb(c), dark ? 0.62 : 1.0); cache.put(key, g); }
                out.set(x, y, Img.argb(g));
            }
        }
        return out;
    }

    @Override
    void run(String[] args) throws Exception {
        if (args.length < 1) throw new IllegalArgumentException("usage: java -cp out tools.MakeLivedInArt <ref_dir> [present_res_dir]");
        Path ref = Path.of(args[0]), present = args.length > 1 ? Path.of(args[1]) : res("res", "images", "present"), past = res("res", "images", "past");
        Files.createDirectories(past);
        Finder finder = new Finder(ref);
        for (Map.Entry<String, RoomSpec> e : ROOMS.entrySet()) {
            Tidy room = tidyRoom(present, e.getKey(), e.getValue(), finder, ref);
            Img fin = finish(room.image());
            fin.save(past.resolve(e.getKey()));
            Occluders.write(fin, room.kept(), past, e.getKey().substring(0, e.getKey().length() - 4));
            System.out.println("built " + e.getKey());
        }
    }

    public static void main(String[] args) throws Exception { new MakeLivedInArt().run(args); }
}
