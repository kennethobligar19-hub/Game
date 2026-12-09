package game.puzzle;

import game.story.Script;

/**
 * The photo frame on the table of the emptied living room (rooms/EmptyLivingRoom): the four memory fragments are the four pieces of its glass. Each piece goes back in its
 * own place (frag1 in place 0 ... frag4 in place 3: the pieces are cut from one pane in src/tools/MakePuzzleArt.java, panePieces).
 * A piece in the wrong place, or anything that is not a piece, changes nothing and stays in the bag. No drawing here: see ui/views/PictureView.
 */
public final class PicturePuzzle {
    public static final int PIECES = 4;
    /** Shown when the glass is whole again (script: PHOTO_WHOLE). */
    public static final String DONE_TEXT = game.story.Script.text("PHOTO_WHOLE");
    private final boolean[] placed = new boolean[PIECES];

    /** Which piece of the pane an item is (0..3), or -1 if it is not one of the fragments. */
    public static int pieceOf(Item it) {
        if (it == null || !it.id.startsWith("frag") || it.id.length() != 5) return -1;
        int k = it.id.charAt(4) - '1';
        return k >= 0 && k < PIECES ? k : -1;
    }

    /**
     * Puts `it` in place `slot` of the frame (-1 = not over any place). Returns what the MC thinks, or null for nothing to say.
     * The right piece in its own place is used up (it leaves the bag).
     */
    public String place(Item it, int slot, Inventory inv) {
        int k = pieceOf(it);
        if (k < 0) return "That doesn't belong in the frame.";
        if (slot < 0) return null;
        if (placed[slot]) return "There's already glass there.";
        if (k != slot) return "It doesn't fit there.";
        placed[slot] = true;
        inv.remove(it.id);
        return solved() ? DONE_TEXT : "It fits.";
    }

    public boolean isPlaced(int slot) { return placed[slot]; }
    public int count() { int n = 0; for (boolean b : placed) if (b) n++; return n; }
    public boolean solved() { return count() == PIECES; }

    /** For testing: every piece in place. */
    public void solveAll() { for (int i = 0; i < PIECES; i++) placed[i] = true; }
}
