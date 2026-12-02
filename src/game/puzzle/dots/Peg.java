package game.puzzle.dots;

/** Encapsulation: a peg hides its colour; it only changes through methods. */
public class Peg extends GameObject {
    private PegColor color;
    public Peg(String name, PegColor color) { super(name); this.color = color; }
    public PegColor getColor() { return color; }
    public void setColor(PegColor c) { this.color = c; }
    @Override public String describe() { return getName() + "=" + (color == PegColor.ORANGE ? "O" : "B"); }
}
