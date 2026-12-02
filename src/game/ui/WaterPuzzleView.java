package game.ui;

import game.ui.Fx;
import game.ui.Input;
import game.ui.Icons;
import game.puzzle.Inventory;
import game.puzzle.Items;
import game.puzzle.WaterPuzzle;

import java.awt.*;

/**
 * The water puzzle screen: just the three kitchen vessels on the counter, filled as in the reference picture.
 * Click a vessel (or move with the arrows and press E), then a second vessel to pour the first into it. Get exactly 8
 * into the pitcher; a key then appears on the counter, and the player has to take it (it is not handed over automatically).
 */
public final class WaterPuzzleView implements View {
    private static final int W = Screen.PAGE_W, H = Screen.PAGE_H, BASE = 142;
    private static final double U = 5;                         // pixels per unit of water
    private static final int[] CX = {88, 148, 204};            // vessel centres
    private static final int KEY = 3;
    private static final Rectangle KEY_R = new Rectangle(20, 144, 24, 20);
    private static final Color WATER = Pal.c(0x2b3a3d), WATER_LIT = Pal.c(0x475a5c), WATER_TOP = Pal.c(0x6d8283), MARK = Pal.c(0x592f2f);
    private static final Font TINY = new Font(Font.MONOSPACED, Font.BOLD, 6);

    private final WaterPuzzle puzzle;
    private final Inventory inv;
    private int sel = -1, cur = 0;
    private double mx0 = -1, my0 = -1, t, msgT;
    private String msg;
    private boolean done;

    public WaterPuzzleView(WaterPuzzle puzzle, Inventory inv) { this.puzzle = puzzle; this.inv = inv; }

