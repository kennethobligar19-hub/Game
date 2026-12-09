package game.ui.hud;

import game.ui.Icons;
import game.ui.Screen;
import game.ui.fx.Pal;
import game.ui.fx.Fx;
import game.ui.Input;

import game.Sound;
import game.puzzle.Inventory;
import game.puzzle.Item;
import game.story.Objectives;
import game.ui.hud.Tag.InUseTag;
import game.ui.hud.Tag.NotesTag;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * The inventory tab down the right-hand side: the notebook button on top, then slots for the items the player carries.
 * Click a slot (or press 1-5) to select that item; click it again to put it away. The selected slot turns a little darker, "In use" is shown beside it
 * and its name is shown at the top of the screen. "Notes updated" shows beside the notebook until it is opened. Selecting does nothing by itself: the item is used only when the player then
 * presses E on something it is for.
 * THE CARD: only while the mouse is over a slot, a card shows beside it: the name, then what the item is and
 * is for (Item.desc); it takes the place of the name at the top while it shows.
 * DRAGGING: while a screen that takes drops is open (the bathroom mirror), a slot can also be dragged out of the bag with the mouse:
 * the item follows the mouse and, when let go, is handed to the screen (take it with takeDrop). A plain click still selects as before.
 */
public final class InventoryPanel {
    static final int X = Screen.VIEW_W, SLOT = 26, SLOT_X = X + 3, TOP = 28, STEP = 30;
    public static final int BOOK_CENTER_Y = 13;                                 // the middle of the notebook button (NotesTag sits level with it)
    static final Color PARCH = Pal.c(0xd9c9a3), PARCH_HI = Pal.c(0xefe3c4), PARCH_LO = Pal.c(0x8a7a58), INK = Pal.OUTLINE, ACCENT = Pal.c(0x8a6a3a);   // shared with the notebook
    private static final Color BG = Pal.c(0x0c0a12), SELECTED = Pal.c(0xa89870), FRAME_SEL = Pal.c(0x5c4c4a);   // the selected slot: a little darker than PARCH, with a darker frame
    private final NotesTag notesTag = new NotesTag();                    // composition: the panel HAS its tags and draws them all the same way
    private final List<Tag> tags = List.of(new InUseTag(), notesTag);
    private final NotebookPanel notebook;          // composition: the panel HAS the notebook
    private int pressIdx = -1;                         // the slot the mouse went down on (index in the bag), or -1
    private double pressX, pressY;
    private boolean dragging;                          // the item of pressIdx is being dragged out of the bag
    private Item dropped; private int dropX, dropY;    // a drag that was let go this frame (screen coordinates)
    private static final int DESC_W = 140, DESC_PAD = 4;   // the description card: text width and padding

    public InventoryPanel(Objectives book) { notebook = new NotebookPanel(book); }
    /** The room the MC is in now: opening the notebook turns to that room's bookmark. */
    public void setHere(String roomId) { notebook.setHere(roomId); }
    public boolean notesOpen() { return notebook.isOpen(); }
    public void closeNotes() { notebook.close(); }
    /** Opens the notes, or closes them (the N key and a click on the book do the same). */
    public void toggleNotes() { notebook.toggle(); if (notebook.isOpen()) notesTag.clear(); }
    /** A new objective went into the notebook: "Notes updated" shows beside it until the book is opened. */
    public void notesUpdated() { notesTag.mark(); }
    /** Turns to the next room's bookmark (the Tab key; a click on a bookmark opens that one). */
    public void flipPage() { notebook.flipPage(1); }
    /** The notebook, drawn over the play area while the book is open. */
    public void renderNotes(Graphics2D g) { notebook.render(g); }

