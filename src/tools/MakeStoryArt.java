package tools;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Story art for the Present -> Past link (the prologue).
 *
 * Run from the project folder:   java -cp out tools.MakeStoryArt
 * Writes  res/images/story/mc_headache.png   the MC walking while holding his head. Same layout as res/images/player/mc.png
 *                                     (4 columns x 4 rows of 16x32 frames; rows: down, left, right, up)
 *         res/images/story/mc_fall.png       32x32 frames. Row 0 = collapsing (5 frames), row 1 = standing up (6 frames)
 *         res/images/story/m_photo.png, m_slippers.png, m_clipping.png    the three things that remind him of his father's death, in the Present living room
 *
 * The MC frames are cut from res/images/player/mc.png and changed pixel by pixel, so they keep the MC's own colours and outline.
 * The three childhood things use the original 32-colour room palette (not graded: they lie in the Present house).
 * Alpha is only 0 or 255, every sprite is drawn at 1:1.
 *
 * INHERITANCE: extends ArtTool.   ABSTRACTION: a pose is built by small steps (patch, paste, mirror, kneel, ...), each one says what, not how.
 * ENCAPSULATION: a frame is only changed through patch / paste, which return a new frame (the walk frames are never damaged).
 * COMPOSITION: a sheet HAS rows of frames; a frame HAS rows of letters.
 * DSA: a frame is a List<String> (one letter per pixel); Map letter -> colour and its reverse Map colour -> letter (so a sprite can be read
 * back into letters); slicing a list at a row ("upper body on the legs of each walk frame"); a quarter turn by index map.
 */
public final class MakeStoryArt extends ArtTool {
    private static final Path OUT = res("res", "images", "story");

    // ---- the MC sprite's own colours, one letter each ----
    private static final String[] MC_DEF = {
        "a000000", "b070712", "c0b0e0d", "d02022a", "e121312", "f141716", "g131120", "h101025", "i131325", "j0a0a38", "k17173b", "l242525",
        "m1f1b3c", "n222034", "o242233", "p292e2d", "q252241", "r26204d", "s45283c", "t3b3b3b", "u3f3f74", "v614358", "w666164", "x867882",
        "y6c7c9e", "z94887d", "A5b6ee1", "Ba7998d", "C949eb5", "Db5a698", "E639bff", "F9badb7", "Gacacac", "H5fcde4", "Ib4b7be", "Jcbdbfc",
        "Kffffff"};
    private static final Map<Character, Integer> MC_RGB = new LinkedHashMap<>();
    private static final Map<Integer, Character> MC_LET = new LinkedHashMap<>();
    static {
        for (String d : MC_DEF) MC_RGB.put(d.charAt(0), Integer.parseInt(d.substring(1), 16));
        for (Map.Entry<Character, Integer> e : MC_RGB.entrySet()) MC_LET.put(e.getValue(), e.getKey());
    }

    // ---- a frame is a list of strings, one letter per pixel ('.' = empty) ----
    /** Every row written backwards (the picture mirrored left to right). */
    private static String[] reversedRows(String[] rows) {
        String[] out = new String[rows.length];
        for (int i = 0; i < rows.length; i++) out[i] = new StringBuilder(rows[i]).reverse().toString();
        return out;
    }

    private static List<String> readFrame(Img sheet, int col, int row, int w, int h) {
        List<String> rows = new ArrayList<>();
        for (int y = 0; y < h; y++) {
            StringBuilder line = new StringBuilder();
            for (int x = 0; x < w; x++) {
                int c = sheet.get(col * w + x, row * h + y);
                if (Img.alpha(c) == 0) { line.append('.'); continue; }
                Character letter = MC_LET.get(Img.rgb(c));
                if (letter == null) throw new IllegalStateException("colour not in the MC palette at " + (col * w + x) + "," + (row * h + y));
                line.append(letter);
            }
            rows.add(line.toString());
        }
        return rows;
    }

    private static List<String> blank(int w, int h) {
        List<String> f = new ArrayList<>();
        for (int i = 0; i < h; i++) f.add(".".repeat(w));
        return f;
    }

