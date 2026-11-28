package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.core.Settings;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** A sequence of narrated beats over painted backdrops. */
public class CutsceneScene extends Scene {
    public static final class Beat {
        final String backdrop, text, sfx;
        public Beat(String backdrop, String text, String sfx) { this.backdrop = backdrop; this.text = text; this.sfx = sfx; }
        public String text() { return text; }
        public String backdrop() { return backdrop; }
    }
    private final List<Beat> beats;
    private final Runnable onFinish;
    private int i;
    private double t, typed;
    private boolean leaving;

    public CutsceneScene(List<Beat> beats, Runnable onFinish) { this.beats = beats; this.onFinish = onFinish; }

    @Override protected void onEnter() { game.audio.startLoops(); game.audio.setDread(0.4); play(); }
    private void play() {
        typed = 0;
        game.audio.setRain(beats.get(i).backdrop.equals("rain"));      // rain only while the picture shows rain
        switch (beats.get(i).backdrop) {                                // and the score follows the picture
            case "rain": game.audio.setMood(tuktok.core.Mood.PRESENT, 0.3); break;
            case "strobe": case "knock": game.audio.setMood(tuktok.core.Mood.DREAD, 0.6); break;
            case "dust": game.audio.setMood(tuktok.core.Mood.DREAD, 0.3); break;
            case "glow": game.audio.setMood(tuktok.core.Mood.PAST, 0.1); break;
            case "warm": game.audio.setMood(tuktok.core.Mood.HOPE, 0.5); break;
            case "dawn": game.audio.setMood(tuktok.core.Mood.HOPE, 0.7); break;
            default: game.audio.setMood(tuktok.core.Mood.SILENT, 0); break;
        }
        String s = beats.get(i).sfx;
        if (s == null) return;
        switch (s) {
            case "knock": game.audio.knock(); break;
            case "bang": game.audio.bang(); game.flash(Color.WHITE, 0.4); game.shake(3, 0.4); break;
            case "thunder": game.audio.thunder(); break;
            case "glitch": game.audio.glitch(); break;
            case "heart": game.audio.heart(); break;
            default: break;
        }
    }
    @Override public void update(double dt, Input in) {
        t += dt; typed += dt * Settings.textCps(38);
        if (leaving) return;
        if (in.tapAct()) {
            int len = beats.get(i).text.length();
            if (typed < len) typed = len;
            else if (++i >= beats.size()) { leaving = true; game.transition(onFinish); }
            else play();
        }
    }
    @Override public void render(Graphics2D g, int w, int h) {
        Beat b = beats.get(Math.min(i, beats.size() - 1));
        Backdrops.paint(b.backdrop, g, t);
        g.setColor(new Color(0, 0, 0, 170)); g.fillRect(0, 132, 320, 48);
        int left = (int) typed, y = 146;
        for (String l : Fx.wrap(g, b.text, 290)) {
            if (left <= 0) break;
            Fx.text(g, l.substring(0, Math.min(l.length(), left)), 15, y, new Color(0xe8e0f0));
            left -= l.length() + 1; y += 11;
        }
        if (typed >= b.text.length() && (int) (t * 2) % 2 == 0) Fx.text(g, "E", 300, 174, Fx.GOLD);
    }
}
