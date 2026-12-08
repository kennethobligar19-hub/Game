package game.puzzle.dots;

/** Abstraction: a dot has a height (smaller = higher up) and a column; subclasses give it a colour. */
public abstract class Dot implements Comparable<Dot> {
    private final int y;
    private final Column column;
    protected Dot(int y, Column column) { this.y = y; this.column = column; }
    public int getY() { return y; }
    public Column getColumn() { return column; }
    public abstract String symbol();
    public abstract String colorName();
    /** Dots are compared by y so a PriorityQueue hands them out top to bottom. */
    @Override public int compareTo(Dot other) { return Integer.compare(this.y, other.y); }
}