    /** Writes `lines` into the frame at (x, y). A space leaves the pixel as it was; '.' clears it. */
    private static List<String> patch(List<String> frame, int x, int y, String... lines) {
        List<String> out = new ArrayList<>(frame);
        for (int j = 0; j < lines.length; j++) {
            char[] row = out.get(y + j).toCharArray();
            for (int i = 0; i < lines[j].length(); i++) if (lines[j].charAt(i) != ' ' && x + i >= 0 && x + i < row.length) row[x + i] = lines[j].charAt(i);
            out.set(y + j, new String(row));
        }
        return out;
    }

    /** Copies every non-empty pixel of `src` onto `dest` at (x, y). */
    private static List<String> paste(List<String> dest, List<String> src, int x, int y) {
        List<String> out = new ArrayList<>(dest);
        for (int j = 0; j < src.size(); j++) {
            if (y + j < 0 || y + j >= out.size()) continue;
            char[] row = out.get(y + j).toCharArray();
            for (int i = 0; i < src.get(j).length(); i++) if (src.get(j).charAt(i) != '.' && x + i >= 0 && x + i < row.length) row[x + i] = src.get(j).charAt(i);
            out.set(y + j, new String(row));
        }
        return out;
    }

    private static List<String> mirror(List<String> frame) {
        List<String> out = new ArrayList<>();
        for (String line : frame) out.add(new StringBuilder(line).reverse().toString());
        return out;
    }

    private static List<String> concat(List<String> a, List<String> b) {
        List<String> out = new ArrayList<>(a);
        out.addAll(b);
        return out;
    }

    private static Img toImage(List<String> frame, Map<Character, Integer> colours) {
        Img im = new Img(frame.get(0).length(), frame.size());
        for (int y = 0; y < frame.size(); y++) {
            for (int x = 0; x < frame.get(y).length(); x++) {
                char ch = frame.get(y).charAt(x);
                if (ch != '.') im.set(x, y, Img.argb(colours.get(ch)));
            }
        }
        return im;
    }

    // ---- the hand on the head ----
    // FRONT and BACK: the MC's right arm (on the viewer's left) is lifted; the hand presses on the side of the head.
    // The hanging forearm (x 1..3, rows 19..23) is cleared and the same hand is drawn again at the temple.
    private static final String[] HAND_FRONT = {   // x 0..4, rows 7..16
        " ss  ",
        "sDDs ",
        "sDDDs",
        "sBDxs",
        ".sBs ",
        ".sDs ",
        ".sxs ",
        ".jqj ",
        "..jq ",
        "  jq ",
    };
    // LEFT: facing left, the near hand covers the forehead and the eyes; its forearm runs down to the shoulder.
    private static final String[] HAND_LEFT = {   // x 2..9, rows 6..17
        " ss     ",
        "sDDs    ",
        "sDDDs   ",
        "sBDDxs  ",
        ".sBxDs  ",
        "  ssDs  ",
        "   sDs  ",
        "   sxs  ",
        "   jqqj ",
        "    jqj ",
        "     jj ",
        "        ",
    };
    // the second hand, for the frames where both hands grip the head (front view only)
    private static final String[] HAND_FRONT_R = reversedRows(HAND_FRONT);

    /** Front view: the eyes shut tight (the pupils and the white shine become skin). `top` = how far the head was moved down. */
    private static List<String> closedEyes(List<String> frame, int top) {
        return patch(frame, 0, 10 + top, "    xD    Dx    ", "     D    D     ");
    }

    private static List<String> clearLeftArm(List<String> f) {
        f = patch(f, 0, 19, "....");
        f = patch(f, 0, 20, "....");
        f = patch(f, 0, 21, "....");
        f = patch(f, 0, 22, "....");
        return patch(f, 0, 23, "....");
    }

    /** One hand on the head, eyes squeezed shut. */
    private static List<String> headacheFront(List<String> f) { return closedEyes(patch(clearLeftArm(f), 0, 7, HAND_FRONT), 0); }

    private static List<String> headacheBack(List<String> f) { return patch(clearLeftArm(f), 0, 7, HAND_FRONT); }

    private static List<String> headacheLeft(List<String> f) {
        f = patch(f, 7, 19, "  iii.");
        f = patch(f, 7, 20, "iiii.");
        f = patch(f, 7, 21, "iiii");
        f = patch(f, 7, 22, "iiii");
        f = patch(f, 7, 23, "iii.");
        return patch(f, 2, 6, HAND_LEFT);
    }

