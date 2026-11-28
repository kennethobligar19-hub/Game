package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.model.GameState;
import tuktok.model.SaveManager;
import tuktok.story.Cutscenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** Title menu with a content notice before a new game begins. */
public class TitleScene extends Scene {
    private final List<String> items = new ArrayList<>();
    private int sel;
    private double t;
    private boolean notice;

    @Override protected void onEnter() {
        game.audio.setRain(true); game.audio.startLoops(); game.audio.setMood(tuktok.core.Mood.TITLE, 0.3); game.audio.setDread(0.3);
        if (SaveManager.exists()) items.add("Continue");
        items.add("New Game");
        items.add("Options");
        items.add("Quit");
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
            if (it.equals("Continue")) {
                GameState st = SaveManager.load();
                if (st != null) game.transition(() -> game.replace(new PlayScene(st)));
            } else if (it.equals("New Game")) notice = true;
            else if (it.equals("Options")) game.push(new OptionsScene());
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
            Fx.panel(g, 24, 28, 272, 124);
            Fx.textC(g, "CONTENT NOTICE", 160, 46, Fx.GOLD);
            String msg = "This is a work of fiction about a family shaped by a wrongful accusation and a killing. It contains themes of grief, fear, violence (not shown graphically), loss, and flashing lights. Please take care of yourself while playing.";
            int y = 62;
            for (String l : Fx.wrap(g, msg, 244)) { Fx.text(g, l, 36, y, Color.WHITE); y += 11; }
            Fx.textC(g, "E: begin       Esc: back", 160, 140, new Color(0xa89cc0));
            return;
        }
        int j = (int) (t * 20) % 40 == 0 ? 1 : 0;
        g.setFont(Fx.BIG);
        Fx.textC(g, "TUKTOK", 160 + 1, 40 + j, new Color(0xff5aa8));
        Fx.textC(g, "TUKTOK", 160, 39, Fx.GOLD);
        g.setFont(Fx.MID);
        Fx.textC(g, "( K N O C K K N O C K )", 160, 56, Fx.PALE);
        g.setFont(Fx.SMALL);
        g.setColor(new Color(0, 0, 0, 170)); g.fillRect(100, 98, 120, 12 * items.size() + 12);
        for (int i = 0; i < items.size(); i++) Fx.textC(g, (i == sel ? "> " : "  ") + items.get(i), 160, 112 + i * 12, i == sel ? Fx.GOLD : Color.WHITE);
        Fx.textC(g, "Arrows/WASD move   E interact   Shift run   Tab journal   M mute", 160, 172, new Color(0x8a7ea0));
    }
}
