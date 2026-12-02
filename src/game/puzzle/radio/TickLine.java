package game.puzzle.radio;

/** A line with some tick marks, one of which carries a red X. */
public class TickLine extends PaperItem {
    private final int ticks, xIndex;
    public TickLine(int ticks, int xIndex) {
        if (xIndex < 0 || xIndex >= ticks) throw new IllegalArgumentException("X outside the line");
        this.ticks = ticks; this.xIndex = xIndex;
    }
    public int getTicks() { return ticks; }
    public int getXIndex() { return xIndex; }
    @Override public boolean isLine() { return true; }
    @Override public String render() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ticks; i++) { sb.append(i == xIndex ? "X" : "|"); if (i < ticks - 1) sb.append("-------"); }
        return sb.toString();
    }
}