    /** The middle of visible slot i (0 - 4), in screen coordinates: where a fragment flies to. */
    public static Point slotCenter(int i) { Rectangle r = slotRect(Math.max(0, Math.min(Inventory.VISIBLE - 1, i))); return new Point(r.x + r.width / 2, r.y + r.height / 2); }
    private static Rectangle upRect() { return new Rectangle(X + 6, 21, 20, 7); }
    private static Rectangle downRect() { return new Rectangle(X + 6, TOP + Inventory.VISIBLE * STEP - 2, 20, 8); }
    private static Rectangle slotRect(int i) { return new Rectangle(SLOT_X, TOP + i * STEP, SLOT, SLOT); }
    private static Rectangle bookRect() { return new Rectangle(X + 5, 3, 22, 19); }


    /** The item being dragged out of the bag right now, or null. */
    public Item dragItem(Inventory inv) { return dragging && pressIdx >= 0 && pressIdx < inv.items().size() ? inv.items().get(pressIdx) : null; }
    /** The item that was let go this frame (once), with the mouse position in screen coordinates in `at`; null when nothing was dropped. */
    public Item takeDrop(java.awt.Point at) { Item d = dropped; dropped = null; if (d != null && at != null) at.setLocation(dropX, dropY); return d; }

    /** `numberKeys` is false while a screen (the safe's keypad) needs the number keys for itself. `drops` is true while a screen takes dragged things. */
    public void update(Input in, Inventory inv, boolean numberKeys, boolean drops) {
        int s = numberKeys ? in.tappedSlot() : -1;
        if (s >= 0) select(inv, inv.scroll() + s);
        if (in.clicked()) click(new Point((int) in.mx(), (int) in.my()), inv);
        if (pressIdx >= 0) updateDrag(in, inv, drops);
        if (notebook.isOpen()) notebook.update(in);
        else if (in.wheel() != 0 && in.mx() >= X) inv.scrollBy(in.wheel());
    }

    /** A mouse click: the book, a bookmark, the notes' scroll bar, a bag slot (maybe the start of a drag), or the bag's arrows and bar. */
    private void click(Point m, Inventory inv) {
        if (bookRect().contains(m)) toggleNotes();
        else notebook.click(m);
        for (int i = 0; i < Inventory.VISIBLE; i++) if (slotRect(i).contains(m) && inv.scroll() + i < inv.items().size()) {
            pressIdx = inv.scroll() + i; pressX = m.x; pressY = m.y; dragging = false;      // selected on release if it was a click, dropped if it was a drag
        }
        if (upRect().contains(m)) inv.scrollBy(-1); else if (downRect().contains(m)) inv.scrollBy(1);        // the arrows
        else if (m.x >= X + 28 && m.y >= TOP && m.y < TOP + Inventory.VISIBLE * STEP - 4)                    // the bar: jump there
            inv.scrollBy((int) Math.round((m.y - TOP) / (double) (Inventory.VISIBLE * STEP - 4) * (Inventory.CAPACITY - Inventory.VISIBLE)) - inv.scroll());
    }

    /** Selects (or, the second time, puts away) the item at `index`, with a soft click: lower when it is put away. A paper is read instead. */
    private void select(Inventory inv, int index) {
        Item before = inv.selected();
        inv.select(index);
        Item after = inv.selected();
        if (after != before) Sound.play(after != null ? "bag_click" : "bag_putaway");
    }

    /** A slot is pressed: a drag starts once the mouse moves; letting go either drops the item or (for a plain click) selects it. */
    private void updateDrag(Input in, Inventory inv, boolean drops) {
        if (!dragging && drops && !notebook.isOpen() && in.mouseHeld() && Math.hypot(in.mx() - pressX, in.my() - pressY) > 4) { dragging = true; Sound.play("bag_drag"); }
        if (in.released()) {
            if (dragging) { if (pressIdx < inv.items().size()) { dropped = inv.items().get(pressIdx); dropX = (int) in.mx(); dropY = (int) in.my(); Sound.play("bag_drop"); } }
            else select(inv, pressIdx);                 // a plain click selects (again = put away)
            pressIdx = -1; dragging = false;
        } else if (!in.mouseHeld() && !in.clicked()) { pressIdx = -1; dragging = false; }   // the release was missed (window lost focus)
    }

