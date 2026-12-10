package game.ui.views;

import game.media.Sound;
import game.puzzle.dots.Board;
import game.puzzle.dots.GameObject.PegColor;
import game.puzzle.dots.PegPuzzle;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.*;
import java.awt.event.KeyEvent;



/**
 * The dots puzzle: three hubs, each turning the ring of six pegs around it; neighbouring hubs share a centre peg.
 * Click the left or right arrow on a hub to turn it the other way or this way (or Up/Down to pick a hub, Left/Right or
 * E to turn it). R starts again. Match the clue case from the office safe: centre and left pegs orange, right pegs blue.
 */
public final class PegPuzzleView implements View {
    private static final int W = Screen.PAGE_W;
    private static final int CX = 144, SIDE = 26;
    private static final int[] HY = {44, 92, 140};
    private static final Color INK = Pal.c(0xc8b89c);

    private final PegPuzzle puzzle;
    private int cur; private final Note note = new Note(); private double t; private boolean done;

    public PegPuzzleView(PegPuzzle puzzle) { this.puzzle = puzzle; }
    @Override public boolean done() { return done; }
    private void say(String m) { note.say(m, 2.6); }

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
        Sound.play("peg_click");
        if (puzzle.solved()) { Sound.play("painting_open"); say("Click. The pegs match, and the picture swings open."); }
    }

    @Override public void update(double dt, Input in) {
        t += dt; note.tick(dt);
        if (in.tapBack()) { done = true; return; }
        if (in.tapped(KeyEvent.VK_UP) || in.tapped(KeyEvent.VK_W)) cur = (cur + 2) % 3;
        if (in.tapped(KeyEvent.VK_DOWN) || in.tapped(KeyEvent.VK_S)) cur = (cur + 1) % 3;
        if (in.tapLeft()) turn(cur, false);
        if (in.tapRight() || in.tapAct()) turn(cur, true);
        if (in.tapped(KeyEvent.VK_R) && !puzzle.solved()) { puzzle.reset(); Sound.play("peg_reset"); say("The pegs go back to how they started."); }
        if (in.clicked()) for (int h = 0; h < 3; h++) {
            if (ccw(h).contains(in.mx(), in.my())) { cur = h; turn(h, false); }
            else if (cw(h).contains(in.mx(), in.my())) { cur = h; turn(h, true); }
        }
    }

    @Override public void render(Graphics2D g) {
        Backdrop.draw(g, Backdrop.OFFICE);
        Sprites.draw(g, "nodes_board", CX - 68, 0);
        g.setFont(Fx.SMALL);
        Board b = puzzle.board();
        // hubs and the lines to the pegs they turn
        for (int h = 0; h < 3; h++) {
            g.setColor(Pal.c(0x8a6a44)); g.setStroke(new BasicStroke(2f));
            int[] ring = {h, 10 + 2 * h, 11 + 2 * h, h + 1, 5 + 2 * h, 4 + 2 * h};
            for (int p : ring) g.drawLine(CX, HY[h], peg(p).x, peg(p).y);
            g.setStroke(new BasicStroke(1f));
            Sprites.draw(g, h == cur ? "nodes_hub_on" : "nodes_hub", CX - 20, HY[h] - 20);
        }
        for (int i = 0; i < Board.PEGS; i++) {
            Point p = peg(i);
            Sprites.draw(g, b.colorOf(i) == PegColor.ORANGE ? "nodes_peg_orange" : "nodes_peg_blue", p.x - 7, p.y - 7);
        }
        g.setColor(Pal.DARK); g.fillRect(3, 3, 76, 38); g.fillRect(W - 73, 3, 70, 42);      // plain boxes behind the words, so the bookshelves do not clutter them
        Fx.text(g, "Turn the hubs.", 6, 14, INK);
        Fx.text(g, "Make the dots", 6, 26, INK);
        Fx.text(g, "match the case.", 6, 36, INK);
        Fx.text(g, "Moves: " + puzzle.moves(), W - 70, 14, INK);
        Fx.text(g, "R: start over", W - 70, 26, INK);
        Fx.text(g, "Esc: back", W - 70, 38, INK);
        if (puzzle.solved()) Fx.textC(g, "SOLVED", W / 2.0 + 90, 100 + (int) (Math.sin(t * 4) * 2), Fx.GOLD);
        note.draw(g, W);
    }
}
