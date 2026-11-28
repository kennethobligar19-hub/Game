package tuktok.puzzle;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.ds.BinarySearch;
import tuktok.ds.MergeSort;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Put pieces in the right order by swapping two at a time. The correct order is computed with MergeSort
 * and, once the player struggles (or always, if requested), BinarySearch marks pieces already in place.
 */
public class ArrangePuzzle extends Puzzle {
    public static final class Piece implements Comparable<Piece> {
        final String label, detail; final BufferedImage icon; final int order;
        public Piece(String label, String detail, BufferedImage icon, int order) { this.label = label; this.detail = detail; this.icon = icon; this.order = order; }
        @Override public int compareTo(Piece o) { return Integer.compare(order, o.order); }
    }

    private final List<Piece> cur;
    private final List<Piece> sorted;
    private final boolean alwaysAssist;
    private int cursor, selected = -1, swaps;

    public ArrangePuzzle(String title, String help, List<Piece> pieces, boolean alwaysAssist) { this(title, help, pieces, alwaysAssist, 0L); }
    /** The seed varies the starting scramble from game to game. */
    public ArrangePuzzle(String title, String help, List<Piece> pieces, boolean alwaysAssist, long seed) {
        super(title, help);
        this.sorted = MergeSort.sort(pieces);
        this.alwaysAssist = alwaysAssist;
        this.cur = new ArrayList<>(pieces);
        Random r = new Random(title.hashCode() * 31L + seed);
        do { Collections.shuffle(cur, r); } while (inOrder());
    }

    private boolean inOrder() { for (int i = 0; i < cur.size(); i++) if (cur.get(i) != sorted.get(i)) return false; return true; }
    private int cols() { return cur.size() <= 4 ? cur.size() : 3; }
    private boolean assist() { return alwaysAssist || swaps >= 8; }

    @Override protected void step(double dt, Input in) {
        int n = cur.size(), c = cols();
        if (in.tapLeft()) cursor = (cursor + n - 1) % n;
        if (in.tapRight()) cursor = (cursor + 1) % n;
        if (in.tapUp() && cursor - c >= 0) cursor -= c;
        if (in.tapDown() && cursor + c < n) cursor += c;
        if (in.tapAct()) {
            if (selected < 0) selected = cursor;
            else {
                if (selected != cursor) { Collections.swap(cur, selected, cursor); swaps++; }
                selected = -1;
                if (audio != null) audio.tick();
                if (inOrder()) win();
            }
        }
    }

    @Override protected void body(Graphics2D g) {
        int n = cur.size(), cols = cols(), rows = (n + cols - 1) / cols, gap = 4;
        int cw = Math.min(88, (284 - (cols - 1) * gap) / cols), ch = rows == 1 ? 84 : 48;
        int x0 = 160 - (cols * cw + (cols - 1) * gap) / 2, y0 = rows == 1 ? 44 : 36;
        for (int i = 0; i < n; i++) {
            Piece p = cur.get(i);
            int cx = x0 + (i % cols) * (cw + gap), cy = y0 + (i / cols) * (ch + gap);
            boolean good = assist() && BinarySearch.indexOf(sorted, p) == i;
            g.setColor(good ? new Color(0x23382c) : new Color(0x2a2036)); g.fillRect(cx, cy, cw, ch);
            g.setColor(i == selected ? new Color(0x60e0ff) : (i == cursor ? Fx.GOLD : new Color(0x6a5a7a)));
            g.drawRect(cx, cy, cw - 1, ch - 1);
            if (i == selected || i == cursor) g.drawRect(cx + 1, cy + 1, cw - 3, ch - 3);
            int ty = cy + 10;
            if (p.icon != null) {
                int reserve = p.label.isEmpty() && p.detail == null ? 10 : 30;
                int sc = Math.max(1, Math.min((cw - 8) / p.icon.getWidth(), (ch - reserve) / p.icon.getHeight()));
                int iw = p.icon.getWidth() * sc, ih = p.icon.getHeight() * sc;
                g.drawImage(p.icon, cx + (cw - iw) / 2, cy + 4, iw, ih, null);
                ty = cy + 4 + ih + 9;
            }
            int maxLines = (cy + ch - 3 - ty) / 9 + 1;
            for (String line : Fx.wrap(g, p.label, cw - 8)) { if (maxLines-- <= 0) break; Fx.text(g, line, cx + 4, ty, Fx.GOLD); ty += 9; }
            if (p.detail != null) for (String line : Fx.wrap(g, p.detail, cw - 8)) { if (maxLines-- <= 0) break; Fx.text(g, line, cx + 4, ty, new Color(0xb8aed0)); ty += 9; }
            if (good) { g.setColor(new Color(0x60ff90)); g.fillRect(cx + cw - 7, cy + 3, 4, 4); }
        }
        if (assist() && !won()) Fx.textC(g, tuktok.core.Text.get("puz.arrange.assist"), 160, 140, new Color(0x80c898));
        else if (!won()) Fx.textC(g, tuktok.core.Text.get("puz.arrange.swaps", swaps), 160, 140, new Color(0x8a7ea0));
    }
}
