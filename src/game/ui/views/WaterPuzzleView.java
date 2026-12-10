package game.ui.views;

import game.items.Inventory;
import game.items.Items;
import game.media.Sound;
import game.puzzle.WaterPuzzle;
import game.ui.Icons;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.*;



/**
 * The water puzzle screen: just the three kitchen vessels on the counter, filled as in the reference picture.
 * Click a vessel (or move with the arrows and press E), then a second vessel to pour the first into it. Get exactly 8
 * into the pitcher; a key then appears on the counter, and the player has to take it (it is not handed over automatically).
 */
public final class WaterPuzzleView implements View {
    private static final int W = Screen.PAGE_W, BASE = 142;
    private static final double U = 5;                         // pixels per unit of water
    private static final int[] CX = {88, 148, 204};            // vessel centres
    private static final int KEY = 3;
    private static final String[] SPRITE = {"pitcher", "mug", "pot"};
    private static final int[][] CORNERS = {{2, 1}, {3, 2, 1}, {7, 5, 3, 2, 1, 1}};   // as drawn in the sprites
    private static final Rectangle KEY_R = new Rectangle(20, 144, 24, 20);
    private static final Color WATER = Pal.c(0x2b3a3d), WATER_LIT = Pal.c(0x475a5c), WATER_TOP = Pal.c(0x6d8283), MARK = Pal.c(0x592f2f);

    private final WaterPuzzle puzzle;
    private final Inventory inv;
    private int sel = -1, cur = 0;
    private double mx0 = -1, my0 = -1, t;
    private final Note note = new Note();
    private boolean done;

    public WaterPuzzleView(WaterPuzzle puzzle, Inventory inv) { this.puzzle = puzzle; this.inv = inv; }

    public boolean done() { return done; }
    private void say(String m) { note.say(m, 2.6); }

    private Rectangle rect(int target) {
        switch (target) {
            case 0: return new Rectangle(CX[0] - 24, BASE - 74, 48, 74);
            case 1: return new Rectangle(CX[1] - 20, BASE - 36, 40, 36);
            case 2: return new Rectangle(CX[2] - 28, BASE - 42, 56, 42);
            default: return KEY_R;
        }
    }
    private int targets() { return puzzle.keyAvailable() ? 4 : 3; }
    private int hit(double x, double y) {
        for (int i = targets() - 1; i >= 0; i--) if (rect(i).contains(x, y)) return i;
        return -1;
    }

    public void update(double dt, Input in) {
        t += dt; note.tick(dt);
        if (in.tapBack()) { done = true; return; }
        if (in.mx() != mx0 || in.my() != my0) { mx0 = in.mx(); my0 = in.my(); int h = hit(mx0, my0); if (h >= 0) cur = h; }
        if (in.tapLeft()) cur = (cur + targets() - 1) % targets();
        if (in.tapRight()) cur = (cur + 1) % targets();
        if (cur >= targets()) cur = 0;
        if (in.clicked()) { int h = hit(in.mx(), in.my()); if (h >= 0) { cur = h; act(h); } }
        else if (in.tapAct()) act(cur);
    }

    private void act(int target) {
        if (target < 3) {
            if (sel < 0) { sel = target; Sound.play("vessel_set"); return; }
            if (sel == target) { sel = -1; Sound.play("vessel_set"); return; }
            int n = puzzle.pour(sel, target);
            Sound.play(n > 0 ? "water_pour" : "water_slosh");
            String from = WaterPuzzle.NAMES[sel].toLowerCase(), to = WaterPuzzle.NAMES[target].toLowerCase();
            say(n > 0 ? "You pour " + n + " from the " + from + " into the " + to + "." : puzzle.level(sel) == 0 ? "The " + from + " is empty." : "The " + to + " is full.");
            sel = -1;
            if (puzzle.keyAvailable()) say("Exactly 8. Something clicks and a key drops onto the table.");
        } else if (target == KEY && puzzle.keyAvailable()) {
            puzzle.takeKey(); inv.add(Items.OFFICE_KEY); Sound.play("key_pickup"); say("You take the office key.");
        }
    }