    /** The tab with nothing in it: during a cutscene the bag, the book and the tags are not shown. */
    public void renderHidden(Graphics2D g) {
        g.setColor(BG); g.fillRect(X, 0, Screen.PANEL_W, Screen.VIEW_H);
        g.setColor(Pal.c(0x2a2438)); g.fillRect(X, 0, 1, Screen.VIEW_H);
    }

    /** `showName` is false while a puzzle screen is open (it has its own text in that corner). */
    public void render(Graphics2D g, Inventory inv, Input in, boolean showName) {
        g.setColor(BG); g.fillRect(X, 0, Screen.PANEL_W, Screen.VIEW_H);
        g.setColor(Pal.c(0x2a2438)); g.fillRect(X, 0, 1, Screen.VIEW_H);
        Point m = new Point((int) in.mx(), (int) in.my());
        // the notes button: a notebook sprite (gold cover while the mouse is over it or the notes are open)
        Rectangle b = bookRect();
        g.drawImage(Icons.img(notebook.isOpen() || b.contains(m) ? "notebook_hi" : "notebook"), b.x, b.y, null);
        g.setFont(Fx.TINY);                       // the shortcut, small, in the corner of the book
        Fx.text(g, "Q", b.x + b.width - 5, b.y + b.height + 1, Pal.LIGHT);
        g.setFont(Fx.SMALL);
        for (int i = 0; i < Inventory.VISIBLE; i++) drawSlot(g, inv, i, m);
        drawScrollBar(g, inv, m);
        // the tags beside the tab, and the selected item's name, top right of the play area (lower while "Notes updated" is showing)
        // and what the item under the mouse is: a card beside its slot, in place of the name
        Item sel = inv.selected(), held = dragItem(inv);
        int hover = hoveredSlot(inv, m);
        int card = !showName || held != null || notebook.isOpen() ? -1
                 : hover;                                                   // only while the mouse is over the slot
        if (card >= Inventory.VISIBLE) card = -1;
        if (showName) {
            for (Tag t : tags) t.draw(g, inv);
            if (sel != null && card < 0) { g.setFont(Fx.SMALL); Fx.text(g, sel.name, Math.max(4, X - 6 - Fx.width(g, sel.name)), notesTag.text(inv) != null ? 28 : 12, Pal.LIGHT); }
        }
        if (card >= 0) drawInfo(g, inv.items().get(inv.scroll() + card), card);
        // the item being dragged follows the mouse (16x16 at 1:1), on top of everything
        if (held != null) { BufferedImage ic = Icons.img(held.icon); g.drawImage(ic, m.x - ic.getWidth() / 2, m.y - ic.getHeight() / 2, null); }
    }

    /** One of the visible bag slots (the empty ones are drawn too). */
    private void drawSlot(Graphics2D g, Inventory inv, int i, Point m) {
        Rectangle r = slotRect(i);
        int idx = inv.scroll() + i;
        Item it = idx < inv.items().size() ? inv.items().get(idx) : null;
        boolean sel = it != null && idx == inv.selectedIndex();
        boolean hover = it != null && r.contains(m);
        g.setColor(PARCH_LO); g.fillRect(r.x, r.y, r.width, r.height);
        g.setColor(sel ? SELECTED : (it == null ? Pal.c(0x2a2438) : (hover ? PARCH_HI : PARCH)));
        g.fillRect(r.x + 1, r.y + 1, r.width - 2, r.height - 2);
        if (it == null || (dragging && idx == pressIdx)) { g.setColor(Pal.c(0x3a3450)); g.drawRect(r.x + 3, r.y + 3, r.width - 7, r.height - 7); return; }   // a lifted item leaves its slot empty
        g.setColor(sel ? FRAME_SEL : PARCH_LO); g.drawRect(r.x + 3, r.y + 3, r.width - 7, r.height - 7);   // the inner frame
        BufferedImage ic = Icons.img(it.icon);
        g.drawImage(ic, r.x + (SLOT - ic.getWidth()) / 2, r.y + (SLOT - ic.getHeight()) / 2, null);   // 16x16 at 1:1, the same pixel size as the room art
        g.setFont(Fx.TINY);
        g.setColor(sel ? INK : PARCH_LO); g.drawString(String.valueOf(i + 1), r.x + SLOT - 6, r.y + SLOT - 3);
        g.setFont(Fx.SMALL);
    }

