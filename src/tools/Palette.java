package tools;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * The colours every tool shares: the 32 original room colours (one letter each), the "faded memory" grade that turns them into the
 * colours of the Past rooms, the MC's own colours, and the 4x4 Bayer table used for dithering. One copy for all tools.
 *
 * ENCAPSULATION: the tables are private; tools ask for a colour by its letter.
 * DSA: a LinkedHashMap per table (letter -> colour, stable order); a TreeSet gives the graded room colours sorted and without
 * duplicates; BAYER is the same 4x4 matrix as ui/fx/Fx.BAYER (ordered dithering: no half-clear pixels).
 */
final class Palette {
    private Palette() {}

    static final int[][] BAYER = {{0, 8, 2, 10}, {12, 4, 14, 6}, {3, 11, 1, 9}, {15, 7, 13, 5}};

    /** The original 32 palette colours (docs/ART_AND_SOUND.md), one letter each. */
    private static final String[] ROOM_DEF = {
        "K140e0c", "O281f1f", "W2f2626", "33b2417", "45a3a26", "57d553a", "68a6a3a", "Gc9a15a",
        "m483d3c", "n5c4c4a", "o675550", "p7b665f", "q867067", "r917a70", "sac958b", "tc0a69a",
        "ud5b9aa", "1592f2f", "24b2728", "76b3a37", "83f2022", "v382d2d", "w3f3534", "x524543",
        "y715d56", "z9c867c", "A2b3a3d", "B475a5c", "C6d8283", "D4a5a3c", "E2f3a2b", "F6b7a4f"};

    /** The three mirror items are the MC's own things and the shadow is red-eyed: these colours come from the MC sprite, not the room palette. */
    private static final String[] MC_DEF = {
        "Hcbdbfc", "I639bff", "J5b6ee1", "L3f3f74",     // hair tie: highlight, band, shade, dark
        "M101025",                                       // the MC's navy outline
        "Pb4b7be", "Qffffff", "S949eb5", "R6c7c9e",     // ID card, its shine, shade, the lanyard
        "T292e2d", "U0b0e0d", "V666164",                // shoes: leather, dark outline, sole shine
        "edc1824", "f8c0c18", "g560a16",                // red eyes: core, rim, glow
        "j0a0810", "k1e162c"};                          // the shadow: body, rim

    // the grade: violet shadows, warm faded highlights (declared first: the tables below are graded while this class loads)
    private static final double[] SH = {30, 22, 52}, HL = {236, 208, 160};

    private static final Map<Character, Integer> ROOM = table(ROOM_DEF);
    private static final Map<Character, Integer> GRADED = new LinkedHashMap<>();
    static {
        for (Map.Entry<Character, Integer> e : ROOM.entrySet()) GRADED.put(e.getKey(), grade(e.getValue(), 1.0));
        GRADED.putAll(table(MC_DEF));                    // not graded
    }

    private static Map<Character, Integer> table(String[] def) {
        Map<Character, Integer> m = new LinkedHashMap<>();
        for (String d : def) m.put(d.charAt(0), Integer.parseInt(d.substring(1), 16));
        return m;
    }

    /** The original room colours (letter -> 0xRRGGBB), for art that is not graded (the Present's childhood things). */
    static Map<Character, Integer> room() { return Collections.unmodifiableMap(ROOM); }

    /** The graded colour of a letter as an opaque 0xAARRGGBB (the room palette letters and the MC / red-eye letters). */
    static int argb(char letter) {
        Integer c = GRADED.get(letter);
        if (c == null) throw new IllegalArgumentException("no colour for letter '" + letter + "'");
        return Img.argb(c);
    }

    /** The ORIGINAL (ungraded) room colour of a letter as an opaque 0xAARRGGBB (the title and ending pictures use these). */
    static int original(char letter) { return Img.argb(ROOM.get(letter)); }

    /* The graded colour of a letter without alpha. */

    /** The 32 graded room colours, sorted and without duplicates. */
    static List<Integer> gradedRoomColours() {
        TreeSet<Integer> set = new TreeSet<>();
        for (char letter : ROOM.keySet()) set.add(GRADED.get(letter));
        return List.copyOf(set);
    }

    /** One palette colour moved to the Past look; `k` darkens it (1.0 = as is). Used for the room art and every sprite. */
    static int grade(int rgb, double k) {
        double[] c = {Img.r(rgb), Img.g(rgb), Img.b(rgb)};
        double l = (0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]) / 255, t = Math.pow(l, 0.85), gray = l * 255;
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) {
            double base = SH[i] + (HL[i] - SH[i]) * t, des = gray + (c[i] - gray) * 0.65;
            out[i] = 0.5 * base + 0.5 * des;
        }
        out[0] -= 6 * (1 - t);
        out[2] += 12 * (1 - t);
        int[] v = new int[3];
        for (int i = 0; i < 3; i++) v[i] = Math.max(0, Math.min(255, (int) Math.rint(out[i] * k)));   // rint = round half to even, like Python's round
        return (v[0] << 16) | (v[1] << 8) | v[2];
    }
}
