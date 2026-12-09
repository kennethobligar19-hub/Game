package game.puzzle.dots;

import game.puzzle.dots.GameObject.Hub;
import game.puzzle.dots.GameObject.Peg;
import game.puzzle.dots.GameObject.PegColor;

/**
 * The peg board. Pegs: indices 0-3 centre (C0..C3), 4-9 left (L0..L5), 10-15 right (R0..R5).
 * Hub h turns C[h], R[2h], R[2h+1], C[h+1], L[2h+1], L[2h] (clockwise from the top); neighbouring hubs share a centre peg.
 * GOAL (the clue case): every centre and left peg ORANGE, every right peg BLUE.
 */
public class Board {
    public static final int PEGS = 16, HUBS = 3;
    private final Peg[] pegs = new Peg[PEGS];
    private final Hub[] hubs = new Hub[HUBS];

    @SuppressWarnings("this-escape")
    public Board() {
        for (int i = 0; i < PEGS; i++) pegs[i] = new Peg(nameOf(i), PegColor.ORANGE);
        for (int h = 0; h < HUBS; h++) {
            Peg[] ring = {pegs[h], pegs[10 + 2 * h], pegs[11 + 2 * h], pegs[h + 1], pegs[5 + 2 * h], pegs[4 + 2 * h]};
            hubs[h] = new Hub("Hub" + (h + 1), ring);
        }
        reset();
    }
    /** Back to the starting state. */
    public void reset() { decode(startState()); }

    private static String nameOf(int i) { return i < 4 ? "C" + i : (i < 10 ? "L" + (i - 4) : "R" + (i - 10)); }
    public Hub getHub(int i) { return hubs[i]; }
    public PegColor colorOf(int peg) { return pegs[peg].getColor(); }

    /** Bitmask encoding of the board (bit set = BLUE). */
    public int encode() {
        int s = 0;
        for (int i = 0; i < PEGS; i++) if (pegs[i].getColor() == PegColor.BLUE) s |= (1 << i);
        return s;
    }
    public void decode(int s) {
        for (int i = 0; i < PEGS; i++) pegs[i].setColor(((s >> i) & 1) == 1 ? PegColor.BLUE : PegColor.ORANGE);
    }
    /** Starting state: C0, C1, L0, L1, R0, R1 are BLUE. */
    public static int startState() { int s = 0; for (int i : new int[]{0, 1, 4, 5, 10, 11}) s |= 1 << i; return s; }
    /** Centres and left ORANGE, right BLUE. */
    public static int goalState() { int s = 0; for (int i = 10; i < 16; i++) s |= 1 << i; return s; }
    public boolean isSolved() { return encode() == goalState(); }
}
