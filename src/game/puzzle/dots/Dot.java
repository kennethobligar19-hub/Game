package game.puzzle.dots;

/**
 * Abstraction: a dot has a height (smaller = higher up) and a column; subclasses give it a colour.
 * INHERITANCE / POLYMORPHISM: BlueDot and OrangeDot (below) extend it and override symbol() and colorName().
 */
public abstract class Dot implements Comparable<Dot> {
    /** The three columns of the clue case. */
    public enum Column { LEFT, CENTER, RIGHT }

    private final int y;
    private final Column column;
    protected Dot(int y, Column column) { this.y = y; this.column = column; }
    public int getY() { return y; }
    public Column getColumn() { return column; }
    public abstract String symbol();
    public abstract String colorName();
    /** Dots are compared by y so a PriorityQueue hands them out top to bottom. */
    @Override public int compareTo(Dot other) { return Integer.compare(this.y, other.y); }

    public static class BlueDot extends Dot {
        public BlueDot(int y, Column c) { super(y, c); }
        @Override public String symbol() { return "B"; }
        @Override public String colorName() { return "blue"; }
    }

    public static class OrangeDot extends Dot {
        public OrangeDot(int y, Column c) { super(y, c); }
        @Override public String symbol() { return "O"; }
        @Override public String colorName() { return "orange"; }
    }
}