    public boolean done() { return done; }
    private void say(String m) { msg = m; msgT = 2.6; }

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
        t += dt; if (msgT > 0) msgT -= dt;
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
            if (sel < 0) { sel = target; return; }
            if (sel == target) { sel = -1; return; }
            int n = puzzle.pour(sel, target);
            String from = WaterPuzzle.NAMES[sel].toLowerCase(), to = WaterPuzzle.NAMES[target].toLowerCase();
            say(n > 0 ? "You pour " + n + " from the " + from + " into the " + to + "." : puzzle.level(sel) == 0 ? "The " + from + " is empty." : "The " + to + " is full.");
            sel = -1;
            if (puzzle.keyAvailable()) say("Exactly 8. Something clicks and a key drops onto the table.");
        } else if (target == KEY && puzzle.keyAvailable()) {
            puzzle.takeKey(); inv.add(Items.OFFICE_KEY); say("You take the office key.");
        }
    }

    public void render(Graphics2D g) {
        Backdrop.draw(g, Backdrop.KITCHEN);                       // the kitchen wall, cabinets and the table top
        g.setFont(Fx.SMALL);
        // the goal, written on the tiles beside the pitcher: an arrow and the number
        g.setColor(Pal.c(0x6a5a50));
        g.setStroke(new BasicStroke(1.5f));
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
        // selection arrow and the keyboard cursor
        if (sel >= 0) {
            Rectangle r = rect(sel); int ax = r.x + r.width / 2, ay = r.y - 8 + (int) (Math.sin(t * 6) * 2);
            g.setColor(Pal.LIGHT); g.fillPolygon(new int[]{ax - 5, ax + 5, ax}, new int[]{ay, ay, ay + 6}, 3);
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
        Fx.text(g, "Esc: back", W - 6 - Fx.width(g, "Esc: back"), 25, Pal.LIGHT);
        if (msgT > 0 && msg != null) Fx.textWrapC(g, msg, W / 2.0, 177, W - 16, true, Pal.LIGHT);
    }

    private void drawVessel(Graphics2D g, int i) {
        int cap = WaterPuzzle.CAP[i], cx = CX[i];
        int bodyH = (int) (cap * U) + 6, bw = i == 0 ? 40 : (i == 1 ? 36 : 48);
        int x = cx - bw / 2, top = BASE - bodyH;
        Color glass = i == 2 ? Pal.c(0x917a70) : Pal.c(0xdfe9ea);   // the pot is light pewter, so the dark water shows in it too
        // outline, handle and neck
        g.setColor(Pal.c(0x2a1e24));
        g.setStroke(new BasicStroke(2f));
        if (i == 0) { g.drawRect(cx - 9, top - 14, 18, 15); g.drawArc(x + bw - 2, top + 8, 12, 24, -90, 180); }
        if (i == 1) g.drawArc(x + bw - 3, top + 6, 11, 16, -90, 180);
        if (i == 2) { g.drawLine(x - 6, top + 10, x, top + 10); g.drawLine(x + bw, top + 10, x + bw + 6, top + 10); }
        g.setStroke(new BasicStroke(1f));
        g.setColor(Pal.c(0x2a1e24)); g.fillRoundRect(x - 1, top - 1, bw + 2, bodyH + 2, i == 2 ? 18 : 8, i == 2 ? 18 : 8);
        if (i == 0) { g.setColor(Pal.c(0x2a1e24)); g.fillRect(cx - 9, top - 14, 18, 16); g.setColor(glass); g.fillRect(cx - 7, top - 12, 14, 14); }
        g.setColor(glass); g.fillRoundRect(x + 1, top + 1, bw - 2, bodyH - 2, i == 2 ? 16 : 6, i == 2 ? 16 : 6);
        if (i != 2) { g.setColor(Pal.c(0xf4fafa)); g.fillRect(x + 4, top + 5, 2, bodyH - 12); }   // shine
        else { g.setColor(Pal.c(0xc0a69a)); g.fillRect(x + 5, top + 1, bw - 10, 2); g.fillRect(x + 2, top + 5, 2, bodyH - 14); }   // rim and shine
        // the water: clipped to the inside of the vessel, so its bottom and sides follow the vessel's curves exactly, with a
        // slightly raised edge at the surface (meniscus). Dark blue-grey from the palette, so it stands out from the light glass.
        int arc = i == 2 ? 16 : 6;
        int wh = (int) Math.round(puzzle.level(i) * U), wTop = BASE - 3 - wh;
        if (wh > 0) {
            Shape oldClip = g.getClip();
            g.clip(new java.awt.geom.RoundRectangle2D.Double(x + 1, top + 1, bw - 2, bodyH - 2, arc, arc));
            g.setColor(WATER); g.fillRect(x, wTop, bw, BASE - wTop + 4);
            g.setColor(WATER_LIT); g.fillRect(x + 3, wTop + 2, 2, bodyH);                // light from the top-left, on the water too
            g.setColor(WATER_TOP); g.fillRect(x, wTop, bw, 1);                           // the surface
            g.fillRect(x + 1, wTop - 1, 2, 1); g.fillRect(x + bw - 3, wTop - 1, 2, 1);   // the edges climb the glass a little
            g.setClip(oldClip);
        }
        // marks, one per unit, and the number at the top mark (light where they are over the water)
        g.setFont(TINY);
        for (int k = 1; k <= cap; k++) {
            int y = BASE - 3 - (int) (k * U);
            g.setColor(y >= wTop && wh > 0 ? Pal.LIGHT : MARK); g.fillRect(x + 5, y, k % 5 == 0 || k == cap ? 9 : 5, 1);
        }
        int capY = BASE - 3 - (int) (cap * U);
        g.setColor(capY >= wTop && wh > 0 ? Pal.LIGHT : MARK); g.drawString(String.valueOf(cap), x + 16, capY + 4);
        g.setFont(Fx.SMALL);
        // how much is in it
        String s = puzzle.level(i) + "/" + cap;
        Fx.text(g, s, cx - Fx.width(g, s) / 2, BASE + 12, Pal.c(0xf0e6d8));
        Fx.text(g, WaterPuzzle.NAMES[i], cx - Fx.width(g, WaterPuzzle.NAMES[i]) / 2, BASE + 22, Pal.c(0xc8b89c));
    }
}
