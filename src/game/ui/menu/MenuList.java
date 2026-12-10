package game.ui.menu;

import game.media.Sound;
import game.ui.Input;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;

/**
 * A column of choices, as every menu uses it: W/S or the arrows move up and down, E / Space / Enter picks, and the mouse
 * over a choice selects it, a click picks it.
 * ENCAPSULATION: which choice is selected is private.  DSA: an index that wraps round the ends.
 */
public final class MenuList {
    private int selected;

    public int selected() { return selected; }

    /** One tick. `rows` are where the choices are on screen, top to bottom. Returns the one picked now, or -1. */
    public int update(Input in, Rectangle[] rows) {
        if (in.tapped(KeyEvent.VK_W) || in.tapped(KeyEvent.VK_UP)) move(-1, rows.length);
        if (in.tapped(KeyEvent.VK_S) || in.tapped(KeyEvent.VK_DOWN)) move(1, rows.length);
        int hover = -1;
        for (int i = 0; i < rows.length; i++) if (rows[i].contains(in.mx(), in.my())) hover = i;
        if (hover >= 0 && hover != selected && in.mouseMoved()) { selected = hover; Sound.play("prompt_tick", 0.5); }
        if (in.clicked() && hover >= 0) { selected = hover; return hover; }
        return in.tapAct() ? selected : -1;
    }

    private void move(int d, int n) {
        selected = (selected + d + n) % n;
        Sound.play("prompt_tick", 0.5);
    }
}
