package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.core.Text;
import tuktok.model.GameState;
import tuktok.model.Progress;
import tuktok.model.SaveManager;
import tuktok.story.Cutscenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Title menu. A content notice comes before a new game. After finishing once, chapter select and the memory
 * gallery appear, along with the endings found and the best time.
 */
public class TitleScene extends Scene {
    private final List<String> items = new ArrayList<>();
    private int sel;
    private double t;
    private boolean notice;

    @Override protected void onEnter() {
        game.audio.setRain(true); game.audio.startLoops(); game.audio.setMood(tuktok.core.Mood.TITLE, 0.3); game.audio.setDread(0.3);
        if (SaveManager.exists()) items.add("continue");
        items.add("new");
        if (Progress.finished) { items.add("chapters"); items.add("memories"); }
        items.add("options");
        items.add("quit");
    }
    @Override public void update(double dt, Input in) {
        t += dt;
        if (notice) {
            if (in.tapBack()) notice = false;
            if (in.tapAct()) startNew();
            return;
        }
        if (in.tapUp()) sel = (sel + items.size() - 1) % items.size();
        if (in.tapDown()) sel = (sel + 1) % items.size();
        if (in.tapAct()) {
            String it = items.get(sel);
            if (it.equals("continue")) {
                GameState st = SaveManager.load();
                if (st != null) game.transition(() -> game.replace(new RecapScene(st)));
            } else if (it.equals("new")) notice = true;
            else if (it.equals("chapters")) game.push(new ChapterSelectScene());
            else if (it.equals("memories")) game.push(new MemoriesScene());
            else if (it.equals("options")) game.push(new OptionsScene());
            else System.exit(0);
        }
    }
    private void startNew() {
        SaveManager.delete();
        GameState st = new GameState();
        game.transition(() -> game.replace(new CutsceneScene(Cutscenes.opening(), () -> game.replace(new PlayScene(st)))));
    }
    @Override public void render(Graphics2D g, int w, int h) {
        Backdrops.paint("rain", g, t);
        if (notice) {
            g.setColor(new Color(0, 0, 0, 215)); g.fillRect(0, 0, w, h);
            Fx.panel(g, 20, 18, 280, 144);
            Fx.textC(g, Text.get("menu.notice.title"), 160, 36, Fx.GOLD);
            int y = 52;
            for (String l : Fx.wrap(g, Text.get("menu.notice"), 252)) { Fx.text(g, l, 34, y, Color.WHITE); y += 11; }
            Fx.textC(g, Text.get("menu.notice.keys"), 160, 152, new Color(0xa89cc0));
            return;
        }
        int j = (int) (t * 20) % 40 == 0 ? 1 : 0;
        g.setFont(Fx.BIG);
        Fx.textC(g, Text.get("menu.title"), 160 + 1, 40 + j, new Color(0xff5aa8));
        Fx.textC(g, Text.get("menu.title"), 160, 39, Fx.GOLD);
        g.setFont(Fx.MID);
        Fx.textC(g, Text.get("menu.subtitle"), 160, 56, Fx.PALE);
        g.setFont(Fx.SMALL);
        int boxW = 130, top = 150 - 12 * items.size() - 8;
        g.setColor(new Color(0, 0, 0, 170)); g.fillRect(160 - boxW / 2, top, boxW, 12 * items.size() + 10);
        for (int i = 0; i < items.size(); i++) Fx.textC(g, (i == sel ? "> " : "  ") + Text.get("menu." + items.get(i)), 160, top + 13 + i * 12, i == sel ? Fx.GOLD : Color.WHITE);
        if (Progress.finished) {
            String stats = Text.get("menu.endings", Progress.endings.size(), 3);
            if (Progress.bestTime > 0) stats += "     " + Text.get("menu.best", GameState.clock(Progress.bestTime));
            Fx.textC(g, stats, 160, 162, new Color(0xc8b8e0));
        }
        Fx.textC(g, Text.get("menu.footer"), 160, 174, new Color(0x8a7ea0));
    }
}
