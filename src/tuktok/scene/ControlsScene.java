package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Keys;
import tuktok.core.Scene;
import tuktok.core.Settings;
import tuktok.core.Text;

import java.awt.Color;
import java.awt.Graphics2D;

/** Rebind the controls: pick an action, press E, then press the new key. The spare keys (arrows, Space, Enter, J, Esc) always work. */
public class ControlsScene extends Scene {
    private int sel;
    private boolean waiting;
    private String message = "";
    private double msgT;

    @Override public boolean transparent() { return true; }

    private int rows() { return Keys.NAMES.length + 2; }    // the actions, then "reset" and "back"

    @Override public void update(double dt, Input in) {
        msgT = Math.max(0, msgT - dt);
        if (waiting) {
            if (in.tapBack()) { waiting = false; return; }
            int k = in.anyTapped();
            if (k == 0) return;
            if (Keys.bind(sel, k)) { Settings.save(); message = Text.get("keys.bound", Text.get("keys.action." + Keys.NAMES[sel]), Keys.keyName(k)); }
            else message = Text.get("keys.reserved", Keys.keyName(k));
            msgT = 2.5;
            waiting = false;
            return;
        }
        if (in.tapBack()) { game.pop(); return; }
        if (in.tapUp()) sel = (sel + rows() - 1) % rows();
        if (in.tapDown()) sel = (sel + 1) % rows();
        if (in.tapAct()) {
            if (sel < Keys.NAMES.length) waiting = true;
            else if (sel == Keys.NAMES.length) { Keys.resetAll(); Settings.save(); message = Text.get("keys.reset_done"); msgT = 2.5; }
            else game.pop();
        }
    }

    @Override public void render(Graphics2D g, int w, int h) {
        g.setColor(new Color(0, 0, 0, 200)); g.fillRect(0, 0, w, h);
        Fx.panel(g, 30, 8, 260, 164);
        Fx.textC(g, Text.get("keys.title"), 160, 24, Fx.GOLD);
        for (int i = 0; i < rows(); i++) {
            int y = 38 + i * 10;
            boolean on = i == sel;
            Color c = on ? Fx.GOLD : Color.WHITE;
            String label = i < Keys.NAMES.length ? Text.get("keys.action." + Keys.NAMES[i]) : (i == Keys.NAMES.length ? Text.get("keys.reset") : Text.get("opt.back"));
            Fx.text(g, (on ? "> " : "  ") + label, 38, y, c);
            if (i < Keys.NAMES.length) {
                String val = waiting && on ? Text.get("keys.press") : Keys.keyName(Keys.code(i));
                Fx.text(g, val, 190, y, waiting && on ? Fx.PINK : c);
            }
        }
        if (msgT > 0) Fx.textC(g, message, 160, 156, new Color(0x80ff9a));
        else Fx.textC(g, Text.get("keys.spare"), 160, 156, new Color(0xb8aed0));
        Fx.textC(g, Text.get("keys.help"), 160, 166, new Color(0x8a7ea0));
    }
}
