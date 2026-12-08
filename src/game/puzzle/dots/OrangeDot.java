package game.puzzle.dots;

public class OrangeDot extends Dot {
    public OrangeDot(int y, Column c) { super(y, c); }
    @Override public String symbol() { return "O"; }
    @Override public String colorName() { return "orange"; }
}
