package tools;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Depth sorting helper. For each room we cut every standing object (OBJ_YSORT / OBJ_OVERLAY sprites) out of the FINISHED room
 * picture into <room>_over.png, and list them in <room>_over.txt as lines "x y w h baseY".
 * In game, an object is drawn again OVER the player whenever the player's feet are above (behind) the object's base line.
 *
 * COMPOSITION: an Item HAS its sprite (an Img) and its place in the room.   ENCAPSULATION: the game and the other tools only call write().
 * DSA: a List of lines in the order of the items; the base line is the painter's-algorithm sort key (y + height; 9999 = always in front).
 */
final class Occluders {
    private Occluders() {}

    /** One sprite placed in a room: `n` its name, `layer` its drawing layer, (x, y) its corner, `img` its picture. */
    static final class Item {
        private final String n;
        private final String layer;
        private final int x;
        private final int y;
        private final Img img;
        Item(String n, String layer, int x, int y, Img img) { this.n = n; this.layer = layer; this.x = x; this.y = y; this.img = img; }
        String n() { return n; }
        String layer() { return layer; }
        int x() { return x; }
        int y() { return y; }
        Img img() { return img; }
    }

    /** `finalImg` = the finished room picture, `items` = what stands in the room; writes <stem>_over.png and <stem>_over.txt into `resDir`. */
    static void write(Img finalImg, List<Item> items, Path resDir, String stem) throws java.io.IOException {
        int w = finalImg.width(), h = finalImg.height();
        Img over = new Img(w, h);
        List<String> lines = new ArrayList<>();
        for (Item it : items) {
            if (!it.layer().equals("OBJ_YSORT") && !it.layer().equals("OBJ_OVERLAY")) continue;
            Img s = it.img();
            boolean hit = false;
            for (int j = 0; j < s.height(); j++) {
                for (int i = 0; i < s.width(); i++) {
                    int x = it.x() + i, y = it.y() + j;
                    if (Img.alpha(s.get(i, j)) > 0 && finalImg.inside(x, y)) { over.set(x, y, finalImg.get(x, y)); hit = true; }
                }
            }
            if (hit) {
                int base = it.layer().equals("OBJ_OVERLAY") ? 9999 : it.y() + s.height();
                lines.add(it.x() + " " + it.y() + " " + s.width() + " " + s.height() + " " + base);
            }
        }
        over.save(resDir.resolve(stem + "_over.png"));
        Files.writeString(resDir.resolve(stem + "_over.txt"), ArtTool.joinLines(lines));
    }
}
