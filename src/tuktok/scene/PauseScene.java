package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.core.Text;

import java.awt.Color;
import java.awt.Graphics2D;

/** Pause overlay: resume, toggle sound, or save and quit to title. */
public class PauseScene extends Scene {
    private final Runnable saveAndQuit;
    private int sel;

    public PauseScene(Runnable saveAndQuit) { this.saveAndQuit = saveAndQuit; }
    @Override public boolean transparent() { return true; }

    @Override public void update(double dt, Input in) {
        if (in.tapBack()) { game.pop(); return; }
        if (in.tapUp()) sel = (sel + 3) % 4;
        if (in.tapDown()) sel = (sel + 1) % 4;
        if (in.tapAct()) {
            if (sel == 0) game.pop();
            else if (sel == 1) game.push(new OptionsScene());
            else if (sel == 2) game.audio.toggleMute();
            else { game.pop(); saveAndQuit.run(); }
        }
    }
    @Override public void render(Graphics2D g, int w, int h) {
        g.setColor(new Color(0, 0, 0, 170)); g.fillRect(0, 0, w, h);
        Fx.panel(g, 80, 40, 160, 96);
        Fx.textC(g, Text.get("pause.title"), 160, 58, Fx.GOLD);
        String[] o = {Text.get("pause.resume"), Text.get("pause.options"), game.audio.isMuted() ? Text.get("pause.sound_off") : Text.get("pause.sound_on"), Text.get("pause.quit")};
        for (int i = 0; i < 4; i++) Fx.textC(g, (i == sel ? "> " : "") + o[i], 160, 80 + i * 14, i == sel ? Fx.GOLD : Color.WHITE);
    }
}
