package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.core.Settings;
import tuktok.model.MemoryFragment;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

/** Full-screen flashback shown the moment a memory fragment is recovered. */
public class MemoryFlashScene extends Scene {
    private final MemoryFragment frag;
    private final int count;
    private final Runnable onDone;
    private final Random rnd = new Random();
    private double t;
    private boolean closing;

    public MemoryFlashScene(MemoryFragment frag, int count, Runnable onDone) { this.frag = frag; this.count = count; this.onDone = onDone; }

    @Override protected void onEnter() { game.audio.glitch(); game.audio.heart(); game.flash(Fx.PINK, 0.5); }
    @Override public void update(double dt, Input in) {
        t += dt;
        if (closing) return;
        if (in.tapAct() && t * Settings.textCps(55) >= frag.text().length() + 20) {
            closing = true;
            game.transition(() -> { game.pop(); onDone.run(); });
        }
    }
    @Override public void render(Graphics2D g, int w, int h) {
        g.setColor(new Color(0x0a0612)); g.fillRect(0, 0, w, h);
        Vignettes.paint(g, frag.id(), t);
        if (t < 1.2 && !Settings.calm()) {
            for (int i = 0; i < 7; i++) {
                g.setColor(new Color(255, 90, 168, (int) (110 * (1 - t / 1.2))));
                g.fillRect(40 + rnd.nextInt(30), 14 + rnd.nextInt(100), 120 + rnd.nextInt(120), 1 + rnd.nextInt(3));
            }
        }
        g.setFont(Fx.SMALL);
        Fx.textC(g, "MEMORY FRAGMENT " + count + " / 6   -   " + frag.timeHint().toUpperCase(), 160, 10, Fx.PINK);
        g.setFont(Fx.MID);
        Fx.textC(g, frag.title(), 160, 128, Fx.GOLD);
        g.setFont(Fx.SMALL);
        int left = (int) (t * Settings.textCps(55)), y = 141;
        for (String l : Fx.wrap(g, frag.text(), 292)) {
            if (left <= 0) break;
            Fx.textC(g, l.substring(0, Math.min(l.length(), left)), 160, y, new Color(0xe0d8ec));
            left -= l.length() + 1; y += 10;
        }
        if (t * Settings.textCps(55) >= frag.text().length() + 20 && (int) (t * 2) % 2 == 0) Fx.text(g, "E", 306, 176, Fx.GOLD);
    }
}
