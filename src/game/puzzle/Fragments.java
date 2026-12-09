package game.puzzle;

import game.puzzle.dots.PegPuzzle;
import game.puzzle.radio.Radio;

import java.util.ArrayList;
import java.util.List;

/**
 * The memory fragments: pieces of one pane of glass. The three main puzzles give the first three (the kitchen's water puzzle
 * gives the key instead); the fourth lies by the front door of the emptied living room, after the chase and that night. There the four
 * are put back together in the photo frame (puzzle/PicturePuzzle). No drawing here: see ui/fx/FragmentFx for the animation.
 *
 * Which puzzle gives which fragment is the order of SOURCE below (index 0 = fragment 1).
 */
public final class Fragments {
    public static final int TOTAL = 4;
    /** Which piece comes from which puzzle (the index into ITEMS and SOURCE). The shadows are lifted by RADIO (the living room's bathroom and kitchen doors) and MIRROR (the kitchen table). */
    public static final int MIRROR = 0, RADIO = 1, VAULT = 2, HIDDEN = 3;
    /* One per puzzle (index 0 = the mirror, 1 = the radio, 2 = the vault): which piece of the pane it is, and its sprite. Its NUMBER is not fixed: see nextNumber. */
    /**
     * Each piece's description says where it is from and WHICH SHADOW FEARS IT (the radio's piece: the two living room doors; the
     * mirror's: the kitchen table), and its clue points there. The vault's piece has no clue: the chase starts as it lands.
     * STORY: placeholder words.
     */
    public static final Item[] ITEMS = {
        new Item("frag1", "Memory fragment", "frag1", false,
            "Glass from the bathroom mirror. The shadow over the kitchen table fears it: select it, press E on the shadow.",
            "Where we ate together, a shadow sits on the table. This light can drive it off."),
        new Item("frag2", "Memory fragment", "frag2", false,
            "Glass from the bedroom radio. The shadow on the living room's two lower doors fears it: select it, press E on one.",
            "Where we sat together, two doors are choked with shadow. This light can open them."),
        new Item("frag3", "Memory fragment", "frag3", false,
            "Glass from the vault behind Father's picture. No shadow here fears it... something else is coming.", null),
        new Item("frag4", "Memory fragment", "frag4", false,
            "The last piece of the pane. With the other three it makes one glass again.",
            "Four pieces of one pane. Which frame here is missing its glass?"),
    };
    /** Where each fragment comes from (shown under the animation). */
    public static final String[] SOURCE = {"the bathroom mirror", "the bedroom radio", "the vault behind the office picture", "the floor by the front door"};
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
    public static Item item(int idx, int number) { return ITEMS[idx].named(label(number)); }
    /** "Memory fragment 2 of 4". */
    public static String label(int number) { return "Memory fragment " + number + " of " + TOTAL; }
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
