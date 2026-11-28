package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;
import java.util.function.IntConsumer;

/** A two-option choice prompt. */
public class ChoiceBox {
    private final String prompt, a, b;
    private final IntConsumer callback;
    private int sel;
    private boolean done;

    public ChoiceBox(String prompt, String a, String b, IntConsumer callback) { this.prompt = prompt; this.a = a; this.b = b; this.callback = callback; }
    public boolean done() { return done; }

    public void update(Input in) {
        if (in.tapUp() || in.tapDown() || in.tapLeft() || in.tapRight()) sel = 1 - sel;
        if (in.tapAct()) { done = true; callback.accept(sel); }
    }
    public void render(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 150)); g.fillRect(0, 0, 320, 180);
        Fx.panel(g, 20, 40, 280, 100);
        List<String> pl = Fx.wrap(g, prompt, 256);
        int y = 56;
        for (String l : pl) { Fx.text(g, l, 32, y, Color.WHITE); y += 10; }
        String[] opts = {a, b};
        y += 6;
        for (int i = 0; i < 2; i++) {
            List<String> ol = Fx.wrap(g, opts[i], 240);
            Color c = i == sel ? Fx.GOLD : new Color(0x9a90b0);
            Fx.text(g, i == sel ? ">" : " ", 30, y, c);
            for (String l : ol) { Fx.text(g, l, 40, y, c); y += 10; }
            y += 4;
        }
    }
}
