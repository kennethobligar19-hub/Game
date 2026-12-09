package tools;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * A tiny pixel canvas for drawing sprites with shapes and a few hand-placed pixels. A pixel is a palette LETTER (0 = empty);
 * image() turns the letters into the graded colours of Palette.
 *
 * ENCAPSULATION: the letter grid is private; use shape / set / get / outline.
 * COMPOSITION: a Canvas HAS a grid of letters and makes an Img.
 * DSA: shapes are HashSets of cells (union, difference and "is this cell inside?" are set operations); a 2D char array is the grid;
 * outline() is a neighbour scan that collects the new cells first and writes them after, so it does not grow into itself.
 */
final class Canvas {
    /** One cell of a shape. */
    static final class P {
        private final int x;
        private final int y;
        P(int x, int y) { this.x = x; this.y = y; }
        int x() { return x; }
        int y() { return y; }
        @Override public boolean equals(Object o) { return o instanceof P && ((P) o).x == x && ((P) o).y == y; }   // cells are kept in sets
        @Override public int hashCode() { return x * 1000 + y; }
    }

    private final int w, h;
    private final char[][] px;

    Canvas(int w, int h) { this.w = w; this.h = h; this.px = new char[h][w]; }

    private boolean inside(int x, int y) { return x >= 0 && x < w && y >= 0 && y < h; }

    /** The letter at (x, y), or 0 when it is empty or outside the canvas. */
    char get(int x, int y) { return inside(x, y) ? px[y][x] : 0; }

    /** Puts one letter (ignored outside the canvas). */
    void set(int x, int y, char c) { if (inside(x, y)) px[y][x] = c; }

    /** Fills the cells with `base`. Cells on the top / left rim get `hi`, cells on the bottom / right rim get `lo` (0 = none): light from the top-left. */
    void shape(Set<P> cells, char base, char hi, char lo) {
        for (P p : cells) {
            boolean lit = !cells.contains(new P(p.x(), p.y() - 1)) || !cells.contains(new P(p.x() - 1, p.y()));
            boolean shaded = !cells.contains(new P(p.x(), p.y() + 1)) || !cells.contains(new P(p.x() + 1, p.y()));
            char c = base;
            if (hi != 0 && lit) c = hi;
            if (lo != 0 && shaded && !lit) c = lo;
            set(p.x(), p.y(), c);
        }
    }

    void shape(Set<P> cells, char base) { shape(cells, base, (char) 0, (char) 0); }

    /** A 1 px outline of letter `c` around everything drawn so far. */
    void outline(char c) {
        Set<P> add = new HashSet<>();
        int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (px[y][x] != 0) continue;
                for (int[] d : around) {
                    char n = get(x + d[0], y + d[1]);
                    if (n != 0 && n != c) { add.add(new P(x, y)); break; }
                }
            }
        }
        for (P p : add) px[p.y()][p.x()] = c;
    }

    void outline() { outline('O'); }

    Img image() {
        Img im = new Img(w, h);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (px[y][x] != 0) im.set(x, y, Palette.argb(px[y][x]));
        return im;
    }

    /** A canvas read from rows of letters ('.' = empty). */
    static Canvas fromMap(String... rows) {
        Canvas c = new Canvas(rows[0].length(), rows.length);
        for (int y = 0; y < rows.length; y++) for (int x = 0; x < rows[y].length(); x++) if (rows[y].charAt(x) != '.') c.px[y][x] = rows[y].charAt(x);
        return c;
    }

    // ---- shapes ----
    static Set<P> rect(int x, int y, int w, int h) {
        Set<P> s = new HashSet<>();
        for (int j = y; j < y + h; j++) for (int i = x; i < x + w; i++) s.add(new P(i, j));
        return s;
    }

    /** The cells whose centre lies inside the ellipse. */
    static Set<P> ell(double cx, double cy, double rx, double ry) {
        Set<P> s = new HashSet<>();
        for (int y = (int) (cy - ry - 1); y < (int) (cy + ry + 2); y++) {
            for (int x = (int) (cx - rx - 1); x < (int) (cx + rx + 2); x++) {
                double dx = (x + .5 - cx) / rx, dy = (y + .5 - cy) / ry;
                if (dx * dx + dy * dy <= 1.0) s.add(new P(x, y));
            }
        }
        return s;
    }

    @SafeVarargs
    static Set<P> union(Collection<P>... parts) {
        Set<P> s = new HashSet<>();
        for (Collection<P> part : parts) s.addAll(part);
        return s;
    }

    static Set<P> minus(Set<P> a, Set<P> b) {
        Set<P> s = new HashSet<>(a);
        s.removeAll(b);
        return s;
    }
}
