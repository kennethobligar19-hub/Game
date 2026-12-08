package game.puzzle.radio;

/** Abstraction: one thing on the paper, top to bottom. */
public abstract class PaperItem {
    public abstract String render();
    public boolean isLine() { return false; }
}
