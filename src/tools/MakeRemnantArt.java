package tools;

import java.nio.file.Path;
import java.util.Map;

/**
 * Builds the poses of the parents' REMNANTS (the faint memories of them in each Past room) -> res/images/npc/.
 *
 * Input : res/images/npc/father_walk.png, res/images/npc/mother_walk.png  (64x128 walk sheets, same layout as res/images/player/mc.png:
 *         4 columns x 4 rows of 16x32 frames; rows = down, left, right, up)
 * Output: res/images/npc/<who>_<pose>.png  (every pixel keeps alpha 0 or 255; the game draws them slightly transparent at run time)
 *
 * Poses are the walk frames cropped (and for sleeping, with the eyes closed), so they keep the sheet's own colours.
 * Run from the project folder:   java -cp out tools.MakeRemnantArt
 *
 * INHERITANCE: extends ArtTool.   ENCAPSULATION: a pose is only made through frame / topRows / closeEyes / save.
 * DSA: Map who -> sheet file and Map row name -> row number (lookup tables instead of if-chains); a threshold on the alpha keeps it 0 / 255.
 */
public final class MakeRemnantArt extends ArtTool {
    private static final int FW = 16, FH = 32;
    private static final Map<String, Integer> ROW = Map.of("down", 0, "left", 1, "right", 2, "up", 3);

    private static Path out(String name) { return res("res", "images", "npc", name); }

    private static Img frame(String who, String row, int col) throws java.io.IOException {
        Img sheet = Img.load(out(who + "_walk.png"));
        return sheet.crop(col * FW, ROW.get(row) * FH, col * FW + FW, ROW.get(row) * FH + FH);
    }

    /** Rows y0..y1-1 of a frame (head and shoulders): the rest of the body is hidden by furniture or a blanket. */
    private static Img topRows(Img img, int y0, int y1) { return img.crop(0, y0, FW, y1); }

    /** Where a parent's eyes are and what colours close them: the eye rows, the columns, the lash row, skin and lash colour. */
    private static final class Lids {
        private final int[] eyeRows;
        private final int x0;
        private final int x1;
        private final int lashRow;
        private final int skin;
        private final int lash;
        Lids(int[] eyeRows, int x0, int x1, int lashRow, int skin, int lash) { this.eyeRows = eyeRows; this.x0 = x0; this.x1 = x1; this.lashRow = lashRow; this.skin = skin; this.lash = lash; }
        int[] eyeRows() { return eyeRows; }
        int x0() { return x0; }
        int x1() { return x1; }
        int lashRow() { return lashRow; }
        int skin() { return skin; }
        int lash() { return lash; }
    }
    private static final Lids FATHER = new Lids(new int[]{8, 9, 10}, 4, 11, 9, Img.make(0xb5, 0x9d, 0x88, 255), Img.make(0x3e, 0x2a, 0x22, 255));
    private static final Lids MOTHER = new Lids(new int[]{9, 10}, 3, 12, 10, Img.make(0xbc, 0xa9, 0x9e, 255), Img.make(0x34, 0x1e, 0x38, 255));

    /** Replaces the eyes (black pupils and light whites) with skin and one dark lash line. */
    private static Img closeEyes(Img img, String who) {
        Lids l = who.equals("father") ? FATHER : MOTHER;
        for (int y : l.eyeRows()) {
            for (int x = l.x0(); x <= l.x1(); x++) {
                int p = img.get(x, y);
                if (Img.alpha(p) == 0) continue;
                double lum = (Img.r(p) + Img.g(p) + Img.b(p)) / 3.0;
                if (lum < 24 || lum > 140) img.set(x, y, l.skin());              // black pupil or light white of the eye
            }
        }
        for (int x = l.x0(); x <= l.x1(); x++) {                                // the closed lid: a dark line under each eye
            int p = img.get(x, l.lashRow());
            if (Img.alpha(p) != 0 && (Img.r(p) + Img.g(p) + Img.b(p)) / 3.0 > 100) img.set(x, l.lashRow(), l.lash());
        }
        return img;
    }

    private static void save(Img img, String name) throws java.io.IOException {
        for (int y = 0; y < img.height(); y++) {                                // the sheets only use alpha 0 / 255: keep it that way
            for (int x = 0; x < img.width(); x++) {
                int p = img.get(x, y);
                img.set(x, y, (p & 0xFFFFFF) | (Img.alpha(p) >= 128 ? 0xFF000000 : 0));
            }
        }
        img.save(out(name + ".png"));
        System.out.println("wrote res/images/npc/" + name + ".png (" + img.width() + ", " + img.height() + ")");
    }

    @Override
    void run(String[] args) throws Exception {
        // Sleeping: head and shoulders on the pillow, eyes closed (the blanket in the room art covers the rest)
        save(closeEyes(topRows(frame("mother", "down", 0), 0, 18), "mother"), "mother_sleep");
        save(closeEyes(topRows(frame("father", "down", 0), 0, 19), "father"), "father_sleep");
        // In the bath: head and shoulders above the water, eyes closed
        save(closeEyes(topRows(frame("mother", "down", 0), 0, 16), "mother").crop(0, 3, FW, 16), "mother_bath");
        // Cooking: the mother's back at the stove, the two standing frames of the walk (a small shift of the arms)
        save(frame("mother", "up", 1), "mother_cook_0");
        save(frame("mother", "up", 3), "mother_cook_1");
        // Sitting at the kitchen table, facing the room: head and chest (the table hides the rest)
        save(topRows(frame("father", "down", 0), 0, 27), "father_table");
        // Working at the desk: his back to us (the chair and desk hide the rest)
        save(topRows(frame("father", "up", 0), 0, 26), "father_desk");
        // On the sofa, side by side: heads and shoulders (the sofa hides the rest)
        save(topRows(frame("mother", "up", 0), 0, 26), "mother_sofa");
        save(topRows(frame("father", "up", 0), 0, 26), "father_sofa");
    }

    public static void main(String[] args) throws Exception { new MakeRemnantArt().run(args); }
}
