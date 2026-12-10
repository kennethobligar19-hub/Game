package game.media;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** The one place that reads a picture from disk. */
public final class Images {
    private Images() { }

    /** Resolves a resource path relative to the folder containing the game files. */
    public static String resolve(String file) {
        String root = System.getProperty("resource.root");
        if (root == null) return file;
        if (file.startsWith("res/")) file = file.substring(4);
        return new File(root, file).getPath();
    }

    /** The picture in this file, or null if it is missing. */
    public static BufferedImage load(String file) {
        try { return ImageIO.read(new File(resolve(file))); } catch (Exception e) { return null; }
    }

    /** The picture in this file, or a see-through w x h picture if it is missing (nothing is drawn). */
    public static BufferedImage loadOrBlank(String file, int w, int h) {
        BufferedImage img = load(file);
        return img != null ? img : new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }
}
