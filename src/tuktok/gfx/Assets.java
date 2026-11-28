package tuktok.gfx;

import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;

/** Central sprite registry (built once at start-up). */
public final class Assets {
    private Assets() {}
    private static final Map<String, BufferedImage> IMG = new LinkedHashMap<>();
    private static final Map<String, SpriteSet> SETS = new LinkedHashMap<>();
    private static final BufferedImage[] TRAUMA;

    static {
        SpriteFactory.buildAll(IMG, SETS);
        TRAUMA = SpriteFactory.trauma();
    }

    public static BufferedImage img(String key) {
        BufferedImage i = IMG.get(key);
        if (i == null) throw new IllegalArgumentException("Missing sprite: " + key);
        return i;
    }
    public static SpriteSet set(String key) { return SETS.get(key); }
    public static BufferedImage[] trauma() { return TRAUMA; }
    public static Map<String, BufferedImage> all() { return IMG; }
    public static Map<String, SpriteSet> sets() { return SETS; }
}
