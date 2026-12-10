package game.puzzle;

import game.items.Item;
import game.items.Items;

/**
 * The bathroom mirror. Its reflection is only a SHADOW of the MC with red eyes. Three things of the MC are lying around the house;
 * dragged from the bag onto the glass, each one reveals the real sprite of one part of the MC: the hair tie the head, the ID the body,
 * the shoes the legs. No drawing here.
 * Edit ITEM and FRAGMENT to change what the parts want and what they remember.
 */
public final class MirrorPuzzle {
    public static final int PATCHES = 3;
    /** Part 0 (the head), 1 (the body), 2 (the legs with the shoes): the item that reveals it. */
    public static final String[] ITEM = {Items.HAIR_TIE.id, Items.ID_CARD.id, Items.SHOES.id};
    /** The memory each part gives back (also written into the notes book). */
    public static final String[] FRAGMENT = {
        "Memory: you tied your hair up in front of this mirror every morning, the blue tie on the last twist, and told yourself that today would be an ordinary day.",
        "Memory: the ID on its strap, worn flat against your chest. You touched it before every door, to be sure it was still there and so were you.",
        "Memory: black shoes by the door, laces double-knotted. The sound of them on the hall floor was the sound of you being home."
    };
    public static final String DONE_TEXT = "The glass is clear. The shadow is gone and the reflection is you again: hair tied up, ID on your chest, shoes on. Nothing is missing.";

    private final boolean[] cleared = new boolean[PATCHES];
    private int latest = -1, fresh = -1;

    /** The patch this item clears, or -1 when the item does not belong to the reflection. */
    public int patchFor(Item it) {
        if (it == null) return -1;
        for (int i = 0; i < PATCHES; i++) if (ITEM[i].equals(it.id)) return i;
        return -1;
    }
    public boolean isCleared(int patch) { return cleared[patch]; }
    public boolean clear(int patch) {
        if (cleared[patch]) return false;
        cleared[patch] = true; latest = fresh = patch; return true;
    }
    public int count() { int n = 0; for (boolean b : cleared) if (b) n++; return n; }
    /** Bit i is set when patch i is clear (picks the wall mirror's picture). */
    public int mask() { int m = 0; for (int i = 0; i < PATCHES; i++) if (cleared[i]) m |= 1 << i; return m; }
    public boolean solved() { return count() == PATCHES; }
    public String fragment(int patch) { return FRAGMENT[patch]; }
    /** The patch cleared most recently (kept), or -1. */
    public int latest() { return latest; }
    /** The patch cleared since the screen was last opened (returned once), or -1. */
    public int takeFresh() { int f = fresh; fresh = -1; return f; }
}