    private static List<String> bothHands(List<String> f) {
        f = patch(f, 11, 19, "....", "....", "....", "....", "....");
        return patch(f, 11, 7, HAND_FRONT_R);
    }

    /** The headache walk: the stiff, edited upper body (rows 0..24) on the legs of each walk frame (rows 25..31). */
    private static List<List<String>> walkRow(List<List<String>> frames, List<String> upper) {
        List<List<String>> out = new ArrayList<>();
        for (List<String> f : frames) out.add(concat(upper.subList(0, 25), f.subList(25, f.size())));
        return out;
    }

    // ---- collapsing and standing up (front view, 32x32, feet on the bottom row, centred) ----
    private static final List<String> KNEEL_LEGS = List.of(
        "....clppppll....",
        "...cplccccplc...",
        "..clpc....cplc..",
        "..cccc....cccc..");

    /** A 16 px wide figure on a 32x32 canvas, its feet on the bottom row. */
    private static List<String> onCanvas(List<String> fr, int dx) { return paste(blank(32, 32), fr, dx, 32 - fr.size()); }

    private static List<String> onCanvas(List<String> fr) { return onCanvas(fr, 8); }

    /** Kneeling: the upper body (rows 0..23) on bent legs, so the whole figure is 28 px tall. */
    private static List<String> kneel(List<String> upper) { return onCanvas(concat(upper.subList(0, 24), KNEEL_LEGS)); }

    /** Knees giving way: the same figure 3 px shorter (three leg rows dropped), leaning `lean` px to the side. */
    private static List<String> crouch(List<String> f, int lean) { return onCanvas(concat(f.subList(0, 25), f.subList(28, f.size())), 8 + lean); }

    private static List<String> crouch(List<String> f) { return crouch(f, 0); }

    /** The head drops forward over the chest, the arms hang: the moment before the fall (or just after waking). */
    private static List<String> bowed(List<String> upper, boolean eyesShut) {
        List<String> head = upper.subList(0, 15), body = upper.subList(15, 24);
        if (eyesShut) head = closedEyes(concat(head, blank(16, 1)), 0).subList(0, 15);
        List<String> fr = blank(16, 26);
        fr = paste(fr, body, 0, 17);                 // the body sits 2 px lower than usual ...
        fr = paste(fr, head, 0, 6);                  // ... and the head 4 px lower still, sunk over the collar
        return onCanvas(concat(fr.subList(2, fr.size()), KNEEL_LEGS));
    }

    /** Lying on the floor: the standing sprite turned a quarter, head to the left (32 wide, 16 tall). */
    private static List<String> lying(List<String> f) {
        Img im = toImage(f, MC_RGB).rotateLeft();
        List<String> rows = new ArrayList<>();
        for (int y = 0; y < im.height(); y++) {
            StringBuilder line = new StringBuilder();
            for (int x = 0; x < im.width(); x++) line.append(Img.alpha(im.get(x, y)) != 0 ? MC_LET.get(Img.rgb(im.get(x, y))) : '.');
            rows.add(line.toString());
        }
        return paste(blank(32, 32), rows, 0, 32 - rows.size() - 1);
    }

    // ---- the three things that remind him of his father's death (room palette, not graded) ----
    private static final List<String> PHOTO = List.of(   // 12x13: Papa's framed photo, a black mourning ribbon on its corner
        "KKKKKKKKKKKK",
        "K666666666WK",
        "K5ssssssWW5K",
        "K5sssWWssW5K",
        "K5ssWWWWss5K",
        "K5sssWWsss5K",
        "K5ssvvvvss5K",
        "K5svvvvvvs5K",
        "K5vvvvvvvv5K",
        "K5vvvvvvvv5K",
        "K5555555555K",
        "KKKKKKKKKKKK",
        ".KK......KK.");
    private static final List<String> SLIPPERS = List.of(   // 12x8: Papa's worn slippers, left by the door
        ".KDK....KDK.",
        "KBDBK..KBDBK",
        "KBBBK..KBBBK",
        "KCCCK..KCCCK",
        "KCCCK..KCCCK",
        "KCCCK..KCCCK",
        ".KCK....KCK.",
        "..K......K..");
    private static final List<String> CLIPPING = List.of(   // 16x12: a yellowed newspaper cutting: a headline, a photo, lines of print
        "KKKKKKKKKKKKKKKK",
        "KuWWWWWWWWWWWWuK",
        "Ku111111111uuuuK",
        "KuuuuuuuuuuuuuuK",
        "KuvvvvvuummmmmuK",
        "KuvxxxvuummmmmuK",
        "KuvxxxvuummmmuuK",
        "KuvvvvvuummmmmuK",
        "KuuuuuuuuuuuuuuK",
        "KummmmmmmmmmmmuK",
        "KummmmmmmmmuuuuK",
        "KKKKKKKKKKKKKKKK");

