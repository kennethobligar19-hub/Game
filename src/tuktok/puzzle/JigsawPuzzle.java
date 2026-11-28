package tuktok.puzzle;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.ds.BinarySearch;
import tuktok.ds.MergeSort;
import tuktok.gfx.Assets;
import tuktok.model.MemoryFragment;

import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The memory fragments as interlocking jigsaw pieces. Each piece has a tab on its right edge and a matching
 * notch on its left edge; two pieces only snap together (and glow) when their shapes fit. The chain is complete
 * when every joint fits. Swap two pieces at a time. The fitting order is computed with MergeSort and each piece's
 * connector shapes come from its position found with BinarySearch.
 */
public class JigsawPuzzle extends Puzzle {
    private static final class Tile implements Comparable<Tile> {
        final MemoryFragment f; final String icon; final Color tint;
        Tile(MemoryFragment f, String icon, Color tint) { this.f = f; this.icon = icon; this.tint = tint; }
        @Override public int compareTo(Tile o) { return f.compareTo(o.f); }
    }
    private static final String[] ICONS = {"i_jacket", "i_photo2", "i_tape2", "i_doc1", "i_toy", "door"};   // by fragment id 1..6
    private static final Color[] TINTS = {new Color(0x4a3a5a), new Color(0x5a3a3a), new Color(0x3a4a5a), new Color(0x3a5a4a), new Color(0x5a4a3a), new Color(0x4a3a4a)};
    private static final int W = 38, H = 40, TAB = 5;

    private final List<Tile> cur = new ArrayList<>();
    private final List<Tile> sorted;
    private int cursor, selected = -1, swaps, lastJoints;

    public JigsawPuzzle(List<MemoryFragment> frags) { this(frags, 7L); }
    public JigsawPuzzle(List<MemoryFragment> frags, long seed) {
        super("Reconstruct the Night", "Left/Right: move   E: pick / swap   Esc: close");
        List<Tile> tiles = new ArrayList<>();
        for (MemoryFragment f : frags) tiles.add(new Tile(f, ICONS[(f.id() - 1) % ICONS.length], TINTS[(f.id() - 1) % TINTS.length]));
        sorted = MergeSort.sort(tiles);
        cur.addAll(tiles);
        Random r = new Random(seed);
        do { Collections.shuffle(cur, r); } while (joints() == cur.size() - 1 || joints() > 1);
        lastJoints = joints();
    }

    /** Connector index of the right edge of a tile = its position in the true order (BinarySearch). */
    private int right(Tile t) { int i = BinarySearch.indexOf(sorted, t); return i < sorted.size() - 1 ? i : -1; }
    private int left(Tile t) { int i = BinarySearch.indexOf(sorted, t); return i > 0 ? i - 1 : -1; }
    private boolean fits(int i) { return i >= 0 && i < cur.size() - 1 && right(cur.get(i)) >= 0 && right(cur.get(i)) == left(cur.get(i + 1)); }
    private int joints() { int n = 0; for (int i = 0; i < cur.size() - 1; i++) if (fits(i)) n++; return n; }

    @Override protected void step(double dt, Input in) {
        int n = cur.size();
        if (in.tapLeft()) cursor = (cursor + n - 1) % n;
        if (in.tapRight()) cursor = (cursor + 1) % n;
        if (in.tapAct()) {
            if (selected < 0) selected = cursor;
            else {
                if (selected != cursor) { Collections.swap(cur, selected, cursor); swaps++; }
                selected = -1;
                int j = joints();
                if (audio != null) { if (j > lastJoints) audio.pickup(); else audio.tick(); }
                lastJoints = j;
                if (j == n - 1) win();
            }
        }
    }

