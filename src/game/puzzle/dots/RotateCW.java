package game.puzzle.dots;

public class RotateCW extends Move {
    public RotateCW(int h) { super(h); }
    @Override public void apply(Board b) { b.getHub(hubIndex).rotateClockwise(); }
    @Override public String label() { return "Hub " + (hubIndex + 1) + " clockwise"; }
}