    /** The visible slot (0 - 4) under the mouse that holds an item, or -1. */
    private static int hoveredSlot(Inventory inv, Point m) {
        for (int i = 0; i < Inventory.VISIBLE; i++) if (slotRect(i).contains(m) && inv.scroll() + i < inv.items().size()) return i;
        return -1;
    }

    /** The lines of an item's card: its name, then its description wrapped to the card (used by the test too). */
    public static List<String> infoLines(Graphics2D g, Item it) {
        g.setFont(Fx.TINY);
        List<String> out = new ArrayList<>(List.of(it.name));
        if (it.desc != null && !it.desc.isBlank()) out.addAll(Fx.wrap(g, it.desc, DESC_W));
        return out;
    }

    /** A dark card beside slot `slot`, pointing at it with a gold edge (like a Tag): the item's name, then what it is and is for. */
    private static void drawInfo(Graphics2D g, Item it, int slot) {
        List<String> lines = infoLines(g, it);
        g.setFont(Fx.SMALL);
        double w = Fx.width(g, it.name);
        g.setFont(Fx.TINY);
        for (int i = 1; i < lines.size(); i++) w = Math.max(w, Fx.width(g, lines.get(i)));
        int bw = (int) Math.ceil(w) + 2 * DESC_PAD + 2, bh = 12 + (lines.size() - 1) * 7 + DESC_PAD, x = X - 3 - bw;
        int y = Math.max(2, Math.min(Screen.VIEW_H - bh - 2, slotCenter(slot).y - 6));
        g.setColor(Pal.DARK); g.fillRect(x, y, bw, bh);                                   // solid: the tags under it never show through
        g.setColor(Pal.GOLD); g.fillRect(x + bw - 2, y, 2, bh);
        g.setFont(Fx.SMALL); Fx.text(g, it.name, x + DESC_PAD, y + 9, Pal.LIGHT);
        g.setFont(Fx.TINY);
        for (int i = 1; i < lines.size(); i++) Fx.text(g, lines.get(i), x + DESC_PAD, y + 9 + i * 7, Pal.GOLD);
        g.setFont(Fx.SMALL);
    }

    /** An arrow above and below (bright when there is more that way) and a thin bar on the right edge. */
    private void drawScrollBar(Graphics2D g, Inventory inv, Point m) {
        boolean canUp = inv.scroll() > 0, canDown = inv.scroll() < Inventory.CAPACITY - Inventory.VISIBLE;
        g.setColor(canUp ? (upRect().contains(m) ? Pal.LIGHT : PARCH) : Pal.c(0x3a3450));
        g.fillPolygon(new int[]{X + 11, X + 21, X + 16}, new int[]{26, 26, 22}, 3);
        g.setColor(canDown ? (downRect().contains(m) ? Pal.LIGHT : PARCH) : Pal.c(0x3a3450));
        int dy = TOP + Inventory.VISIBLE * STEP;
        g.fillPolygon(new int[]{X + 11, X + 21, X + 16}, new int[]{dy - 1, dy - 1, dy + 3}, 3);
        int trackH = Inventory.VISIBLE * STEP - 4, thumb = trackH * Inventory.VISIBLE / Inventory.CAPACITY;
        g.setColor(Pal.c(0x2a2438)); g.fillRect(X + 30, TOP, 2, trackH);
        g.setColor(PARCH); g.fillRect(X + 30, TOP + (trackH - thumb) * inv.scroll() / (Inventory.CAPACITY - Inventory.VISIBLE), 2, thumb);
    }
}
