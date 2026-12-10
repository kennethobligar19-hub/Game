package game.items;

import game.puzzle.MirrorPuzzle;
import game.puzzle.dots.PegPuzzle;
import game.puzzle.radio.Radio;
import java.util.ArrayList;
import java.util.List;


/**
 * The memory fragments: pieces of one pane of glass. The three main puzzles give one each (the kitchen's water puzzle gives the
 * key instead). The radio's and the mirror's pieces drive the shadows off the doors and the table. No drawing here: see ui/fx/FragmentFx
 * for the animation.
 *
 * Which puzzle gives which fragment is the order of SOURCE below (index 0 = fragment 1).
 */
public final class Fragments {
    public static final int TOTAL = 4;
    /** Which piece comes from which puzzle (the index into ITEMS and SOURCE). The shadows are lifted by RADIO (the living room's bathroom and kitchen doors) and MIRROR (the kitchen table). */
    public static final int MIRROR = 0, RADIO = 1, VAULT = 2, TRAUMA = 3;   // TRAUMA: given by the story, not by a puzzle
    /* One per puzzle (index 0 = the mirror, 1 = the radio, 2 = the vault): which piece of the pane it is, and its sprite. Its NUMBER is not fixed: see nextNumber. */
    /**
     * Each piece's description says where it is from and WHICH SHADOW FEARS IT (the radio's piece: the two living room doors; the
     * mirror's: the kitchen table), and its clue points there. The vault's piece has no clue: nothing is left to point to.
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
            "Glass from Tatay's desk, from the drawer where he hid the document.", null),
        new Item("frag4", "Memory fragment", "frag4", false,
            "The last piece. It was inside Trauma, with the child.", null),
    };
    /** Where each fragment comes from (shown under the animation). */
    public static final String[] SOURCE = {"the bathroom mirror", "the bedroom radio", "Tatay's desk drawer", "inside Trauma"};
    private final boolean[] earned = new boolean[ITEMS.length];
    private int delivered;

    /**
     * The number the next fragment gets, counting the ones the player already has: the first fragment they receive is 1 of 4,
     * the second is 2 of 4 ... whichever puzzle it comes from. Call once, when its animation starts.
     */
    public int nextNumber() { return ++delivered; }
    /** How many fragments have been numbered (received, or on their way to the bag). */
    public int delivered() { return delivered; }
    /** Which piece the item with this id is (an index into ITEMS), or -1 when it is not a fragment. */
    public static int indexOf(String id) {
        for (int i = 0; i < ITEMS.length; i++) if (ITEMS[i].id.equals(id)) return i;
        return -1;
    }
    /** The bag item for the piece from puzzle `idx`, named by its number: "Memory fragment 2 of 4". */
    public static Item item(int idx, int number) { return ITEMS[idx].named(label(number)); }
    /** "Memory fragment 2 of 4". */
    public static String label(int number) { return "Memory fragment " + number + " of " + TOTAL; }
    /** The line shown when it lands in the bag: how many the player has now, and how many are left. */
    public static String landed(int number) { return label(number) + " is in your bag. " + (number >= TOTAL ? "That is all of them." : (TOTAL - number) + " more to find."); }


    /** The fragments whose puzzle has been solved since the last call (each is returned once). */
    public List<Integer> newlyEarned(MirrorPuzzle mirror, Radio radio, PegPuzzle pegs) {
        boolean[] solved = {mirror.solved(), radio.isSolved(), pegs.solved()};
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < solved.length; i++) if (solved[i] && !earned[i]) { earned[i] = true; out.add(i); }
        return out;
    }
    public boolean earned(int i) { return earned[i]; }
    /** A scene hands this piece over itself, so newlyEarned() must not send it again. */
    public void claim(int i) { earned[i] = true; }
}
