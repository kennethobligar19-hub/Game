package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Game;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.core.Settings;

import java.awt.Color;
import java.awt.Graphics2D;

/** Volume, text speed, screen shake, reduced flashing and fullscreen. Changes apply and save immediately. */
public class OptionsScene extends Scene {
    private static final String[] ROWS = {"Master volume", "Music", "Effects", "Ambience (rain, drone)", "Text speed", "Screen shake", "Reduce flashing", "Fullscreen (F11)", "Back"};
    private static final double[] SPEEDS = {0.6, 1.0, 2.0, 100.0};
    private static final String[] SPEED_NAMES = {"Slow", "Normal", "Fast", "Instant"};
    private int sel;

    @Override public boolean transparent() { return true; }

    private int speedIndex() { for (int i = 0; i < SPEEDS.length; i++) if (Math.abs(SPEEDS[i] - Settings.textSpeed) < 0.01) return i; return 1; }

    @Override public void update(double dt, Input in) {
        if (in.tapBack()) { close(); return; }
        if (in.tapUp()) sel = (sel + ROWS.length - 1) % ROWS.length;
        if (in.tapDown()) sel = (sel + 1) % ROWS.length;
        int d = (in.tapRight() ? 1 : 0) - (in.tapLeft() ? 1 : 0);
        if (in.tapAct() && sel >= 5) d = 1;
        if (sel == 8) { if (in.tapAct()) close(); return; }
        if (d != 0) { change(d); Settings.save(); game.audio.applySettings(); if (sel <= 3) game.audio.pickup(); }
    }
    private void close() { Settings.save(); game.pop(); }
    private static double step(double v, int d) { return Math.max(0, Math.min(1, Math.round((v + d * 0.1) * 10) / 10.0)); }
    private void change(int d) {
        switch (sel) {
            case 0: Settings.master = step(Settings.master, d); break;
            case 1: Settings.music = step(Settings.music, d); break;
            case 2: Settings.effects = step(Settings.effects, d); break;
            case 3: Settings.ambience = step(Settings.ambience, d); break;
            case 4: Settings.textSpeed = SPEEDS[(speedIndex() + d + SPEEDS.length) % SPEEDS.length]; break;
            case 5: Settings.shake = !Settings.shake; break;
            case 6: Settings.reduceFlash = !Settings.reduceFlash; break;
            case 7: Settings.fullscreen = !Settings.fullscreen; Game.applyFullscreen(Settings.fullscreen); break;
            default: break;
        }
    }

    @Override public void render(Graphics2D g, int w, int h) {
        g.setColor(new Color(0, 0, 0, 190)); g.fillRect(0, 0, w, h);
        Fx.panel(g, 40, 14, 240, 152);
        Fx.textC(g, "OPTIONS", 160, 30, Fx.GOLD);
        for (int i = 0; i < ROWS.length; i++) {
            int y = 46 + i * 12;
            boolean on = i == sel;
            Color c = on ? Fx.GOLD : Color.WHITE;
            Fx.text(g, (on ? "> " : "  ") + ROWS[i], 50, y, c);
            double v = -1;
            if (i == 0) v = Settings.master; else if (i == 1) v = Settings.music; else if (i == 2) v = Settings.effects; else if (i == 3) v = Settings.ambience;
            if (v >= 0) {
                for (int k = 0; k < 10; k++) { g.setColor(k < Math.round(v * 10) ? (on ? Fx.GOLD : new Color(0xb8a878)) : new Color(0x3a3048)); g.fillRect(190 + k * 8, y - 7, 6, 7); }
            } else if (i == 4) Fx.text(g, SPEED_NAMES[speedIndex()], 190, y, c);
            else if (i == 5) Fx.text(g, Settings.shake ? "On" : "Off", 190, y, c);
            else if (i == 6) Fx.text(g, Settings.reduceFlash ? "On" : "Off", 190, y, c);
            else if (i == 7) Fx.text(g, Settings.fullscreen ? "On" : "Off", 190, y, c);
        }
        Fx.textC(g, "Up/Down: pick  Left/Right: change  Esc: back", 160, 160, new Color(0x8a7ea0));
    }
}
