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
 * The memory fragments as jigsaw pieces in a row. Every piece has the same tab and notch, so the shapes give nothing
 * away: the order has to be worked out from what each memory says and from Mama's page in the Clues tab. Nothing
 * glows until the whole chain is right, then every joint snaps shut. Swap two pieces at a time.
 * The true order comes from MergeSort; BinarySearch finds where each piece belongs.
 * After many swaps an assist marks the pieces that are already in their place.
 */
public class JigsawPuzzle extends Puzzle {
    private static final class Tile implements Comparable<Tile> {
        final MemoryFragment f; final String icon; final Color tint;
        Tile(MemoryFragment f, String icon, Color tint) { this.f = f; this.icon = icon; this.tint = tint; }
        @Override public int compareTo(Tile o) { return f.compareTo(o.f); }
    }
    private static final String[] ICONS = {"i_jacket", "i_photo2", "i_tape2", "i_doc1", "i_toy", "door"};   // by fragment id 1..6
    private static final Color[] TINTS = {new Color(0x4a3a5a), new Color(0x5a3a3a), new Color(0x3a4a5a), new Color(0x3a5a4a), new Color(0x5a4a3a), new Color(0x4a3a4a)};
    private static final int W = 38, H = 40, TAB = 5, GAP = 7;
    /** Swaps before the assist starts marking pieces that are already in the right place. */
    public static final int ASSIST_AFTER = 15;

    private final List<Tile> cur = new ArrayList<>();
    private final List<Tile> sorted;
    private int cursor, selected = -1, swaps;

    public JigsawPuzzle(List<MemoryFragment> frags) { this(frags, 7L); }
    public JigsawPuzzle(List<MemoryFragment> frags, long seed) {
        super(tuktok.core.Text.get("puz.jigsaw.title"), tuktok.core.Text.get("puz.jigsaw.help"));
        List<Tile> tiles = new ArrayList<>();
        for (MemoryFragment f : frags) tiles.add(new Tile(f, ICONS[(f.id() - 1) % ICONS.length], TINTS[(f.id() - 1) % TINTS.length]));
        sorted = MergeSort.sort(tiles);
        cur.addAll(tiles);
        Random r = new Random(seed);
        do { Collections.shuffle(cur, r); } while (joints() == cur.size() - 1 || joints() > 1);
    }

    /** Is the piece at position i where it belongs in the true order? */
    private boolean inPlace(int i) { return BinarySearch.indexOf(sorted, cur.get(i)) == i; }
    /** Neighbouring pairs that are in the true order. Never shown to the player; used for the starting scramble. */
    private int joints() {
        int n = 0;
        for (int i = 0; i < cur.size() - 1; i++) {
            int a = BinarySearch.indexOf(sorted, cur.get(i)), b = BinarySearch.indexOf(sorted, cur.get(i + 1));
            if (b == a + 1) n++;
        }
        return n;
    }
    private boolean allInPlace() { for (int i = 0; i < cur.size(); i++) if (!inPlace(i)) return false; return true; }
    private boolean assist() { return swaps >= ASSIST_AFTER; }

    @Override protected void step(double dt, Input in) {
        int n = cur.size();
        if (in.tapLeft()) cursor = (cursor + n - 1) % n;
        if (in.tapRight()) cursor = (cursor + 1) % n;
        if (in.tapAct()) {
            if (selected < 0) selected = cursor;
            else {
                if (selected != cursor) { Collections.swap(cur, selected, cursor); swaps++; }
                selected = -1;
                if (audio != null) audio.tick();
                if (allInPlace()) win();
            }
        }
    }

    // ---- drawing ----------------------------------------------------------------------------------
    /** Every piece: a tab on the right edge (except the last) and a notch on the left (except the first). */
    private Area tileShape(int i, double x, double y) {
        Area a = new Area(new Rectangle2D.Double(x, y, W, H));
        double r = TAB;
        if (i < cur.size() - 1) a.add(new Area(new Ellipse2D.Double(x + W - r, y + H / 2.0 - r, 2 * r, 2 * r)));
        if (i > 0) a.subtract(new Area(new Ellipse2D.Double(x - r, y + H / 2.0 - r, 2 * r, 2 * r)));
        return a;
    }

    @Override protected void body(Graphics2D g) {
        Object aa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int n = cur.size();
        boolean done = won();
        // pieces sit apart while unsolved; when the whole order is right they snap together
        int gap = done ? 0 : GAP;
        double total = n * W + (n - 1) * gap;
        int y0 = 44;
        for (int i = 0; i < n; i++) {
            Tile t = cur.get(i);
            double x = 160 - total / 2 + i * (W + gap);
            double y = y0 - (i == selected ? 5 : 0);
            Area shape = tileShape(i, x, y);
            g.setColor(new Color(0, 0, 0, 90)); g.fill(AffineTransform.getTranslateInstance(2, 3).createTransformedShape(shape));
            g.setColor(t.tint); g.fill(shape);
            g.setStroke(new BasicStroke(i == cursor || i == selected ? 2f : 1f));
            Color edge = new Color(0xa898b8);
            if (done) edge = new Color(0x60ff90);
            else if (i == selected) edge = new Color(0x60e0ff);
            else if (i == cursor) edge = Fx.GOLD;
            g.setColor(edge);
            g.draw(shape);
            g.setStroke(new BasicStroke(1f));
            java.awt.image.BufferedImage ic = Assets.img(t.icon);
            int sc = ic.getWidth() <= 12 ? 2 : 1;
            g.drawImage(ic, (int) (x + W / 2.0 - ic.getWidth() * sc / 2.0), (int) (y + H / 2.0 - ic.getHeight() * sc / 2.0), ic.getWidth() * sc, ic.getHeight() * sc, null);
            if (!done && assist() && inPlace(i)) { g.setColor(new Color(0x60ff90)); g.fillRect((int) x + W - 8, (int) y + 3, 4, 4); }
        }
        if (done) {                                                   // the finished chain glows at every joint
            for (int i = 1; i < n; i++) {
                double x = 160 - total / 2 + i * W;
                g.setColor(new Color(96, 255, 144, 70 + (int) (50 * Math.sin(time * 5))));
                g.fillOval((int) (x - 6), y0 + H / 2 - 6, 12, 12);
            }
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, aa == null ? RenderingHints.VALUE_ANTIALIAS_DEFAULT : aa);
        // the piece under the cursor: what this memory is (no time label: the order has to be worked out)
        MemoryFragment f = cur.get(cursor).f;
        Fx.panel(g, 24, 88, 272, 50);
        Fx.text(g, f.title(), 32, 100, Fx.GOLD);
        String pos = (cursor + 1) + " / " + n;
        Fx.text(g, pos, 296 - Fx.width(g, pos) - 8, 100, new Color(0x8a7ea0));
        int y = 111;
        for (String l : Fx.wrap(g, f.text(), 256)) { if (y > 135) break; Fx.text(g, l, 32, y, new Color(0xe0d8ec)); y += 9; }
        if (!done) {
            String note = assist() ? tuktok.core.Text.get("puz.jigsaw.assist") : tuktok.core.Text.get("puz.jigsaw.first_last");
            Fx.textC(g, note, 160, 151, new Color(0x8a7ea0));
        }
    }
}
