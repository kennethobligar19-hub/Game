package game.ui;

import game.ui.Fx;
import game.ui.Input;
import game.puzzle.Inventory;
import game.puzzle.Item;

import java.awt.*;

/**
 * The inventory tab down the right-hand side: a notes book on top, then slots for the items the player carries.
 * Click a slot (or press 1-5) to select that item; click it again to put it away. The selected slot turns white and its
 * name is shown at the top of the screen. Selecting does nothing by itself: the item is used only when the player then
 * presses E on something it is for.
 * DRAGGING: while a screen that takes drops is open (the bathroom mirror), a slot can also be dragged out of the bag with the mouse:
 * the item follows the mouse and, when let go, is handed to the screen (take it with takeDrop). A plain click still selects as before.
 */
public final class InventoryPanel {
    public static final int WIDTH = Screen.PANEL_W;
    static final int X = Screen.VIEW_W, SLOT = 26, SLOT_X = X + 3, TOP = 28, STEP = 30;
    private static final Color BG = Pal.c(0x0c0a12), PARCH = Pal.c(0xd9c9a3), PARCH_HI = Pal.c(0xefe3c4),
            PARCH_LO = Pal.c(0x8a7a58), INK = Pal.c(0x2a1e24);
    private boolean notesOpen;
    private int pressIdx = -1;                         // the slot the mouse went down on (index in the bag), or -1
    private double pressX, pressY;
    private boolean dragging;                          // the item of pressIdx is being dragged out of the bag
    private Item dropped; private int dropX, dropY;    // a drag that was let go this frame (screen coordinates)
    private double notesScroll, notesMax;      // pixels scrolled, and the most it can scroll (set while drawing)
    private static final int NW = 200, NH = 110, NX = (X - NW) / 2, NY = (Screen.VIEW_H - NH) / 2;   // the notes card
    private static final int BODY_X = NX + 8, BODY_Y = NY + 21, BODY_W = NW - 22, BODY_H = NH - 21 - 14, LINE = 10, BAR_X = NX + NW - 10;

    public boolean notesOpen() { return notesOpen; }
    public void closeNotes() { notesOpen = false; }
    private void scrollNotes(double d) { notesScroll = Fx.clamp(notesScroll + d, 0, notesMax); }

    /** The middle of visible slot i (0 - 4), in screen coordinates: where a fragment flies to. */
    public static Point slotCenter(int i) { Rectangle r = slotRect(Math.max(0, Math.min(Inventory.VISIBLE - 1, i))); return new Point(r.x + r.width / 2, r.y + r.height / 2); }
    private static Rectangle upRect() { return new Rectangle(X + 6, 21, 20, 7); }
    private static Rectangle downRect() { return new Rectangle(X + 6, TOP + Inventory.VISIBLE * STEP - 2, 20, 8); }
    private static Rectangle slotRect(int i) { return new Rectangle(SLOT_X, TOP + i * STEP, SLOT, SLOT); }
    private static Rectangle bookRect() { return new Rectangle(X + 5, 3, 22, 19); }

    /** Handles clicks, number keys and the wheel for this frame. */
    public void update(Input in, Inventory inv) { update(in, inv, true, false); }

    /** The item being dragged out of the bag right now, or null. */
    public Item dragItem(Inventory inv) { return dragging && pressIdx >= 0 && pressIdx < inv.items().size() ? inv.items().get(pressIdx) : null; }
    /** The item that was let go this frame (once), with the mouse position in screen coordinates in `at`; null when nothing was dropped. */
    public Item takeDrop(java.awt.Point at) { Item d = dropped; dropped = null; if (d != null && at != null) at.setLocation(dropX, dropY); return d; }

