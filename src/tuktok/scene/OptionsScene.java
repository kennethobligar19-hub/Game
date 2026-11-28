package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Game;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.core.Settings;
import tuktok.core.Text;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/**
 * Sound, text, language, comfort, assists, accessibility and controls. Changes apply and save immediately.
 * The list scrolls, and a short description of the selected row is shown underneath.
 */
public class OptionsScene extends Scene {
    private static final String[] ROWS = {"master", "music", "effects", "ambience", "text_speed", "language", "captions", "shake", "flash",
            "attack_cues", "boss_speed", "hold_time", "timer", "controls", "fullscreen", "back"};
    private static final double[] SPEEDS = {0.6, 1.0, 2.0, 100.0};
    private static final double[] BOSS = {1.0, 0.85, 0.7, 0.55};
    private static final double[] HOLD = {1.0, 0.75, 0.5, 0.25};
    private static final int VISIBLE = 9, ROW_H = 11, TOP = 40;
    private int sel, scroll;

    @Override public boolean transparent() { return true; }

    private static int indexOf(double[] list, double v, int fallback) {
        for (int i = 0; i < list.length; i++) if (Math.abs(list[i] - v) < 0.01) return i;
        return fallback;
    }
    private static int languageIndex() {
        for (int i = 0; i < Text.LANGS.length; i++) if (Text.LANGS[i].equals(Settings.language)) return i;
        return 0;
    }
    private String row() { return ROWS[sel]; }

    @Override public void update(double dt, Input in) {
        if (in.tapBack()) { close(); return; }
        if (in.tapUp()) sel = (sel + ROWS.length - 1) % ROWS.length;
        if (in.tapDown()) sel = (sel + 1) % ROWS.length;
        if (sel < scroll) scroll = sel;
        if (sel >= scroll + VISIBLE) scroll = sel - VISIBLE + 1;
        if (row().equals("back")) { if (in.tapAct()) close(); return; }
        if (row().equals("controls")) { if (in.tapAct() || in.tapRight()) game.push(new ControlsScene()); return; }
        int d = (in.tapRight() ? 1 : 0) - (in.tapLeft() ? 1 : 0);
        if (in.tapAct() && sel >= 4) d = 1;
        if (d != 0) {
            change(d);
            Settings.save(); game.audio.applySettings();
            if (sel <= 3) game.audio.pickup();
        }
    }
    private void close() { Settings.save(); game.pop(); }
    private static double step(double v, int d) { return Math.max(0, Math.min(1, Math.round((v + d * 0.1) * 10) / 10.0)); }
    private static int cycle(int i, int d, int n) { return (i + d + n) % n; }
    private void change(int d) {
        switch (row()) {
            case "master": Settings.master = step(Settings.master, d); break;
            case "music": Settings.music = step(Settings.music, d); break;
            case "effects": Settings.effects = step(Settings.effects, d); break;
            case "ambience": Settings.ambience = step(Settings.ambience, d); break;
            case "text_speed": Settings.textSpeed = SPEEDS[cycle(indexOf(SPEEDS, Settings.textSpeed, 1), d, SPEEDS.length)]; break;
            case "language": Settings.language = Text.LANGS[cycle(languageIndex(), d, Text.LANGS.length)]; break;
            case "captions": Settings.captions = !Settings.captions; break;
            case "shake": Settings.shake = !Settings.shake; break;
            case "flash": Settings.reduceFlash = !Settings.reduceFlash; break;
            case "attack_cues": Settings.attackCues = !Settings.attackCues; break;
            case "boss_speed": Settings.bossSpeed = BOSS[cycle(indexOf(BOSS, Settings.bossSpeed, 0), d, BOSS.length)]; break;
            case "hold_time": Settings.holdScale = HOLD[cycle(indexOf(HOLD, Settings.holdScale, 0), d, HOLD.length)]; break;
            case "timer": Settings.showTimer = !Settings.showTimer; break;
            case "fullscreen": Settings.fullscreen = !Settings.fullscreen; Game.applyFullscreen(Settings.fullscreen); break;
            default: break;
        }
    }
    private static String onOff(boolean b) { return Text.get(b ? "opt.on" : "opt.off"); }
    private static String percent(double v) { return Math.round(v * 100) + "%"; }
    /** The value shown to the right of a row (null for the volume bars and for rows without a value). */
    private static String value(String row) {
        switch (row) {
            case "text_speed": return Text.get("opt.speed." + indexOf(SPEEDS, Settings.textSpeed, 1));
            case "language": return Text.LANG_NAMES[languageIndex()];
            case "captions": return onOff(Settings.captions);
            case "shake": return onOff(Settings.shake);
            case "flash": return onOff(Settings.reduceFlash);
            case "attack_cues": return onOff(Settings.attackCues);
            case "boss_speed": return percent(Settings.bossSpeed);
            case "hold_time": return percent(Settings.holdScale);
            case "timer": return onOff(Settings.showTimer);
            case "fullscreen": return onOff(Settings.fullscreen);
            case "controls": return ">";
            default: return null;
        }
    }
    private static double volume(String row) {
        switch (row) {
            case "master": return Settings.master;
            case "music": return Settings.music;
            case "effects": return Settings.effects;
            case "ambience": return Settings.ambience;
            default: return -1;
        }
    }

    @Override public void render(Graphics2D g, int w, int h) {
        g.setColor(new Color(0, 0, 0, 190)); g.fillRect(0, 0, w, h);
        Fx.panel(g, 20, 8, 280, 164);
        Fx.textC(g, Text.get("opt.title"), 160, 24, Fx.GOLD);
        for (int k = 0; k < VISIBLE && scroll + k < ROWS.length; k++) {
            int i = scroll + k;
            int y = TOP + k * ROW_H;
            boolean on = i == sel;
            Color c = on ? Fx.GOLD : Color.WHITE;
            Fx.text(g, (on ? "> " : "  ") + Text.get("opt." + ROWS[i]), 28, y, c);
            double v = volume(ROWS[i]);
            if (v >= 0) {
                for (int b = 0; b < 10; b++) {
                    g.setColor(b < Math.round(v * 10) ? (on ? Fx.GOLD : new Color(0xb8a878)) : new Color(0x3a3048));
                    g.fillRect(204 + b * 8, y - 7, 6, 7);
                }
            } else {
                String val = value(ROWS[i]);
                if (val != null) Fx.text(g, val, 204, y, c);
            }
        }
        // little arrows when there is more above or below
        g.setColor(new Color(0x8a7ea0));
        if (scroll > 0) g.fillPolygon(new int[]{288, 294, 291}, new int[]{36, 36, 32}, 3);
        if (scroll + VISIBLE < ROWS.length) g.fillPolygon(new int[]{288, 294, 291}, new int[]{TOP + VISIBLE * ROW_H - 6, TOP + VISIBLE * ROW_H - 6, TOP + VISIBLE * ROW_H - 2}, 3);
        // what the selected row does
        g.setColor(new Color(0x6a5a7a)); g.drawLine(28, 140, 292, 140);
        List<String> desc = Fx.wrap(g, Text.get("opt." + row() + ".desc"), 260);
        int y = 150;
        for (int i = 0; i < desc.size() && i < 2; i++) { Fx.text(g, desc.get(i), 30, y, new Color(0xb8aed0)); y += 9; }
        Fx.textC(g, Text.get("opt.keys"), 160, 168, new Color(0x8a7ea0));
    }
}
