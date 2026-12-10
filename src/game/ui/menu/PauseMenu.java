package game.ui.menu;

import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;

/**
 * The pause menu (Esc, P or the button under the bag while playing): Resume, Save game, Load game, Settings (the volumes), Main
 * menu, Quit game. The game stands still behind it.
 * Leaving (main menu, quit) has to be picked twice, because whatever was not saved is lost.
 *
 * COMPOSITION: it HAS a MenuList, and a SettingsMenu while that is open.
 * ENCAPSULATION: what is waiting to be confirmed and the note are private.
 */
public final class PauseMenu {
    public enum Choice { NONE, RESUME, SAVE, LOAD, SETTINGS, MAIN_MENU, QUIT }

    private static final String[] OPTIONS = {"RESUME", "SAVE GAME", "LOAD GAME", "SETTINGS", "MAIN MENU", "QUIT GAME"};
    private static final Choice[] CHOICES = {Choice.RESUME, Choice.SAVE, Choice.LOAD, Choice.SETTINGS, Choice.MAIN_MENU, Choice.QUIT};
    private static final int W = 132, H = 132, X = (Screen.TOTAL_W - W) / 2, Y = (Screen.VIEW_H - H) / 2;
    private static final int ITEM_Y = Y + 36, ITEM_GAP = 14;
    private static final Color SHADE = new Color(0, 0, 0, 150);

    private final MenuList list = new MenuList();
    private int asked = -1;                       // the leaving choice picked once, waiting to be picked again
    private String note;                          // "Saved to slot 1."
    private SettingsMenu settings;                // up while the volumes are being set

    /** Shown under the choices until the next pick. */
    public void note(String text) { note = text; }

    public Choice update(Input in) {
        if (settings != null) {                   // Esc there only comes back here
            if (settings.update(in)) settings = null;
            return Choice.NONE;
        }
        if (in.tapBack() || in.tappedKey(KeyEvent.VK_P)) return Choice.RESUME;
        int picked = list.update(in, rows());
        if (list.selected() != asked) asked = -1;
        if (picked < 0) return Choice.NONE;
        note = null;
        boolean leaves = CHOICES[picked] == Choice.MAIN_MENU || CHOICES[picked] == Choice.QUIT;
        if (leaves && asked != picked) { asked = picked; return Choice.NONE; }
        asked = -1;
        if (CHOICES[picked] == Choice.SETTINGS) { settings = new SettingsMenu(); return Choice.NONE; }
        return CHOICES[picked];
    }

    private static Rectangle[] rows() {
        Rectangle[] out = new Rectangle[OPTIONS.length];
        for (int i = 0; i < out.length; i++) out[i] = new Rectangle(X + 8, ITEM_Y + i * ITEM_GAP - 9, W - 16, 12);
        return out;
    }

    public void draw(Graphics2D g) {
        g.setColor(SHADE); g.fillRect(0, 0, Screen.TOTAL_W, Screen.VIEW_H);
        if (settings != null) { settings.draw(g); return; }
        g.setColor(Pal.GOLD); g.fillRect(X - 1, Y - 1, W + 2, H + 2);
        g.setColor(Pal.DARK); g.fillRect(X, Y, W, H);
        g.setFont(Fx.SMALL);
        Fx.textC(g, "PAUSED", Screen.TOTAL_W / 2.0, Y + 16, Pal.LIGHT);
        for (int i = 0; i < OPTIONS.length; i++) {
            boolean on = i == list.selected();
            if (on) { g.setColor(Pal.INK); g.fillRect(X + 8, ITEM_Y + i * ITEM_GAP - 9, W - 16, 12); }
            Fx.textC(g, OPTIONS[i], Screen.TOTAL_W / 2.0, ITEM_Y + i * ITEM_GAP, on ? Fx.GOLD : Pal.MID);
        }
        g.setFont(Fx.TINY);
        String under = asked >= 0 ? "Not saved is lost. Pick again." : note;
        if (under != null) Fx.textC(g, under, Screen.TOTAL_W / 2.0, Y + H - 6, Pal.LIGHT);
    }
}
