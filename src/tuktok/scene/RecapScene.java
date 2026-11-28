package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.core.Text;
import tuktok.model.GameState;
import tuktok.model.MemoryFragment;
import tuktok.story.Chapter;
import tuktok.story.Story;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** "Previously...": a short reminder of where you were, shown when you continue a saved game. */
public class RecapScene extends Scene {
    private final GameState state;
    private double t;

    public RecapScene(GameState state) { this.state = state; }

    @Override public void update(double dt, Input in) {
        t += dt;
        if (t > 0.4 && (in.tapAct() || in.tapBack())) game.transition(() -> game.replace(new PlayScene(state)));
    }
    @Override public void render(Graphics2D g, int w, int h) {
        Backdrops.paint(state.chapter() == 0 || state.has("boss_done") ? "rain" : "glow", g, t);
        g.setColor(new Color(0, 0, 0, 190)); g.fillRect(0, 0, w, h);
        Fx.panel(g, 24, 18, 272, 144);
        Chapter ch = new Story().current(state);
        Fx.textC(g, Text.get("recap.title"), 160, 34, Fx.PINK);
        g.setFont(Fx.MID);
        Fx.textC(g, ch.number() == 0 ? ch.title() : Text.get("recap.chapter", ch.number(), ch.title()), 160, 50, Fx.GOLD);
        g.setFont(Fx.SMALL);
        int y = 66;
        List<MemoryFragment> found = state.fragments();
        String memories = found.isEmpty() ? Text.get("recap.no_memories")
                : Text.get("recap.memories", found.size(), found.get(found.size() - 1).title());
        for (String l : Fx.wrap(g, memories, 248)) { Fx.text(g, l, 36, y, new Color(0xe0d8ec)); y += 10; }
        y += 4;
        Fx.text(g, Text.get("recap.goal"), 36, y, Fx.GOLD); y += 10;
        for (String l : Fx.wrap(g, ch.objective(state), 248)) { if (y > 140) break; Fx.text(g, l, 36, y, new Color(0xe0d8ec)); y += 10; }
        Fx.textC(g, Text.get("recap.time", GameState.clock(state.playTime())), 160, 148, new Color(0x9a90b0));
        if ((int) (t * 2) % 2 == 0) Fx.textC(g, Text.get("recap.keys"), 160, 174, Fx.GOLD);
    }
}
