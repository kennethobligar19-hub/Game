package game.ui.hud;

import game.ui.Screen;
import game.ui.fx.Pal;
import game.ui.fx.Fx;
import game.ui.Input;

import game.Sound;
import game.story.Objectives;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * The notebook: a card drawn over the play area with the objectives. In the Past it has one bookmark per room (a tick on it once
 * the room is done). A page lists the steps done (ticked), the current step in a box, and the hints for it.
 * The header says how many steps are done ("2/5") or COMPLETE; done steps are ticked and crossed out; the room's clue has its own CLUE section.
 * Text is wrapped to the card and scrolls inside it. COMPOSITION: it HAS the Objectives it shows (it only reads them);
 * InventoryPanel HAS a NotebookPanel and passes it the clicks and keys.
 */
final class NotebookPanel {
    private static final int X = InventoryPanel.X;
    private static final int NW = 200, NH = 110, NX = (X - NW) / 2, NY = (Screen.VIEW_H - NH) / 2;   // the card
    private static final int BODY_X = NX + 8, BODY_Y = NY + 21, BODY_W = NW - 22, BODY_H = NH - 21 - 14, LINE = 10, BAR_X = NX + NW - 10, TAB_W = 36;
    private static final int OBJ = 0, HEAD = 1, ASK = 2, MORE = 3, DONE = 4, DONE_MORE = 5, ASK_X = 9, OBJ_X = 15;   // line kinds: ASK starts a question (gets a marker), MORE continues it; DONE is a ticked step
    /** The box of a room with every step done. */
    static final String ROOM_DONE = "All done here.";
    private static final Color TICK = InventoryPanel.INK;          // ticks in dark ink, so "done" is plain to see on the parchment

    /** One line of the page: its text, its y offset, and what it is (the objective, the small heading, a question). */
    private static final class Row {
        final String text; final int y, kind;
        Row(String text, int y, int kind) { this.text = text; this.y = y; this.kind = kind; }
    }

    private final Objectives book;
    private boolean open;
    private String selected, here;                 // the room id of the bookmark that is open, and of the room the MC stands in (the book opens there)
    private double scroll, scrollMax;
    private int bodyH, boxY, boxH;                 // the height of the page, and where the objective box starts and how tall it is (set by layout)

    NotebookPanel(Objectives book) { this.book = book; }

    boolean isOpen() { return open; }
    void close() { if (open) Sound.play("page_flip"); open = false; }
    /** The room the MC is in now: opening the notebook turns to that room's bookmark. */
    void setHere(String roomId) { here = roomId; }
    void toggle() { open = !open; scroll = 0; selected = here; Sound.play("page_flip"); }

    // ------------------------------------------------------------------ input
    /** Turns `step` bookmarks forward (1) or back (-1), round the ends: the Left / Right keys and Tab. */
    void flipPage(int step) {
        List<Objectives.Objective> p = book.pages();
        if (book.tabbed() && p.size() > 1) setPage(p.get(Math.floorMod(index(p) + step, p.size())).id);
    }

    /** While the notes are open the wheel and the arrows scroll them, and Left / Right turn the bookmarks. */
    void update(Input in) {
        if (in.wheel() != 0) scrollBy(in.wheel() * 12);
        if (in.up()) scrollBy(-2); if (in.down()) scrollBy(2);
        if (in.tapLeft()) flipPage(-1); if (in.tapRight()) flipPage(1);
    }

    /** A click while the book is open: a bookmark, or the scroll bar (jump there). */
    void click(Point m) {
        if (!open) return;
        if (book.tabbed() && clickTab(m)) return;
        if (m.x >= BAR_X - 3 && m.x < BAR_X + 6 && m.y >= BODY_Y && m.y < BODY_Y + BODY_H)
            scroll = Fx.clamp((m.y - BODY_Y) / (double) BODY_H * scrollMax, 0, scrollMax);
    }

    private boolean clickTab(Point m) {
        List<Objectives.Objective> p = book.pages();
        for (int i = 0; i < p.size(); i++) if (tabRect(i).contains(m)) { setPage(p.get(i).id); return true; }
        return false;
    }

    private void setPage(String roomId) { if (!roomId.equals(selected)) { selected = roomId; scroll = 0; Sound.play("page_flip"); } }
    private void scrollBy(double d) { scroll = Fx.clamp(scroll + d, 0, scrollMax); }

    /** The open bookmark's place in the list (the room the MC is in if it has one, else the first). */
    private int index(List<Objectives.Objective> pages) {
        for (int i = 0; i < pages.size(); i++) if (pages.get(i).id.equals(selected)) return i;
        return 0;
    }

