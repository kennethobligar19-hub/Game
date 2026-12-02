package game.puzzle.dots;

/** A hub turns the ring of 6 pegs around it (clockwise from the top peg). */
public class Hub extends GameObject implements Rotatable {
    private final Peg[] ring;
    public Hub(String name, Peg[] ring) { super(name); this.ring = ring; }

    @Override public void rotateClockwise() {
        PegColor last = ring[ring.length - 1].getColor();
        for (int i = ring.length - 1; i > 0; i--) ring[i].setColor(ring[i - 1].getColor());
        ring[0].setColor(last);
    }
    @Override public void rotateCounterClockwise() {
        PegColor first = ring[0].getColor();
        for (int i = 0; i < ring.length - 1; i++) ring[i].setColor(ring[i + 1].getColor());
        ring[ring.length - 1].setColor(first);
    }
    @Override public String describe() { return getName() + " ring of " + ring.length + " pegs"; }
}
