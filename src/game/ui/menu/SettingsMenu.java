package game.ui.menu;

import game.engine.Display;
import game.media.Sound;
import game.save.Settings;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * The settings, opened from the pause menu: a bar each for the main volume, the music, the effects and the background
 * sounds, the full screen switch, then BACK. Left/Right (or A/D) change the chosen bar, the mouse can click or drag along it, Esc goes back.
 *
 * COMPOSITION: it HAS a MenuList.
 * DSA: an array of names in the same order as Sound's channels, so a row's number is its channel.
 */
public final class SettingsMenu {
    private static final String[] NAMES = {"MAIN", "MUSIC", "EFFECTS", "BACKGROUND"};     // Sound.MAIN .. Sound.BACKGROUND
    private static final int SCREEN = NAMES.length, BACK = SCREEN + 1;
    private static final int W = 200, H = 148, X = (Screen.TOTAL_W - W) / 2, Y = (Screen.VIEW_H - H) / 2;
    private static final int ITEM_Y = Y + 38, ITEM_GAP = 16, BAR_X = X + 76, BAR_W = 84;
    private static final double STEP = 0.1;

    private final MenuList list = new MenuList();

    /** One tick. True when the player is done here. */
    public boolean update(Input in) {
        if (in.tapBack()) return true;
        Rectangle[] rows = rows();
        int picked = list.update(in, rows);
        if (picked == BACK) return true;
        int on = list.selected();
        if (picked == SCREEN || on == SCREEN && (in.tapLeft() || in.tapRight())) {
            Display.toggle();
            Settings.save();
            Sound.play("prompt_tick");
        }
        if (on < SCREEN) {
            if (in.tapLeft()) change(on, Sound.volume(on) - STEP);
            if (in.tapRight()) change(on, Sound.volume(on) + STEP);
        }
        for (int i = 0; i < SCREEN; i++) {                     // a click or a drag on a bar
            boolean onBar = rows[i].contains(in.mx(), in.my()) && in.mx() >= BAR_X - 6 && in.mx() <= BAR_X + BAR_W + 6;
            if (onBar && (in.mouseHeld() || in.clicked())) change(i, (in.mx() - BAR_X) / BAR_W);
        }
        return false;
    }

    /** Sets a volume, in steps of 5%, and remembers it. */
    private void change(int channel, double v) {
        double to = Math.round(Math.max(0, Math.min(1, v)) * 20) / 20.0;
        if (to == Sound.volume(channel)) return;
        Sound.setVolume(channel, to);
        Settings.save();
        if (channel == Sound.MAIN || channel == Sound.EFFECTS) Sound.play("prompt_tick");     // hear the new level
    }

    private static Rectangle[] rows() {
        Rectangle[] out = new Rectangle[BACK + 1];
        for (int i = 0; i < out.length; i++) out[i] = new Rectangle(X + 8, ITEM_Y + i * ITEM_GAP - 10, W - 16, 14);
        return out;
    }

    public void draw(Graphics2D g) {
        g.setColor(Pal.GOLD); g.fillRect(X - 1, Y - 1, W + 2, H + 2);
        g.setColor(Pal.DARK); g.fillRect(X, Y, W, H);
        g.setFont(Fx.SMALL);
        Fx.textC(g, "SETTINGS", Screen.TOTAL_W / 2.0, Y + 16, Pal.LIGHT);
        Rectangle[] rows = rows();
        for (int i = 0; i < rows.length; i++) {
            boolean on = i == list.selected();
            if (on) { g.setColor(Pal.INK); g.fillRect(rows[i].x, rows[i].y, rows[i].width, rows[i].height); }
            int y = ITEM_Y + i * ITEM_GAP;
            if (i == BACK) {
                Fx.textC(g, "BACK", Screen.TOTAL_W / 2.0, y, on ? Fx.GOLD : Pal.MID);
                continue;
            }
            if (i == SCREEN) {
                Fx.text(g, "FULL SCREEN", X + 14, y, on ? Fx.GOLD : Pal.MID);
                Fx.text(g, Display.isFullScreen() ? "ON" : "OFF", BAR_X, y, Display.isFullScreen() ? Pal.GOLD : Pal.LIGHT);
                continue;
            }
            double v = Sound.volume(i);
            int filled = (int) Math.round(BAR_W * v);
            Fx.text(g, NAMES[i], X + 14, y, on ? Fx.GOLD : Pal.MID);
            g.setColor(Pal.MID); g.fillRect(BAR_X, y - 4, BAR_W, 3);
            g.setColor(Pal.GOLD); g.fillRect(BAR_X, y - 4, filled, 3);
            g.setColor(Pal.LIGHT); g.fillRect(BAR_X + filled - 2, y - 7, 4, 9);
            Fx.text(g, Math.round(v * 100) + "%", BAR_X + BAR_W + 7, y, Pal.LIGHT);
        }
        g.setFont(Fx.TINY);
        Fx.textC(g, "A/D: change   F11: full screen   Esc: back", Screen.TOTAL_W / 2.0, Y + H - 6, Pal.MID);
    }
}
