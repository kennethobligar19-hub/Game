package game.entity;

import game.media.Sound;
import game.media.Images;
import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * A REMNANT: the faint memory of a parent, standing, sitting or sleeping in a room of the Past (decoration only:
 * it is not solid and the MC cannot talk to it). It only reacts in one way: when the MC comes near it (approach) or the 3rd memory
 * fragment lands (vanish), it fades away slowly and never comes back.
 *
 * INHERITANCE: a Remnant is an Entity (a position and a size; here the size is the sprite's).
 * ABSTRACTION: through Entity it is Drawable, so a room draws it like everything else.
 * POLYMORPHISM: draw() is overridden: the sprite at a steady see-through alpha (fading out only when it vanishes).
 * ENCAPSULATION: sprite, fade state and sort line are private; the room only calls draw() and compareTo().
 * COMPOSITION: a Room HAS Remnants (Room.addRemnant).
 * DSA: Comparable on the sort line (the room keeps them in a sorted list, back to front); a static HashMap caches each sprite once.
 *
 * The sprites (res/images/npc/, made by src/tools/MakeRemnantArt.java) are fully opaque like all the pixel art; the "slightly transparent"
 * look is done here at draw time, so the art itself still follows the 0 / 255 alpha rule.
 */
public class Remnant extends Entity implements Comparable<Remnant> {
    /** How see-through the remnants are (1 = solid). Change this one number to make them fainter or stronger. */
    public static final float ALPHA = 0.55f;
    /** How close the MC (pixels between the MC's box and the sprite) must come to scare a remnant away, and how long the fade lasts. */
    public static final int NOTICE = 28;
    public static final double FADE_SECONDS = 4.0;

    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    private final BufferedImage sprite;
    private final int sortBase;               // the depth line against the furniture (see Room.drawRemnants)
    private long fadeStart = -1;              // when it began to vanish (ms); -1 = not yet. Once set it never goes back.

    /** `name` is a file name in res/images/npc/ without ".png". The remnant stands perfectly still (no flicker, no animation). */
    public Remnant(String name, int x, int y, int sortBase) {
        super(x, y, load(name).getWidth(), load(name).getHeight());
        this.sprite = load(name);
        this.sortBase = sortBase;
    }

    private static BufferedImage load(String name) {
        BufferedImage img = CACHE.get(name);
        if (img == null) {
            try { img = ImageIO.read(new File(Images.resolve("res/images/npc/" + name + ".png"))); }
            catch (Exception e) { throw new RuntimeException("Missing remnant art: res/images/npc/" + name + ".png", e); }
            CACHE.put(name, img);
        }
        return img;
    }

    @Override public int compareTo(Remnant other) { return Integer.compare(sortBase, other.sortBase); }

    public int getSortBase() { return sortBase; }

    /** Begin to vanish (slowly, for good). Calling it again does nothing. */
    public void vanish() { if (fadeStart < 0) fadeStart = System.currentTimeMillis(); }

    /** The MC's box: if it is within NOTICE pixels of the sprite, the remnant starts to vanish. */
    public void approach(Rectangle player) {
        Rectangle me = getBounds();
        int dx = Math.max(0, Math.max(me.x - (player.x + player.width), player.x - (me.x + me.width)));
        int dy = Math.max(0, Math.max(me.y - (player.y + player.height), player.y - (me.y + me.height)));
        if (Math.hypot(dx, dy) > NOTICE || fadeStart >= 0) return;
        vanish();
        Sound.play("remnant_fade");                         // only here: dismissing every room at once stays quiet
    }

    /** 1 = fully there, 0 = gone, at the given time (ms). */
    private float presence(long now) {
        if (fadeStart < 0) return 1f;
        return (float) Math.max(0.0, 1.0 - (now - fadeStart) / (FADE_SECONDS * 1000));
    }

    public boolean isGone() { return isGone(System.currentTimeMillis()); }
    public boolean isGone(long now) { return presence(now) <= 0f; }

    @Override
    public void draw(Graphics2D g) {
        float here = presence(System.currentTimeMillis());
        if (here <= 0f) return;
        float a = ALPHA * here;                                   // steady; it only gets fainter while it vanishes
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, a))));
        g.drawImage(sprite, getX(), getY(), null);
        g.setComposite(old);
    }
}