    /** The room bookmarks sit side by side on top of the card (up to 5 fit; none in the Present and the endgame). */
    private static Rectangle tabRect(int i) { return new Rectangle(NX + 8 + i * (TAB_W + 1), NY - 11, TAB_W, 11); }

    // ------------------------------------------------------------------ drawing
    /**
     * The page: the steps already done (ticked, faint), then the current step in a highlighted box ("Nothing left here." once
     * every step is done), then a "HINTS" rule and one marked line per hint. Steps after the current one are never shown.
     */
    private List<Row> layout(Graphics2D g, Objectives.Objective o) {
        List<Row> rows = new ArrayList<>();
        int off = 0;
        boxY = 0; boxH = 0;
        if (o != null) {
            for (Objectives.Step s : book.done(o.id)) {
                boolean first = true;
                for (String l : Fx.wrap(g, s.text, BODY_W - ASK_X)) { rows.add(new Row(l, off, first ? DONE : DONE_MORE)); first = false; off += LINE; }
            }
            if (off > 0) off += 4;
            boxY = off;
            Objectives.Step now = book.current(o.id);
            off += 3;
            for (String l : Fx.wrap(g, now == null ? ROOM_DONE : now.text, BODY_W - OBJ_X - 4)) { rows.add(new Row(l, off, OBJ)); off += LINE; }
            boxH = off + 2 - boxY;
            off = boxY + boxH + 8;
            String clue = book.clue(o.id), old = book.oldClue(o.id);
            if (clue != null) off = section(g, rows, off, "CLUE", List.of(clue), ASK, MORE);          // where to go next (from an item found here)
            else if (old != null) off = section(g, rows, off, "CLUE", List.of(old), DONE, DONE_MORE);   // what it pointed to is done: crossed out
            if (now != null) off = section(g, rows, off, "HINTS", book.hints(o.id), ASK, MORE);
        }
        bodyH = Math.max(0, off - 4);
        return rows;
    }

    /** A small heading with a rule, then one marked line per entry (wrapped). Returns the y after it. Nothing when empty. */
    private static int section(Graphics2D g, List<Row> rows, int off, String head, List<String> lines, int firstKind, int moreKind) {
        if (lines.isEmpty()) return off;
        rows.add(new Row(head, off, HEAD)); off += LINE + 3;
        for (String q : lines) {
            boolean first = true;
            for (String l : Fx.wrap(g, q, BODY_W - ASK_X)) { rows.add(new Row(l, off, first ? firstKind : moreKind)); first = false; off += LINE; }
            off += 2;
        }
        return off;
    }

    /** The key hints at the foot of the card: only what can be done on this page. */
    private String footer(boolean severalRooms) {
        boolean rooms = book.tabbed() && severalRooms;
        return rooms && scrollMax > 0 ? "Arrows: scroll/room  Q: close" : rooms ? "Left/Right: room  Q: close" : scrollMax > 0 ? "Up/Down: scroll  Q: close" : "Q: close";
    }

    /** One bookmark: the open page's is the colour of the card, the others are darker. */
    private void drawTab(Graphics2D g, int i, String label, boolean isOpen) {
        Rectangle r = tabRect(i);
        g.setColor(InventoryPanel.PARCH_LO); g.fillRect(r.x, r.y, r.width, r.height + 2);
        g.setColor(isOpen ? InventoryPanel.PARCH : InventoryPanel.PARCH_LO.darker()); g.fillRect(r.x + 1, r.y + 1, r.width - 2, r.height + 1);
        Fx.plain(g, label, r.x + 3, r.y + 8, isOpen ? InventoryPanel.INK : InventoryPanel.PARCH);
    }

    /** A bold drawn tick (6x5 px, 2 px thick) with its bottom left at (x, y): a step or a room that is done. */
    static void tick(Graphics2D g, int x, int y, Color c) {
        g.setColor(c);
        g.fillRect(x, y - 2, 2, 1); g.fillRect(x + 1, y - 1, 2, 1);
        g.fillRect(x + 2, y - 2, 2, 1); g.fillRect(x + 3, y - 3, 2, 1); g.fillRect(x + 4, y - 4, 2, 1);
    }

