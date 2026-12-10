package game.engine;

import game.items.Fragments;
import game.items.Inventory;
import game.media.Sound;
import game.puzzle.MirrorPuzzle;
import game.puzzle.dots.PegPuzzle;
import game.puzzle.radio.Radio;
import game.ui.fx.FragmentFx;
import java.awt.Graphics2D;
import java.util.ArrayDeque;

/**
 * Solving the mirror, the radio or the dots puzzle sends a fragment of glass to the bag, a moment after the puzzle gives in: the piece
 * waits FRAGMENT_WAIT s (the puzzle is seen giving in), then flies (FragmentFx) to its slot in the bag.
 * COMPOSITION: HAS the Fragments book (which pieces were earned and given) and the flying animation.
 * ENCAPSULATION: the queue, the wait and the flight are private; Session asks onTheWay() and is told when a piece lands.
 * DSA: a FIFO ArrayDeque of the pieces earned and not yet flown (two puzzles can be solved in one frame).
 */
public final class FragmentDelivery {
    private static final double FRAGMENT_WAIT = 1.5;          // pause before a new glass piece flies, so the puzzle is seen giving in

    private final Fragments fragments = new Fragments();
    private final ArrayDeque<Integer> queue = new ArrayDeque<>();
    private FragmentFx fx;                    // the fragment currently flying to the bag
    private int flyingPiece = -1, flyingNumber;       // which puzzle's fragment is flying, and its number (how many the player has once it lands)
    private boolean given;
    private double wait = -1;

    public Fragments book() { return fragments; }

    /**
     * One tick. Returns the number of the piece that has just landed in the bag (1, 2, 3 ...), or 0 when none did this tick.
     */
    int update(double dt, Inventory inv, MirrorPuzzle mirror, Radio radio, PegPuzzle pegs) {
        queue.addAll(fragments.newlyEarned(mirror, radio, pegs));
        if (fx == null && !queue.isEmpty()) {
            if (wait < 0) { wait = FRAGMENT_WAIT; Sound.play("frag_crack"); }   // the puzzle gives in
            wait -= dt;
            if (wait <= 0) {
                wait = -1; flyingPiece = queue.poll(); given = false; flyingNumber = fragments.nextNumber();
                inv.ensureVisible(inv.items().size());                        // the slot it lands in must be on screen
                int slot = Math.min(inv.items().size() - inv.scroll(), Inventory.VISIBLE - 1);
                fx = new FragmentFx(flyingNumber, Fragments.TOTAL, Fragments.ITEMS[flyingPiece].icon, Fragments.SOURCE[flyingPiece], slot);
            }
        }
        if (fx == null) return 0;
        fx.update(dt);
        int landed = 0;
        if (fx.arrived() && !given) {
            given = true;
            inv.add(Fragments.item(flyingPiece, flyingNumber));
            landed = flyingNumber;
        }
        if (fx.finished()) fx = null;
        return landed;
    }

    /** A piece a scene gives (the story's own, or a puzzle's coming out of its memory): it flies like the others, and only once. */
    void give(int piece) {
        if (fragments.earned(piece)) return;                  // a loaded game already has it
        fragments.claim(piece);
        queue.add(piece);
    }

    /** A fragment is waiting to fly or its animation is still playing (the landing flash too). */
    boolean onTheWay() { return !queue.isEmpty() || fx != null; }

    /** True while the piece hangs shimmering before it flies. */
    boolean hanging() { return fx != null && fx.hanging(); }

    /** The flying piece is over everything, even the bag it flies into. */
    void render(Graphics2D g) { if (fx != null) fx.render(g); }

}
