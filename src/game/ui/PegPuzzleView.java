package game.ui;

import game.ui.Fx;
import game.ui.Input;
import game.puzzle.Inventory;
import game.puzzle.dots.Board;
import game.puzzle.dots.PegColor;
import game.puzzle.dots.PegPuzzle;

import java.awt.*;
import java.awt.event.KeyEvent;

/**
 * The dots puzzle: three hubs, each turning the ring of six pegs around it; neighbouring hubs share a centre peg.
 * Click the left or right arrow on a hub to turn it the other way or this way (or Up/Down to pick a hub, Left/Right or
 * E to turn it). R starts again. Match the clue case from the office safe: centre and left pegs orange, right pegs blue.
 */
public final class PegPuzzleView implements View {
    private static final int W = Screen.PAGE_W, H = Screen.PAGE_H;
    private static final int CX = 144, SIDE = 26;
    private static final int[] HY = {44, 92, 140};
    private static final Color ORANGE = Pal.c(0xc9a15a), BLUE = Pal.c(0x475a5c), OUT = Pal.c(0x2a1e24), INK = Pal.c(0xc8b89c);

    private final PegPuzzle puzzle; private final Inventory inv;
    private int cur; private String msg; private double msgT, t; private boolean done;

    public PegPuzzleView(PegPuzzle puzzle, Inventory inv) { this.puzzle = puzzle; this.inv = inv; }
    @Override public boolean done() { return done; }
    private void say(String m) { msg = m; msgT = 2.6; }

    private static Point peg(int i) {
        if (i < 4) return new Point(CX, HY[0] - 24 + 48 * i);
        int k = (i - 4) % 6, h = k / 2, y = HY[h] + (k % 2 == 0 ? -12 : 12);
        return new Point(i < 10 ? CX - SIDE : CX + SIDE, y);
    }
    private static Rectangle ccw(int h) { return new Rectangle(CX - 17, HY[h] - 8, 16, 16); }
    private static Rectangle cw(int h) { return new Rectangle(CX + 1, HY[h] - 8, 16, 16); }

    private void turn(int hub, boolean clockwise) {
        if (puzzle.solved()) return;
        puzzle.rotate(hub, clockwise);
        if (puzzle.solved()) { inv.addNote("Dots puzzle solved: the picture swung open on a hidden vault."); say("Click. The pegs match, and the picture swings open."); }
    }

    @Override public void update(double dt, Input in) {
        t += dt; if (msgT > 0) msgT -= dt;
        if (in.tapBack()) { done = true; return; }
        if (in.tapped(KeyEvent.VK_UP) || in.tapped(KeyEvent.VK_W)) cur = (cur + 2) % 3;
        if (in.tapped(KeyEvent.VK_DOWN) || in.tapped(KeyEvent.VK_S)) cur = (cur + 1) % 3;
        if (in.tapLeft()) turn(cur, false);
        if (in.tapRight() || in.tapAct()) turn(cur, true);
        if (in.tapped(KeyEvent.VK_R) && !puzzle.solved()) { puzzle.reset(); say("The pegs go back to how they started."); }
        if (in.clicked()) for (int h = 0; h < 3; h++) {
            if (ccw(h).contains(in.mx(), in.my())) { cur = h; turn(h, false); }
            else if (cw(h).contains(in.mx(), in.my())) { cur = h; turn(h, true); }
        }
    }

    @Override public void render(Graphics2D g) {
        Backdrop.draw(g, Backdrop.OFFICE);
        g.setColor(Pal.c(0x6a5020)); g.fillRect(CX - 68, 0, 136, 180);
        g.setColor(Pal.c(0xc8a850)); g.fillRect(CX - 65, 2, 130, 176);
        g.setColor(Pal.c(0xc8a874)); g.fillRoundRect(CX - 62, 4, 124, 172, 10, 10);
        g.setColor(Pal.c(0xb89864)); g.drawRoundRect(CX - 62, 4, 123, 171, 10, 10);
        g.setFont(Fx.SMALL);
        Board b = puzzle.board();
        // hubs and the lines to the pegs they turn
        for (int h = 0; h < 3; h++) {
            g.setColor(Pal.c(0x8a6a44)); g.setStroke(new BasicStroke(2f));
            int[] ring = {h, 10 + 2 * h, 11 + 2 * h, h + 1, 5 + 2 * h, 4 + 2 * h};
            for (int p : ring) g.drawLine(CX, HY[h], peg(p).x, peg(p).y);
            g.setStroke(new BasicStroke(1f));
            g.setColor(OUT); g.fillOval(CX - 17, HY[h] - 17, 34, 34);
            g.setColor(h == cur ? Pal.c(0x6a5a50) : Pal.c(0x4a3a34)); g.fillOval(CX - 15, HY[h] - 15, 30, 30);
            if (h == cur) { g.setColor(Fx.GOLD); g.drawOval(CX - 19, HY[h] - 19, 38, 38); }
            arrow(g, ccw(h), true); arrow(g, cw(h), false);
        }
        for (int i = 0; i < Board.PEGS; i++) {
            Point p = peg(i);
            g.setColor(OUT); g.fillOval(p.x - 7, p.y - 7, 14, 14);
            g.setColor(b.colorOf(i) == PegColor.ORANGE ? ORANGE : BLUE); g.fillOval(p.x - 6, p.y - 6, 12, 12);
            g.setColor(Pal.LIGHT); g.fillRect(p.x - 3, p.y - 4, 3, 2);
        }
        g.setColor(Pal.DARK); g.fillRect(3, 3, 76, 38); g.fillRect(W - 73, 3, 70, 42);      // plain boxes behind the words, so the bookshelves do not clutter them
        Fx.text(g, "Turn the hubs.", 6, 14, INK);
        Fx.text(g, "Make the dots", 6, 26, INK);
        Fx.text(g, "match the case.", 6, 36, INK);
        Fx.text(g, "Moves: " + puzzle.moves(), W - 70, 14, INK);
        Fx.text(g, "R: start over", W - 70, 26, INK);
        Fx.text(g, "Esc: back", W - 70, 38, INK);
        if (puzzle.solved()) Fx.textC(g, "SOLVED", W / 2.0 + 90, 100 + (int) (Math.sin(t * 4) * 2), Fx.GOLD);
        if (msgT > 0 && msg != null) Fx.textWrapC(g, msg, W / 2.0, 177, W - 16, true, Pal.LIGHT);
    }

    private void arrow(Graphics2D g, Rectangle r, boolean left) {
        int cx = r.x + r.width / 2, cy = r.y + r.height / 2;
        g.setColor(Pal.LIGHT);
        if (left) g.fillPolygon(new int[]{cx + 3, cx + 3, cx - 3}, new int[]{cy - 5, cy + 5, cy}, 3);
        else g.fillPolygon(new int[]{cx - 3, cx - 3, cx + 3}, new int[]{cy - 5, cy + 5, cy}, 3);
    }
}
