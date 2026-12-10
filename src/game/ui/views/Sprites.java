package game.ui.views;

import game.media.Images;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * The pixel sprites of the puzzle screens (res/images/ui/), always drawn at 1:1.
 * ABSTRACTION: a puzzle screen names a sprite; where it is kept and when it is loaded is known only here.
 * DSA: a HashMap name -> picture, so each file is read from disk once.
 */
final class Sprites {
    private Sprites() { }
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    static void draw(Graphics2D g, String name, int x, int y) {
        BufferedImage image = CACHE.get(name);
        if (image == null) {
            image = Images.loadOrBlank("res/images/ui/" + name + ".png", 1, 1);
            CACHE.put(name, image);
        }
        g.drawImage(image, x, y, null);
    }
}