    /** `numberKeys` is false while a screen (the safe's keypad) needs the number keys for itself. `drops` is true while a screen takes dragged things. */
    public void update(Input in, Inventory inv, boolean numberKeys, boolean drops) {
        int s = numberKeys ? in.tappedSlot() : -1;
        if (s >= 0) inv.select(inv.scroll() + s);
        if (in.clicked()) {
            Point m = new Point((int) in.mx(), (int) in.my());
            if (bookRect().contains(m)) { notesOpen = !notesOpen; notesScroll = 0; }
            else if (notesOpen && m.x >= BAR_X - 3 && m.x < BAR_X + 6 && m.y >= BODY_Y && m.y < BODY_Y + BODY_H)   // click on the scroll bar: jump there
                notesScroll = Fx.clamp((m.y - BODY_Y) / (double) BODY_H * notesMax, 0, notesMax);
            for (int i = 0; i < Inventory.VISIBLE; i++) if (slotRect(i).contains(m) && inv.scroll() + i < inv.items().size()) {
                pressIdx = inv.scroll() + i; pressX = m.x; pressY = m.y; dragging = false;      // selected on release if it was a click, dropped if it was a drag
            }
            if (upRect().contains(m)) inv.scrollBy(-1); else if (downRect().contains(m)) inv.scrollBy(1);        // the arrows
            else if (m.x >= X + 28 && m.y >= TOP && m.y < TOP + Inventory.VISIBLE * STEP - 4)                    // the bar: jump there
                inv.scrollBy((int) Math.round((m.y - TOP) / (double) (Inventory.VISIBLE * STEP - 4) * (Inventory.CAPACITY - Inventory.VISIBLE)) - inv.scroll());
        }
        if (pressIdx >= 0) {
            if (!dragging && drops && !notesOpen && in.mouseHeld() && Math.hypot(in.mx() - pressX, in.my() - pressY) > 4) dragging = true;
            if (in.released()) {
                if (dragging) { if (pressIdx < inv.items().size()) { dropped = inv.items().get(pressIdx); dropX = (int) in.mx(); dropY = (int) in.my(); } }
                else inv.select(pressIdx);                 // a plain click selects (again = put away)
                pressIdx = -1; dragging = false;
            } else if (!in.mouseHeld() && !in.clicked()) { pressIdx = -1; dragging = false; }   // the release was missed (window lost focus)
        }
        if (notesOpen) {                                   // while the notes are open the wheel and the arrows scroll them
            if (in.wheel() != 0) scrollNotes(in.wheel() * 12);
            if (in.up()) scrollNotes(-2); if (in.down()) scrollNotes(2);
        } else if (in.wheel() != 0 && in.mx() >= X) inv.scrollBy(in.wheel());
    }

    public void render(Graphics2D g, Inventory inv, Input in) { render(g, inv, in, true); }

