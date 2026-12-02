package game.puzzle;

import game.puzzle.dots.PegPuzzle;
import game.puzzle.radio.Radio;

import java.util.ArrayList;
import java.util.List;

/**
 * The memory fragments: pieces of one pane of glass. The three main puzzles give the first three (the kitchen's water puzzle
 * gives the key instead); the fourth lies on the floor of the hidden room, after the shadow chase. In the hidden room the four
 * are put back together in the photo frame (puzzle/PicturePuzzle). No drawing here: see ui/FragmentFx for the animation.
 *
 * Which puzzle gives which fragment is the order of SOURCE below (index 0 = fragment 1).
 */
public final class Fragments {
    public static final int TOTAL = 4;
    /** One per puzzle (index 0 = the mirror, 1 = the radio, 2 = the vault): which piece of the pane it is, and its sprite. Its NUMBER is not fixed: see nextNumber. */
    public static final Item[] ITEMS = {
        new Item("frag1", "Memory fragment", "frag1"),
        new Item("frag2", "Memory fragment", "frag2"),
        new Item("frag3", "Memory fragment", "frag3"),
        new Item("frag4", "Memory fragment", "frag4"),
    };
    /** Where each fragment comes from (shown under the animation, and in the notes). */
    public static final String[] SOURCE = {"the bathroom mirror", "the bedroom radio", "the vault behind the office picture", "the hidden room"};
    private static final String[] TAIL = {
        "from the bathroom mirror once the shadow was gone.",
        "from the bedroom radio once the static cleared.",
        "from the vault behind the office picture.",
        "lying on the floor of the hidden room."
    };
    private final boolean[] earned = new boolean[ITEMS.length];
    private int delivered;

    /**
     * The number the next fragment gets, counting the ones the player already has: the first fragment they receive is 1 of 4,
     * the second is 2 of 4 ... whichever puzzle it comes from. Call once, when its animation starts.
     */
    public int nextNumber() { return ++delivered; }
    /** How many fragments have been numbered (received, or on their way to the bag). */
    public int delivered() { return delivered; }
    /** The bag item for the piece from puzzle `idx`, named by its number: "Memory fragment 2 of 4". */
    public static Item item(int idx, int number) { return new Item(ITEMS[idx].id, label(number), ITEMS[idx].icon); }
    /** "Memory fragment 2 of 4". */
    public static String label(int number) { return "Memory fragment " + number + " of " + TOTAL; }
    /** The line written into the notes book. */
    public static String note(int idx, int number) { return label(number) + ": a piece of glass, " + TAIL[idx]; }
    /** The line shown when it lands in the bag: how many the player has now, and how many are left. */
    public static String landed(int number) { return label(number) + " is in your bag. " + (number >= TOTAL ? "That is all of them." : (TOTAL - number) + " more to find."); }


    /** The fragments whose puzzle has been solved since the last call (each is returned once). */
    public List<Integer> newlyEarned(MirrorPuzzle mirror, Radio radio, PegPuzzle pegs, boolean hiddenFound) {
        boolean[] solved = {mirror.solved(), radio.isSolved(), pegs.solved(), hiddenFound};
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < solved.length; i++) if (solved[i] && !earned[i]) { earned[i] = true; out.add(i); }
        return out;
    }
    public boolean earned(int i) { return earned[i]; }
}