    public void render(Graphics2D g) {
        Backdrop.draw(g, Backdrop.KITCHEN);                       // the kitchen wall, cabinets and the table top
        g.setFont(Fx.SMALL);
        // the goal, written on the light wall beside the pitcher: an arrow and the number, thick and in the darkest ink so they read
        g.setColor(Pal.OUTLINE);
        g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc(112, 66, 14, 14, 20, 200);
        g.drawLine(113, 76, 110, 71); g.drawLine(113, 76, 118, 75);
        g.setStroke(new BasicStroke(1f));
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 18));
        g.drawString(String.valueOf(WaterPuzzle.TARGET), 126, 70);
        g.setFont(Fx.SMALL);
        // vessels
        drawVessel(g, 0); drawVessel(g, 1); drawVessel(g, 2);
        // the key, once the puzzle is solved
        if (puzzle.keyAvailable()) {
            double bob = Math.sin(t * 4) * 1.5;
            g.drawImage(Icons.img(Items.OFFICE_KEY.icon), KEY_R.x + 4, KEY_R.y + 2 + (int) bob, null);
        }
        // the arrow over the chosen vessel (gold, edged in dark, like the cursor) and the keyboard cursor
        if (sel >= 0) {
            Rectangle r = rect(sel); int ax = r.x + r.width / 2, ay = r.y - 10 + (int) (Math.sin(t * 6) * 2);
            int[] xs = {ax - 7, ax + 7, ax}, ys = {ay, ay, ay + 8};
            g.setColor(Fx.GOLD); g.fillPolygon(xs, ys, 3);
            g.setColor(Pal.OUTLINE); g.drawPolygon(xs, ys, 3);
        }
        Rectangle c = rect(cur);
        g.setColor(Fx.GOLD);
        int k = 3;
        for (int i = 0; i < 2; i++) {          // corner brackets
            int x0 = i == 0 ? c.x - 2 : c.x + c.width + 2, dx = i == 0 ? k : -k;
            g.drawLine(x0, c.y - 2, x0 + dx, c.y - 2); g.drawLine(x0, c.y - 2, x0, c.y - 2 + k);
            g.drawLine(x0, c.y + c.height + 2, x0 + dx, c.y + c.height + 2); g.drawLine(x0, c.y + c.height + 2, x0, c.y + c.height + 2 - k);
        }
        Fx.text(g, "Click a vessel, then another to pour", 6, 12, Pal.LIGHT);
        Fx.escHint(g, W, 25, Pal.LIGHT);
        note.draw(g, W);
    }

    /** One vessel (0 = pitcher, 1 = mug, 2 = pot): glass, water, unit marks and its label. */
    private void drawVessel(Graphics2D g, int i) {
        int cap = WaterPuzzle.CAP[i], cx = CX[i];
        int bodyH = (int) (cap * U) + 6, bw = i == 0 ? 40 : (i == 1 ? 36 : 48);
        int x = cx - bw / 2, top = BASE - bodyH;
        Sprites.draw(g, "vessel_" + SPRITE[i] + "_back", cx - 36, BASE - 74);
        int wh = (int) Math.round(puzzle.level(i) * U), wTop = BASE - 3 - wh;
        if (wh > 0) drawWater(g, i, x, top, bw, bodyH, wTop);
        Sprites.draw(g, "vessel_" + SPRITE[i] + "_front", cx - 36, BASE - 74);
        drawMarks(g, x, cap, wTop, wh > 0);
        String s = puzzle.level(i) + "/" + cap;                       // how much is in it
        Fx.text(g, s, cx - Fx.width(g, s) / 2, BASE + 12, Pal.c(0xf0e6d8));
        Fx.text(g, WaterPuzzle.NAMES[i], cx - Fx.width(g, WaterPuzzle.NAMES[i]) / 2, BASE + 22, Pal.c(0xc8b89c));
    }

    /** The water, row by row inside the vessel's stepped corners, so it fills the sprite pixel for pixel. */
    private void drawWater(Graphics2D g, int i, int x, int top, int bw, int bodyH, int wTop) {
        for (int y = Math.max(top, wTop); y < top + bodyH; y++) {
            int k = Math.min(y - top, top + bodyH - 1 - y), in = k < CORNERS[i].length ? CORNERS[i][k] : 0;
            g.setColor(y == wTop ? WATER_TOP : WATER); g.fillRect(x + in, y, bw - 2 * in, 1);
            if (y > wTop + 1) { g.setColor(WATER_LIT); g.fillRect(x + in + 5, y, 2, 1); }
        }
    }

    /** One mark per unit, and the number at the top mark (light where they are over the water). */
    private void drawMarks(Graphics2D g, int x, int cap, int wTop, boolean hasWater) {
        g.setFont(Fx.TINY);
        for (int k = 1; k <= cap; k++) {
            int y = BASE - 3 - (int) (k * U);
            g.setColor(y >= wTop && hasWater ? Pal.LIGHT : MARK); g.fillRect(x + 5, y, k % 5 == 0 || k == cap ? 9 : 5, 1);
        }
        int capY = BASE - 3 - (int) (cap * U);
        g.setColor(capY >= wTop && hasWater ? Pal.LIGHT : MARK); g.drawString(String.valueOf(cap), x + 16, capY + 4);
        g.setFont(Fx.SMALL);
    }
}
