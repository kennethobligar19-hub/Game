package game.puzzle.dots;

/** Polymorphism: different kinds of move (RotateCW and RotateCCW, below), the same apply() call. */
public abstract class Move {
    protected final int hubIndex;
    protected Move(int hubIndex) { this.hubIndex = hubIndex; }
    public int hub() { return hubIndex; }
    public abstract void apply(Board b);
    public abstract String label();

    public static class RotateCW extends Move {
        public RotateCW(int h) { super(h); }
        @Override public void apply(Board b) { b.getHub(hubIndex).rotateClockwise(); }
        @Override public String label() { return "Hub " + (hubIndex + 1) + " clockwise"; }
    }

    public static class RotateCCW extends Move {
        public RotateCCW(int h) { super(h); }
        @Override public void apply(Board b) { b.getHub(hubIndex).rotateCounterClockwise(); }
        @Override public String label() { return "Hub " + (hubIndex + 1) + " counter-clockwise"; }
    }
}
