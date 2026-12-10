package game.ui.menu;

import game.media.Sound;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * The list of save slots, for saving into one or loading from one. Each shows where that save was made and when.
 * Saving over a used slot has to be picked twice. "Back" (or Esc) leaves without doing anything.
 *
 * COMPOSITION: it HAS a MenuList.  ENCAPSULATION: it is only told what each slot holds, as text; it never touches a file.
 */
public final class SlotMenu {
    /** What update() returns besides a slot's number. */
    public static final int NOTHING = -1, BACK = -2;

    private static final int W = 232, H = 150, X = (Screen.TOTAL_W - W) / 2, Y = (Screen.VIEW_H - H) / 2;
    private static final int ROW_Y = Y + 26, ROW_H = 28, GAP = 3;
    private static final Color SHADE = new Color(0, 0, 0, 170);

    private final boolean saving;
    private final String[] where, detail;         // for each slot; where[i] is null for an empty one
    private final MenuList list = new MenuList();
    private int asked = -1;                       // the used slot picked once while saving
    private String note;

    public SlotMenu(boolean saving, String[] where, String[] detail) {
        this.saving = saving;
        this.where = where;
        this.detail = detail;
    }

    public boolean saving() { return saving; }
    /** Shown at the bottom ("That save can't be read."). */
    public void note(String text) { note = text; }

    /** One tick: a slot's number (0 first) once one is picked, BACK, or NOTHING. */
    public int update(Input in) {
        if (in.tapBack()) return BACK;
        int picked = list.update(in, rows());
        if (list.selected() != asked) asked = -1;
        if (picked < 0) return NOTHING;
        if (picked == where.length) return BACK;
        note = null;
        if (!saving && where[picked] == null) { note = "That slot is empty."; Sound.play("prompt_tick"); return NOTHING; }
        if (saving && where[picked] != null && asked != picked) { asked = picked; return NOTHING; }
        asked = -1;
        return picked;
    }

    private Rectangle[] rows() {
        Rectangle[] out = new Rectangle[where.length + 1];
        for (int i = 0; i < where.length; i++) out[i] = new Rectangle(X + 8, ROW_Y + i * (ROW_H + GAP), W - 16, ROW_H);
        out[where.length] = new Rectangle(X + W / 2 - 30, ROW_Y + where.length * (ROW_H + GAP), 60, 13);
        return out;
    }

    public void draw(Graphics2D g) {
        g.setColor(SHADE); g.fillRect(0, 0, Screen.TOTAL_W, Screen.VIEW_H);
        g.setColor(Pal.GOLD); g.fillRect(X - 1, Y - 1, W + 2, H + 2);
        g.setColor(Pal.DARK); g.fillRect(X, Y, W, H);
        g.setFont(Fx.SMALL);
        Fx.textC(g, saving ? "SAVE GAME" : "LOAD GAME", Screen.TOTAL_W / 2.0, Y + 16, Pal.LIGHT);
        Rectangle[] rows = rows();
        for (int i = 0; i < where.length; i++) {
            Rectangle r = rows[i];
            boolean on = i == list.selected();
            g.setColor(on ? Pal.GOLD : Pal.INK); g.fillRect(r.x, r.y, r.width, r.height);
            g.setColor(on ? Pal.INK : Pal.DARK); g.fillRect(r.x + 1, r.y + 1, r.width - 2, r.height - 2);
            g.setFont(Fx.SMALL);
            Fx.text(g, "SLOT " + (i + 1), r.x + 6, r.y + 12, on ? Fx.GOLD : Pal.MID);
            Fx.text(g, where[i] == null ? "empty" : where[i], r.x + 50, r.y + 12, where[i] == null ? Pal.MID : Pal.LIGHT);
            g.setFont(Fx.TINY);
            String under = asked == i ? "Pick again to replace this save." : detail[i];
            if (under != null) Fx.text(g, under, r.x + 50, r.y + 22, asked == i ? Fx.GOLD : Pal.MID);
        }
        Rectangle back = rows[where.length];
        boolean on = list.selected() == where.length;
        g.setFont(Fx.SMALL);
        Fx.textC(g, "BACK", Screen.TOTAL_W / 2.0, back.y + 10, on ? Fx.GOLD : Pal.MID);
        g.setFont(Fx.TINY);
        if (note != null) Fx.textC(g, note, Screen.TOTAL_W / 2.0, Y + H - 5, Pal.LIGHT);
    }
}
