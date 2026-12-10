package game.ui;

import game.media.Images;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * The item sprites: 16x16 icons (i_*) for the inventory and the small sprites (w_*) that sit on furniture in the rooms.
 * They are PNG files in res/images/items/ made by src/tools/MakePuzzleArt.java, in the same palette and pixel size as the room art,
 * and they are always drawn at 1:1 (never scaled), like everything else in the game. A missing file draws nothing.
 */
public final class Icons {
    private Icons() {}
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    public static BufferedImage img(String key) {
        BufferedImage im = CACHE.get(key);
        if (im == null) { im = Images.loadOrBlank("res/images/items/" + key + ".png", 16, 16); CACHE.put(key, im); }
        return im;
    }
}