    /** The notebook, drawn over the play area while the book is open. */
    void render(Graphics2D g) {
        List<Objectives.Objective> pages = book.pages();
        Objectives.Objective current = pages.isEmpty() ? null : pages.get(index(pages));
        g.setColor(new Color(0, 0, 0, 150)); g.fillRect(0, 0, X, Screen.VIEW_H);
        g.setColor(InventoryPanel.PARCH_LO); g.fillRect(NX, NY, NW, NH);
        g.setColor(InventoryPanel.PARCH); g.fillRect(NX + 2, NY + 2, NW - 4, NH - 4);
        g.setFont(Fx.SMALL);
        if (book.tabbed()) for (int i = 0; i < pages.size(); i++) {
            drawTab(g, i, pages.get(i).tab, pages.get(i) == current);
            if (book.finished(pages.get(i).id)) { Rectangle r = tabRect(i); tick(g, r.x + r.width - 8, r.y - 1, Pal.LIGHT); }   // the room is done: a tick over its bookmark
        }
        Fx.plain(g, book.tabbed() && current != null ? current.room : "Objective", NX + 8, NY + 14, InventoryPanel.INK);
        if (current != null && current.counted()) drawProgress(g, current);
        g.setColor(InventoryPanel.PARCH_LO); g.fillRect(NX + 8, NY + 18, NW - 16, 1);

        List<Row> rows = layout(g, current);
        scrollMax = Math.max(0, bodyH - BODY_H + 3);
        scroll = Fx.clamp(scroll, 0, scrollMax);
        drawRows(g, rows, current != null && book.finished(current.id));
        drawScrollBar(g);
        Fx.plain(g, footer(pages.size() > 1), NX + 8, NY + NH - 5, InventoryPanel.PARCH_LO);
    }

    /** Top right of the page: how many steps are done ("2/5"), or a ticked "COMPLETE" once every step is. */
    private void drawProgress(Graphics2D g, Objectives.Objective o) {
        boolean done = book.finished(o.id);
        String s = done ? "COMPLETE" : book.done(o.id).size() + "/" + o.steps().size();
        int x = NX + NW - 10 - (int) Math.ceil(Fx.width(g, s));
        Fx.plain(g, s, x, NY + 14, done ? InventoryPanel.INK : InventoryPanel.PARCH_LO);
        if (done) tick(g, x - 8, NY + 13, TICK);
    }

    /** The objective box and the lines, clipped so nothing is ever drawn outside the text area. */
    private void drawRows(Graphics2D g, List<Row> rows, boolean finished) {
        Color ink = InventoryPanel.INK, low = InventoryPanel.PARCH_LO;
        Shape old = g.getClip();
        g.clipRect(BODY_X, BODY_Y, BODY_W + 2, BODY_H);
        int top = BODY_Y - (int) scroll;
        if (rows.isEmpty()) Fx.plain(g, "Nothing to do yet.", BODY_X, BODY_Y + 9, low);
        else {
            g.setColor(InventoryPanel.PARCH_HI); g.fillRect(BODY_X, top + boxY, BODY_W, boxH);               // the objective box
            g.setColor(low); g.fillRect(BODY_X, top + boxY, 2, boxH);
            if (finished) tick(g, BODY_X + 5, top + boxY + 10, TICK);                                     // done: a tick, not the diamond
            else ObjectiveBanner.diamond(g, BODY_X + 8, top + boxY + 7, 3, InventoryPanel.ACCENT);
        }
        for (Row r : rows) {
            int by = top + 8 + r.y;
            if (r.kind == OBJ) {
                Fx.plain(g, r.text, BODY_X + OBJ_X, by, ink);
            } else if (r.kind == HEAD) {
                Fx.plain(g, r.text, BODY_X, by, low);
                g.setColor(low); g.fillRect(BODY_X + (int) Fx.width(g, r.text) + 4, by - 3, BODY_W - (int) Fx.width(g, r.text) - 4, 1);
            } else if (r.kind == DONE || r.kind == DONE_MORE) {
                if (r.kind == DONE) tick(g, BODY_X + 1, by - 1, TICK);
                Fx.plain(g, r.text, BODY_X + ASK_X, by, low);
                g.setColor(low); g.fillRect(BODY_X + ASK_X, by - 3, (int) Fx.width(g, r.text), 1);   // crossed out: done
            } else {
                if (r.kind == ASK) ObjectiveBanner.diamond(g, BODY_X + 3, by - 3, 2, low);
                Fx.plain(g, r.text, BODY_X + ASK_X, by, ink);
            }
        }
        g.setClip(old);
    }

    private void drawScrollBar(Graphics2D g) {
        if (scrollMax <= 0) return;
        g.setColor(InventoryPanel.PARCH_LO); g.fillRect(BAR_X, BODY_Y, 3, BODY_H);
        g.setColor(InventoryPanel.PARCH); g.fillRect(BAR_X + 1, BODY_Y + 1, 1, BODY_H - 2);
        int th = Math.max(8, (int) (BODY_H * (double) BODY_H / (BODY_H + scrollMax)));
        int ty = BODY_Y + (int) ((BODY_H - th) * (scroll / scrollMax));
        g.setColor(InventoryPanel.INK); g.fillRect(BAR_X, ty, 3, th);
    }
}