    /** `showName` is false while a puzzle screen is open (it has its own text in that corner). */
    public void render(Graphics2D g, Inventory inv, Input in, boolean showName) {
        g.setColor(BG); g.fillRect(X, 0, WIDTH, Screen.VIEW_H);
        g.setColor(Pal.c(0x2a2438)); g.fillRect(X, 0, 1, Screen.VIEW_H);
        Point m = new Point((int) in.mx(), (int) in.my());
        // the notes button: a notebook sprite (gold cover while the mouse is over it or the notes are open)
        Rectangle b = bookRect();
        g.drawImage(Icons.img(notesOpen || b.contains(m) ? "notebook_hi" : "notebook"), b.x, b.y, null);
        // the slots
        for (int i = 0; i < Inventory.VISIBLE; i++) {
            Rectangle r = slotRect(i);
            int idx = inv.scroll() + i;
            Item it = idx < inv.items().size() ? inv.items().get(idx) : null;      // slots 0 - 9; the empty ones are drawn too
            boolean sel = it != null && idx == inv.selectedIndex();
            boolean hover = it != null && r.contains(m);
            g.setColor(PARCH_LO); g.fillRect(r.x, r.y, r.width, r.height);
            g.setColor(sel ? Pal.LIGHT : (it == null ? Pal.c(0x2a2438) : (hover ? PARCH_HI : PARCH)));
            g.fillRect(r.x + 1, r.y + 1, r.width - 2, r.height - 2);
            if (it == null || (dragging && idx == pressIdx)) { g.setColor(Pal.c(0x3a3450)); g.drawRect(r.x + 3, r.y + 3, r.width - 7, r.height - 7); continue; }   // a lifted item leaves its slot empty
            g.setColor(sel ? Pal.c(0xb8b8b8) : PARCH_LO); g.drawRect(r.x + 3, r.y + 3, r.width - 7, r.height - 7);   // the inner frame
            java.awt.image.BufferedImage ic = Icons.img(it.icon);
            g.drawImage(ic, r.x + (SLOT - ic.getWidth()) / 2, r.y + (SLOT - ic.getHeight()) / 2, null);   // 16x16 at 1:1, the same pixel size as the room art
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 6));
            g.setColor(sel ? INK : PARCH_LO); g.drawString(String.valueOf(i + 1), r.x + SLOT - 6, r.y + SLOT - 3);
            g.setFont(Fx.SMALL);
        }
        // scrolling: an arrow above and below (bright when there is more that way) and a thin bar on the right edge
        boolean canUp = inv.scroll() > 0, canDown = inv.scroll() < Inventory.CAPACITY - Inventory.VISIBLE;
        g.setColor(canUp ? (upRect().contains(m) ? Pal.LIGHT : PARCH) : Pal.c(0x3a3450));
        g.fillPolygon(new int[]{X + 11, X + 21, X + 16}, new int[]{26, 26, 22}, 3);
        g.setColor(canDown ? (downRect().contains(m) ? Pal.LIGHT : PARCH) : Pal.c(0x3a3450));
        int dy = TOP + Inventory.VISIBLE * STEP;
        g.fillPolygon(new int[]{X + 11, X + 21, X + 16}, new int[]{dy - 1, dy - 1, dy + 3}, 3);
        int trackH = Inventory.VISIBLE * STEP - 4, thumb = trackH * Inventory.VISIBLE / Inventory.CAPACITY;
        g.setColor(Pal.c(0x2a2438)); g.fillRect(X + 30, TOP, 2, trackH);
        g.setColor(PARCH); g.fillRect(X + 30, TOP + (trackH - thumb) * inv.scroll() / (Inventory.CAPACITY - Inventory.VISIBLE), 2, thumb);
        // the selected item's name, top right of the play area
        Item sel = inv.selected();
        if (sel != null && showName) { g.setFont(Fx.SMALL); Fx.text(g, sel.name, Math.max(4, X - 6 - Fx.width(g, sel.name)), 12, Pal.LIGHT); }
        // the item being dragged follows the mouse (16x16 at 1:1), on top of everything
        Item held = dragItem(inv);
        if (held != null) { java.awt.image.BufferedImage ic = Icons.img(held.icon); g.drawImage(ic, m.x - ic.getWidth() / 2, m.y - ic.getHeight() / 2, null); }
    }

    /** Splits a note into lines no wider than `width` pixels (the first line starts with "- ", the rest are indented under the text). */
    private static java.util.List<String> wrap(Graphics2D g, String note, double width) {
        java.util.List<String> out = new java.util.ArrayList<>();
        double room = width - Fx.width(g, "- ");                           // the text column, after the bullet / indent
        StringBuilder line = new StringBuilder();
        for (String word : note.split(" ")) {
            while (Fx.width(g, word) > room) {                              // a word longer than a whole line is cut
                if (line.length() > 0) { out.add(line.toString()); line.setLength(0); }
                int k = word.length();
                while (k > 1 && Fx.width(g, word.substring(0, k)) > room) k--;
                out.add(word.substring(0, k)); word = word.substring(k);
            }
            String trial = line.length() == 0 ? word : line + " " + word;
            if (Fx.width(g, trial) > room && line.length() > 0) { out.add(line.toString()); line = new StringBuilder(word); }
            else { line.setLength(0); line.append(trial); }
        }
        if (line.length() > 0) out.add(line.toString());
        for (int i = 0; i < out.size(); i++) out.set(i, (i == 0 ? "- " : "  ") + out.get(i));
        return out;
    }

    /** The notes page, drawn over the play area while the book is open. Text is wrapped to the card and scrolls inside it. */
    public void renderNotes(Graphics2D g, Inventory inv) {
        int w = NW, h = NH, x = NX, y = NY;
        g.setColor(new Color(0, 0, 0, 150)); g.fillRect(0, 0, X, Screen.VIEW_H);
        g.setColor(PARCH_LO); g.fillRect(x, y, w, h);
        g.setColor(PARCH); g.fillRect(x + 2, y + 2, w - 4, h - 4);
        g.setFont(Fx.SMALL);
        Fx.text(g, "Notes", x + 8, y + 14, INK);
        g.setColor(PARCH_LO); g.fillRect(x + 8, y + 18, w - 16, 1);

        // lay the notes out as wrapped lines (a gap of 4 px between notes)
        java.util.List<Object[]> lines = new java.util.ArrayList<>();      // {text, y offset}
        int off = 0;
        for (String n : inv.notes()) {
            for (String l : wrap(g, n, BODY_W)) { lines.add(new Object[]{l, off}); off += LINE; }
            off += 4;
        }
        int total = Math.max(0, off - 4);
        notesMax = Math.max(0, total - BODY_H + 3);
        notesScroll = Fx.clamp(notesScroll, 0, notesMax);

        Shape old = g.getClip();
        g.clipRect(BODY_X, BODY_Y, BODY_W + 2, BODY_H);                    // nothing is ever drawn outside the text area
        if (inv.notes().isEmpty()) Fx.text(g, "Nothing noted yet.", BODY_X, BODY_Y + 9, PARCH_LO);
        for (Object[] l : lines) Fx.text(g, (String) l[0], BODY_X, BODY_Y + 8 + (int) l[1] - (int) notesScroll, INK);
        g.setClip(old);

        if (notesMax > 0) {                                                  // the scroll bar
            g.setColor(PARCH_LO); g.fillRect(BAR_X, BODY_Y, 3, BODY_H);
            g.setColor(PARCH); g.fillRect(BAR_X + 1, BODY_Y + 1, 1, BODY_H - 2);
            int th = Math.max(8, (int) (BODY_H * (double) BODY_H / (BODY_H + notesMax)));
            int ty = BODY_Y + (int) ((BODY_H - th) * (notesScroll / notesMax));
            g.setColor(INK); g.fillRect(BAR_X, ty, 3, th);
        }
        Fx.text(g, notesMax > 0 ? "Wheel / arrows: scroll   Esc: close" : "Click the book or press Esc to close", x + 8, y + h - 5, PARCH_LO);
    }
}
