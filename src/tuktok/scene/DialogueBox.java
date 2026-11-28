package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Settings;
import tuktok.ds.CircularQueue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Typewriter dialogue UI backed by a FIFO queue of lines. A line may carry a callback that fires when dismissed.
 * Text that does not fit in three lines is split into pages, so nothing ever spills out of the box.
 */
public class DialogueBox {
    private static final int PAGE_LINES = 3;
    private static final double WRAP_W = 288;

    private static final class Line {
        final String who, text; final Runnable after;
        Line(String who, String text, Runnable after) { this.who = who; this.text = text; this.after = after; }
    }
    private static Graphics2D scratch() { return Fx.measure(); }

    private final CircularQueue<Line> queue = new CircularQueue<>();
    private Line cur;
    private List<List<String>> pages = new ArrayList<>();
    private int page;
    private double shown, blink;

    public boolean active() { return cur != null; }
    /** Pages needed by the line currently on screen (0 when idle). */
    public int pageCount() { return pages.size(); }
    public int longestPage() { int m = 0; for (List<String> p : pages) m = Math.max(m, p.size()); return m; }

    /** Each raw line is "Speaker|text" or plain narration. */
    public void add(Runnable done, String... raw) {
        for (int i = 0; i < raw.length; i++) {
            int p = raw[i].indexOf('|');
            queue.enqueue(new Line(p < 0 ? null : raw[i].substring(0, p), p < 0 ? raw[i] : raw[i].substring(p + 1), i == raw.length - 1 ? done : null));
        }
        if (cur == null) next();
    }
    private void next() {
        cur = queue.isEmpty() ? null : queue.dequeue();
        shown = 0; page = 0; pages = new ArrayList<>();
        if (cur == null) return;
        List<String> lines = Fx.wrap(scratch(), cur.text, WRAP_W);
        for (int i = 0; i < lines.size(); i += PAGE_LINES) pages.add(new ArrayList<>(lines.subList(i, Math.min(lines.size(), i + PAGE_LINES))));
    }
    private int pageChars() { int n = 0; for (String l : pages.get(page)) n += l.length() + 1; return n; }

    public void update(double dt, Input in) {
        if (cur == null) return;
        shown += dt * Settings.textCps(50); blink += dt;
        if (in.tapAct()) {
            if (shown < pageChars()) shown = pageChars();
            else if (page < pages.size() - 1) { page++; shown = 0; }
            else { Line done = cur; next(); if (done.after != null) done.after.run(); }
        }
    }

    public void render(Graphics2D g) {
        if (cur == null) return;
        Fx.panel(g, 8, 124, 304, 50);
        boolean narr = cur.who == null;
        if (!narr) {
            int w = (int) Fx.width(g, cur.who) + 12;
            Fx.panel(g, 14, 114, w, 14);
            Fx.text(g, cur.who, 20, 124, Fx.GOLD);
        }
        int left = (int) shown, y = 138;
        for (String l : pages.get(page)) {
            if (left <= 0) break;
            Fx.text(g, l.substring(0, Math.min(l.length(), left)), 16, y, narr ? new Color(0xc8c0d8) : Color.WHITE);
            left -= l.length() + 1; y += 10;
        }
        if (shown >= pageChars() && (int) (blink * 2) % 2 == 0) {
            boolean more = page < pages.size() - 1;
            Fx.text(g, more ? "E  >>" : "E", more ? 284 : 298, 170, Fx.GOLD);
        }
    }
}