    // ---- drawing ----------------------------------------------------------------------------------
    private static Shape connector(int kind, double cx, double cy) {
        double r = TAB;
        switch (kind % 5) {
            case 0: return new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
            case 1: { Path2D.Double p = new Path2D.Double(); p.moveTo(cx - r, cy - r); p.lineTo(cx + r, cy); p.lineTo(cx - r, cy + r); p.closePath(); return p; }
            case 2: return new Rectangle2D.Double(cx - r + 1, cy - r + 1, 2 * r - 2, 2 * r - 2);
            case 3: { Path2D.Double p = new Path2D.Double(); p.moveTo(cx, cy - r - 1); p.lineTo(cx + r + 1, cy); p.lineTo(cx, cy + r + 1); p.lineTo(cx - r - 1, cy); p.closePath(); return p; }
            default: { Area a = new Area(new Rectangle2D.Double(cx - r, cy - 2, 2 * r, 4)); a.add(new Area(new Rectangle2D.Double(cx - 2, cy - r, 4, 2 * r))); return a; }
        }
    }
    private Area tileShape(Tile t, double x, double y) {
        Area a = new Area(new Rectangle2D.Double(x, y, W, H));
        int rt = right(t), lf = left(t);
        if (rt >= 0) a.add(new Area(connector(rt, x + W, y + H / 2.0)));
        if (lf >= 0) a.subtract(new Area(connector(lf, x, y + H / 2.0)));
        return a;
    }

    @Override protected void body(Graphics2D g) {
        Object aa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int n = cur.size();
        // x positions: a fitting joint snaps shut; a wrong one leaves a visible gap
        double[] xs = new double[n];
        double total = n * W;
        for (int i = 0; i < n - 1; i++) total += fits(i) ? 0 : 7;
        double x = 160 - total / 2;
        for (int i = 0; i < n; i++) { xs[i] = x; x += W + (i < n - 1 && !fits(i) ? 7 : 0); }
        int y0 = 44;
        for (int i = 0; i < n; i++) {
            Tile t = cur.get(i);
            double y = y0 - (i == selected ? 5 : 0);
            Area shape = tileShape(t, xs[i], y);
            g.setColor(new Color(0, 0, 0, 90)); g.fill(AffineTransform.getTranslateInstance(2, 3).createTransformedShape(shape));
            g.setColor(t.tint); g.fill(shape);
            boolean joined = fits(i) || fits(i - 1);
            g.setStroke(new BasicStroke(i == cursor || i == selected ? 2f : 1f));
            g.setColor(i == selected ? new Color(0x60e0ff) : (i == cursor ? Fx.GOLD : (joined ? new Color(0x60ff90) : new Color(0xa898b8))));
            g.draw(shape);
            g.setStroke(new BasicStroke(1f));
            java.awt.image.BufferedImage ic = Assets.img(t.icon);
            int sc = ic.getWidth() <= 12 ? 2 : 1;
            g.drawImage(ic, (int) (xs[i] + W / 2.0 - ic.getWidth() * sc / 2.0), (int) (y + H / 2.0 - ic.getHeight() * sc / 2.0), ic.getWidth() * sc, ic.getHeight() * sc, null);
        }
        // glow on every joint that fits
        for (int i = 0; i < n - 1; i++) if (fits(i)) {
            g.setColor(new Color(96, 255, 144, 70 + (int) (50 * Math.sin(time * 5))));
            g.fillOval((int) (xs[i + 1] - 6), y0 + H / 2 - 6, 12, 12);
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, aa == null ? RenderingHints.VALUE_ANTIALIAS_DEFAULT : aa);
        // the piece under the cursor: what this memory is
        MemoryFragment f = cur.get(cursor).f;
        Fx.panel(g, 24, 88, 272, 50);
        Fx.text(g, f.title(), 32, 100, Fx.GOLD);
        Fx.text(g, f.timeHint(), 296 - Fx.width(g, f.timeHint()) - 8, 100, Fx.PINK);
        int y = 111;
        for (String l : Fx.wrap(g, f.text(), 256)) { if (y > 135) break; Fx.text(g, l, 32, y, new Color(0xe0d8ec)); y += 9; }
        if (!won()) Fx.textC(g, "Connected: " + joints() + " / " + (n - 1), 160, 151, new Color(0x8a7ea0));
    }
}
