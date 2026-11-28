package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.core.Text;
import tuktok.model.GameState;
import tuktok.model.SaveManager;
import tuktok.story.ChapterStart;

import java.awt.Color;
import java.awt.Graphics2D;

/** Chapter select, unlocked after finishing the game once. Starting a chapter begins a new game (with new puzzles). */
public class ChapterSelectScene extends Scene {
    private int sel;

    @Override public boolean transparent() { return true; }

    @Override public void update(double dt, Input in) {
        if (in.tapBack()) { game.pop(); return; }
        if (in.tapUp()) sel = (sel + ChapterStart.COUNT - 1) % ChapterStart.COUNT;
        if (in.tapDown()) sel = (sel + 1) % ChapterStart.COUNT;
        if (in.tapAct()) {
            SaveManager.delete();
            GameState st = ChapterStart.build(sel + 1, new java.util.Random().nextLong());
            game.transition(() -> game.replace(new PlayScene(st)));
        }
    }
    @Override public void render(Graphics2D g, int w, int h) {
        g.setColor(new Color(0, 0, 0, 200)); g.fillRect(0, 0, w, h);
        Fx.panel(g, 40, 10, 240, 160);
        Fx.textC(g, Text.get("chsel.title"), 160, 26, Fx.GOLD);
        for (int i = 0; i < ChapterStart.COUNT; i++) {
            boolean on = i == sel;
            Fx.text(g, (on ? "> " : "  ") + (i + 1) + ".  " + ChapterStart.title(i + 1), 56, 44 + i * 12, on ? Fx.GOLD : Color.WHITE);
        }
        Fx.textC(g, Text.get("chsel.note"), 160, 150, new Color(0xb8aed0));
        Fx.textC(g, Text.get("chsel.keys"), 160, 162, new Color(0x8a7ea0));
    }
}
