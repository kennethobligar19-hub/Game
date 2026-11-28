package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** A choice prompt with two or more options. The box grows to fit its text and stays centred. */
public class ChoiceBox {
    private final String prompt;
    private final String[] options;
    private final IntConsumer callback;
    private int sel;
    private boolean done;

    public ChoiceBox(String prompt, String[] options, IntConsumer callback) { this.prompt = prompt; this.options = options; this.callback = callback; }
    public boolean done() { return done; }
    public int optionCount() { return options.length; }

    public void update(Input in) {
        if (in.tapUp() || in.tapLeft()) sel = (sel + options.length - 1) % options.length;
        if (in.tapDown() || in.tapRight()) sel = (sel + 1) % options.length;
        if (in.tapAct()) { done = true; callback.accept(sel); }
    }
    public void render(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 150)); g.fillRect(0, 0, 320, 180);
        List<String> pl = Fx.wrap(g, prompt, 256);
        List<List<String>> ol = new ArrayList<>();
        int lines = pl.size();
        for (String o : options) { List<String> w = Fx.wrap(g, o, 240); ol.add(w); lines += w.size(); }
        int h = 22 + lines * 10 + 6 + options.length * 4;
        int top = Math.max(4, 90 - h / 2);
        Fx.panel(g, 20, top, 280, h);
        int y = top + 16;
        for (String l : pl) { Fx.text(g, l, 32, y, Color.WHITE); y += 10; }
        y += 6;
        for (int i = 0; i < options.length; i++) {
            Color c = i == sel ? Fx.GOLD : new Color(0x9a90b0);
            Fx.text(g, i == sel ? ">" : " ", 30, y, c);
            for (String l : ol.get(i)) { Fx.text(g, l, 40, y, c); y += 10; }
            y += 4;
        }
    }
}
