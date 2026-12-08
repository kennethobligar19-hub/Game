package game.puzzle.dots;

public class BlueDot extends Dot {
    public BlueDot(int y, Column c) { super(y, c); }
    @Override public String symbol() { return "B"; }
    @Override public String colorName() { return "blue"; }
}
