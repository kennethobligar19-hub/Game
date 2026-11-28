package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.core.Text;
import tuktok.model.GameState;
import tuktok.model.Item;
import tuktok.model.MemoryFragment;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * The journal: four tabs (Goal, Clues, Memories, Items). Every tab is one scrollable document, so text can be as long
 * as it needs to be and never overlaps anything. Scroll with Up/Down (hold to repeat), PageUp/PageDown or the wheel.
 */
public class JournalScene extends Scene {
    private static final int TABS = 4;
    private static final int VX = 16, VY = 38, VW = 266, VH = 110, LH = 9, VISIBLE = VH / LH;

    private static final class Line {
        final String text; final Color color;
        Line(String text, Color color) { this.text = text; this.color = color; }
    }
    private static final Color TITLE = Fx.GOLD, BODY = new Color(0xe0d8ec), DIM = new Color(0x9a90b0), HINT = new Color(0x80c8ff);

    private final GameState state;
    private final String goal, hint;
    private final int[] scroll = new int[TABS];
    private int tab, lastCount;
    private double holdT, repT;

    public JournalScene(GameState state, String goal, String hint) { this.state = state; this.goal = goal; this.hint = hint; }
    @Override public boolean transparent() { return true; }

    // ---- state exposed for tests ------------------------------------------------------------------
    public int tab() { return tab; }
    public void showTab(int t) { tab = ((t % TABS) + TABS) % TABS; }
    public int scrollOf(int t) { return scroll[t]; }
    public int visibleLines() { return VISIBLE; }
    /** Number of text lines the current tab needs (measured with the given graphics). */
    public int lineCount(Graphics2D g) { return build(g).size(); }

    // ---- content ----------------------------------------------------------------------------------
    private List<Line> build(Graphics2D g) {
        List<Line> out = new ArrayList<>();
        double w = VW - 8;
        switch (tab) {
            case 0:
                out.add(new Line(Text.get("journal.goal"), TITLE));
                for (String l : Fx.wrap(g, goal, w)) out.add(new Line(l, BODY));
                out.add(new Line("", BODY));
                out.add(new Line(Text.get("journal.stuck"), TITLE));
                for (String l : Fx.wrap(g, hint, w)) out.add(new Line(l, HINT));
                break;
            case 1:
                if (state.clues().isEmpty()) out.add(new Line(Text.get("journal.no_clues"), DIM));
                for (String c : state.clues()) {
                    List<String> ls = Fx.wrap(g, tuktok.story.Clues.text(state, c), w - 8);
                    for (int i = 0; i < ls.size(); i++) out.add(new Line((i == 0 ? "- " : "  ") + ls.get(i), BODY));
                    out.add(new Line("", BODY));
                }
                break;
            case 2:
                if (state.fragments().isEmpty()) out.add(new Line(Text.get("journal.no_memories"), DIM));
                for (MemoryFragment f : state.fragments()) {
                    out.add(new Line(f.title(), TITLE));
                    if (state.has("reconstructed")) out.add(new Line(f.timeHint(), Fx.PINK));   // the order is the puzzle: only shown once it is solved
                    for (String l : Fx.wrap(g, f.text(), w)) out.add(new Line(l, BODY));
                    out.add(new Line("", BODY));
                }
                break;
            default:
                if (state.items().isEmpty()) out.add(new Line(Text.get("journal.no_items"), DIM));
                for (Item it : state.items()) {
                    out.add(new Line(it.name(), TITLE));
                    for (String l : Fx.wrap(g, it.desc(), w)) out.add(new Line(l, BODY));
                    out.add(new Line("", BODY));
                }
        }
        return out;
    }
    private int maxScroll() { return Math.max(0, lastCount - VISIBLE); }
    private void scrollBy(int d) { scroll[tab] = Math.max(0, Math.min(maxScroll(), scroll[tab] + d)); }

    // ---- input ------------------------------------------------------------------------------------
    @Override public void update(double dt, Input in) {
        lastCount = build(Fx.measure()).size();            // measured here so scrolling never depends on the last paint
        if (in.tapBack() || in.tapJournal()) { game.pop(); return; }
        if (in.tapLeft()) showTab(tab - 1);
        if (in.tapRight()) showTab(tab + 1);
        int d = 0;
        if (in.tapUp()) d--;
        if (in.tapDown()) d++;
        d += in.wheel() * 3;
        if (in.tapped(KeyEvent.VK_PAGE_UP)) d -= VISIBLE - 1;
        if (in.tapped(KeyEvent.VK_PAGE_DOWN)) d += VISIBLE - 1;
        if (in.tapped(KeyEvent.VK_HOME)) d -= 9999;
        if (in.tapped(KeyEvent.VK_END)) d += 9999;
        if (in.up() || in.down()) {                       // holding a direction scrolls continuously after a short delay
            holdT += dt;
            if (holdT > 0.35) { repT += dt; while (repT > 0.05) { d += in.up() ? -1 : 1; repT -= 0.05; } }
        } else { holdT = 0; repT = 0; }
        if (d != 0) scrollBy(d);
    }

    // ---- drawing ----------------------------------------------------------------------------------
    @Override public void render(Graphics2D g, int w, int h) {
        g.setColor(new Color(0, 0, 0, 180)); g.fillRect(0, 0, w, h);
        Fx.panel(g, 10, 8, 300, 164);
        for (int i = 0; i < TABS; i++) {
            int x = 22 + i * 66;
            String name = Text.get("journal.tab." + i);
            Fx.text(g, name, x, 22, i == tab ? Fx.GOLD : new Color(0x8a7ea0));
            if (i == tab) { g.setColor(Fx.GOLD); g.fillRect(x, 25, (int) Fx.width(g, name), 1); }
        }
        g.setColor(new Color(0x6a5a7a)); g.drawLine(16, 28, 304, 28);

        List<Line> lines = build(g);
        lastCount = lines.size();
        scroll[tab] = Math.max(0, Math.min(maxScroll(), scroll[tab]));
        Shape oldClip = g.getClip();
        g.setClip(new Rectangle(VX - 2, VY - 8, VW + 4, VH));
        for (int i = 0; i < VISIBLE; i++) {
            int idx = scroll[tab] + i;
            if (idx >= lines.size()) break;
            Line l = lines.get(idx);
            if (!l.text.isEmpty()) Fx.text(g, l.text, VX, VY + i * LH, l.color);
        }
        g.setClip(oldClip);

        // scrollbar (only when the text is longer than the window)
        if (lastCount > VISIBLE) {
            int tx = VX + VW + 4, ty = VY - 7, th = VH - 4;
            g.setColor(new Color(0x2a2036)); g.fillRect(tx, ty, 4, th);
            int thumb = Math.max(10, th * VISIBLE / lastCount);
            int pos = ty + (th - thumb) * scroll[tab] / Math.max(1, maxScroll());
            g.setColor(Fx.GOLD); g.fillRect(tx, pos, 4, thumb);
            if (scroll[tab] > 0) g.fillPolygon(new int[]{tx - 1, tx + 5, tx + 2}, new int[]{ty - 2, ty - 2, ty - 6}, 3);
            if (scroll[tab] < maxScroll()) g.fillPolygon(new int[]{tx - 1, tx + 5, tx + 2}, new int[]{ty + th + 2, ty + th + 2, ty + th + 6}, 3);
        }
        Fx.textC(g, lastCount > VISIBLE ? Text.get("journal.keys_scroll") : Text.get("journal.keys"), 160, 166, new Color(0x8a7ea0));
    }
}
