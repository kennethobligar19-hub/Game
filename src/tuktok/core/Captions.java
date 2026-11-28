package tuktok.core;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Sound captions ("[three knocks, far away, to the left]"), for players who cannot hear the game or play without
 * sound. Audio reports every meaningful sound here; the Game draws the last few at the top of the screen when the
 * "Sound captions" option is on.
 */
public final class Captions {
    private Captions() {}

    private static final class Line {
        final String text; double t;
        Line(String text, double t) { this.text = text; this.t = t; }
    }
    private static final List<Line> lines = new ArrayList<>();
    private static final double SHOW = 2.8;

    /** A sound was played. key is the caption text key ("cap.knock"); pan is -1 (left) .. 1 (right). */
    public static synchronized void add(String key, double pan) {
        String dir = pan < -0.35 ? Text.get("cap.dir.left") : (pan > 0.35 ? Text.get("cap.dir.right") : "");
        String text = Text.get(key, dir);
        for (Line l : lines) if (l.text.equals(text)) { l.t = SHOW; return; }   // the same sound again: keep one line
        lines.add(new Line(text, SHOW));
        while (lines.size() > 3) lines.remove(0);
    }
    public static synchronized void update(double dt) {
        for (int i = lines.size() - 1; i >= 0; i--) { lines.get(i).t -= dt; if (lines.get(i).t <= 0) lines.remove(i); }
    }
    public static synchronized void clear() { lines.clear(); }
    /** The captions on screen now (for tests). */
    public static synchronized List<String> current() {
        List<String> out = new ArrayList<>();
        for (Line l : lines) out.add(l.text);
        return out;
    }
    public static synchronized void render(Graphics2D g) {
        if (!Settings.captions || lines.isEmpty()) return;
        g.setFont(Fx.SMALL);
        int y = 12;
        for (Line l : lines) {
            int a = (int) (255 * Math.min(1, l.t / 0.5));
            int w = (int) Fx.width(g, l.text) + 8;
            g.setColor(new Color(0, 0, 0, Math.min(170, a))); g.fillRect(160 - w / 2, y - 8, w, 11);
            Fx.textC(g, l.text, 160, y, new Color(240, 232, 255, a));
            y += 11;
        }
    }
}
