package game.story;

import game.Images;
import java.awt.image.BufferedImage;

/**
 * One thing from the MC's childhood, lying in the Present living room (a PLACEHOLDER for now).
 * ENCAPSULATION: everything is fixed once made; whether it has been remembered yet is kept by the Prologue.
 */
public final class Keepsake {
    public final String id;          // the hotspot id
    public final String label;       // the name shown in the prompt
    public final int x, y;           // where its sprite is drawn in the room
    public final boolean standing;   // true: stands up from the floor (a toy), so it is solid. false: lies flat (a sheet of paper)
    public final Script.Line line;   // what the MC says on looking at it (res/script/script.txt)
    public final String note;        // what goes in the notebook
    public final BufferedImage img;  // res/images/story/<sprite>.png

    public Keepsake(String id, String label, String sprite, int x, int y, boolean standing, Script.Line line, String note) {
        this.id = id; this.label = label; this.x = x; this.y = y; this.standing = standing; this.line = line; this.note = note;
        this.img = Images.loadOrBlank("res/images/story/" + sprite + ".png", 12, 12);
    }

    public int width() { return img.getWidth(); }
    public int height() { return img.getHeight(); }

    /** The y line used for depth: the bottom of a standing thing, the top of a flat one (so the player always walks over paper). */
    public int baseY() { return standing ? y + height() : y; }
}