    /** Frames laid out in a grid: one list of frames per row, every frame fw x fh. */
    private static Img sheet(List<List<List<String>>> frameRows, int fw, int fh) {
        int cols = 0;
        for (List<List<String>> r : frameRows) cols = Math.max(cols, r.size());
        Img im = new Img(cols * fw, frameRows.size() * fh);
        for (int j = 0; j < frameRows.size(); j++) for (int i = 0; i < frameRows.get(j).size(); i++) im.alphaComposite(toImage(frameRows.get(j).get(i), MC_RGB), i * fw, j * fh);
        return im;
    }

    @Override
    void run(String[] args) throws Exception {
        Files.createDirectories(OUT);
        Img mc = Img.load(res("res", "images", "player", "mc.png"));
        List<List<List<String>>> rows = new ArrayList<>();               // rows.get(row).get(col)
        for (int r = 0; r < 4; r++) {
            List<List<String>> row = new ArrayList<>();
            for (int c = 0; c < 4; c++) row.add(readFrame(mc, c, r, 16, 32));
            rows.add(row);
        }
        headacheSheet(rows);
        fallSheet(rows.get(0).get(0));
        thingsArt();
        System.out.println("wrote " + String.join(", ", pngNames(OUT)));
    }

    /** The headache walk: down, left, right (= left mirrored), up. */
    private void headacheSheet(List<List<List<String>>> rows) throws IOException {
        List<List<String>> down = walkRow(rows.get(0), headacheFront(rows.get(0).get(0)));
        List<List<String>> left = walkRow(rows.get(1), headacheLeft(rows.get(1).get(1)));
        List<List<String>> right = new ArrayList<>();
        for (List<String> f : left) right.add(mirror(f));
        List<List<String>> up = walkRow(rows.get(3), headacheBack(rows.get(3).get(0)));
        sheet(List.of(down, left, right, up), 16, 32).save(OUT.resolve("mc_headache.png"));
    }

    /** Collapsing and standing up (front view); `stand` is his standing front frame. */
    private void fallSheet(List<String> stand) throws IOException {
        List<String> oneHand = headacheFront(stand), twoHands = bothHands(oneHand), shut = closedEyes(stand, 0);
        List<List<String>> collapse = List.of(onCanvas(oneHand), crouch(twoHands, -1), kneel(twoHands), bowed(stand, true), lying(shut));
        List<List<String>> standUp = List.of(lying(shut), lying(stand), bowed(stand, false), kneel(oneHand), crouch(oneHand), onCanvas(oneHand));
        sheet(List.of(collapse, standUp), 32, 32).save(OUT.resolve("mc_fall.png"));
    }

    /** The three childhood things: the photo, the slippers, the clipping. */
    private void thingsArt() throws IOException {
        toImage(PHOTO, Palette.room()).save(OUT.resolve("m_photo.png"));
        toImage(SLIPPERS, Palette.room()).save(OUT.resolve("m_slippers.png"));
        toImage(CLIPPING, Palette.room()).save(OUT.resolve("m_clipping.png"));
    }

    /** The file names of every .png in a folder, sorted. */
    static List<String> pngNames(Path dir) throws IOException {
        TreeSet<String> names = new TreeSet<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.png")) {
            for (Path p : ds) names.add(p.getFileName().toString());
        }
        return new ArrayList<>(names);
    }

    public static void main(String[] args) throws Exception { new MakeStoryArt().run(args); }
}
