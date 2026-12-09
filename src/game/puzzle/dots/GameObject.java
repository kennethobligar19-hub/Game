package game.puzzle.dots;

/**
 * Abstraction: everything on the peg board has a name and can describe itself.
 * INHERITANCE / POLYMORPHISM: Peg and Hub (below) extend it and override describe(); Hub is also Rotatable.
 */
public abstract class GameObject {
    private final String name;
    protected GameObject(String name) { this.name = name; }
    public String getName() { return name; }
    public abstract String describe();

    /** The two colours a peg can have. ORANGE is the colour the clue case shows on the left and centre columns. */
    public enum PegColor { ORANGE, BLUE }

    /** Anything that can be turned like a hub. */
    public interface Rotatable {
        void rotateClockwise();
        void rotateCounterClockwise();
    }

    /** Encapsulation: a peg hides its colour; it only changes through methods. */
    public static class Peg extends GameObject {
        private PegColor color;
        public Peg(String name, PegColor color) { super(name); this.color = color; }
        public PegColor getColor() { return color; }
        public void setColor(PegColor c) { this.color = c; }
        @Override public String describe() { return getName() + "=" + (color == PegColor.ORANGE ? "O" : "B"); }
    }

    /** A hub turns the ring of 6 pegs around it (clockwise from the top peg). */
    public static class Hub extends GameObject implements Rotatable {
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
}
