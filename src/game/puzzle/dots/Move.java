package game.puzzle.dots;

/** Polymorphism: different kinds of move, the same apply() call. */
public abstract class Move {
    protected final int hubIndex;
    protected Move(int hubIndex) { this.hubIndex = hubIndex; }
    public int hub() { return hubIndex; }
    public abstract void apply(Board b);
    public abstract String label();
}
