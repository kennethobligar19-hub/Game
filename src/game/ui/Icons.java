package game.ui;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * The item sprites: 16x16 icons (i_*) for the inventory and the small sprites (w_*) that sit on furniture in the rooms.
 * They are PNG files in res/items/ made by tools/make_puzzle_art.py, in the same palette and pixel size as the room art,
 * and they are always drawn at 1:1 (never scaled), like everything else in the game. A missing file draws nothing.
 */
public final class Icons {
    private Icons() {}
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    public static BufferedImage img(String key) { return CACHE.computeIfAbsent(key, Icons::load); }

    private static BufferedImage load(String key) {
        try { return ImageIO.read(new File("res/items/" + key + ".png")); }
        catch (IOException | IllegalArgumentException e) { return new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB); }
    }
}
