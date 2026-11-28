package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.core.Text;
import tuktok.model.MemoryFragment;
import tuktok.ds.MergeSort;
import tuktok.model.Fragments;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Arrays;
import java.util.List;

/** The memory gallery (unlocked after finishing): the six memories in the order they happened, with their paintings. */
public class MemoriesScene extends Scene {
    private final List<MemoryFragment> order = MergeSort.sort(Arrays.asList(Fragments.ALL));
    private int i;
    private double t;

    @Override public void update(double dt, Input in) {
        t += dt;
        if (in.tapBack() || in.tapAct()) { game.pop(); return; }
        if (in.tapLeft()) { i = (i + order.size() - 1) % order.size(); t = 0; }
        if (in.tapRight()) { i = (i + 1) % order.size(); t = 0; }
    }
    @Override public void render(Graphics2D g, int w, int h) {
        g.setColor(new Color(0x0a0612)); g.fillRect(0, 0, w, h);
        MemoryFragment f = order.get(i);
        Vignettes.paint(g, f.id(), Math.min(t, 3.5));       // the last memory goes dark later; the gallery stops before that
        Fx.textC(g, (i + 1) + " / " + order.size() + "   -   " + f.timeHint().toUpperCase(), 160, 10, Fx.PINK);
        g.setFont(Fx.MID);
        Fx.textC(g, f.title(), 160, 128, Fx.GOLD);
        g.setFont(Fx.SMALL);
        int y = 141;
        for (String l : Fx.wrap(g, f.text(), 292)) { Fx.textC(g, l, 160, y, new Color(0xe0d8ec)); y += 10; }
        Fx.textC(g, Text.get("gallery.keys"), 160, 176, new Color(0x8a7ea0));
    }
}
