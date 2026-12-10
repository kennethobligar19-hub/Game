package game.puzzle.radio;

/**
 * Abstraction: one thing on the paper, top to bottom.
 * INHERITANCE / POLYMORPHISM: TickLine and Gap (below) extend it and override render().
 */
public abstract class PaperItem {
    public abstract String render();
    public boolean isLine() { return false; }

    /** A line with some tick marks, one of which carries a red X. */
    public static class TickLine extends PaperItem {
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

    /** Empty space between two lines. */
    public static class Gap extends PaperItem {
        @Override public String render() { return ""; }
    }
}
