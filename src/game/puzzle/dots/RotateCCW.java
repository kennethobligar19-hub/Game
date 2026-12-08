package game.puzzle.dots;

public class RotateCCW extends Move {
    public RotateCCW(int h) { super(h); }
    @Override public void apply(Board b) { b.getHub(hubIndex).rotateCounterClockwise(); }
    @Override public String label() { return "Hub " + (hubIndex + 1) + " counter-clockwise"; }
}
