package game.ui;

import game.ui.Fx;
import game.ui.Input;
import game.puzzle.radio.ClueFrame;
import game.puzzle.radio.PaperItem;
import game.puzzle.radio.TickLine;

import java.awt.*;

/** A close-up of the bedroom painting: a framed paper with eight lines, four ticks on each, and one tick crossed out per line. */
public final class PaintingView implements View {
    private static final int W = Screen.PAGE_W, H = Screen.PAGE_H;
    private final ClueFrame frame = new ClueFrame();
    private boolean done;

    @Override public boolean done() { return done; }
    @Override public void update(double dt, Input in) { if (in.tapBack()) done = true; }

    @Override public void render(Graphics2D g) {
        Backdrop.draw(g, Backdrop.BEDROOM_WINDOW);
        g.setFont(Fx.SMALL);
        g.setColor(Pal.c(0x6a5020)); g.fillRect(66, 8, 156, 164);
        g.setColor(Pal.c(0xc8a850)); g.fillRect(69, 11, 150, 158);
        g.setColor(Pal.c(0x6a5020)); g.fillRect(76, 18, 136, 144);
        g.setColor(Pal.c(0xe8dcc0)); g.fillRect(78, 20, 132, 140);
        // the string the frame hangs from
        g.setColor(Pal.c(0x8a7a60)); g.drawLine(144, 8, 112, 0); g.drawLine(144, 8, 176, 0);
        int[] tickX = {96, 124, 152, 180};
        double y = 34;
        for (PaperItem p : frame.items()) {
            if (p.isLine()) {
                TickLine l = (TickLine) p;
                int yy = (int) Math.round(y);
                g.setColor(Pal.c(0x5a4a38)); g.fillRect(tickX[0], yy, tickX[3] - tickX[0] + 1, 1);
                for (int i = 0; i < l.getTicks(); i++) {
                    g.fillRect(tickX[i], yy - 3, 1, 7);
                    if (i == l.getXIndex()) {
                        g.setColor(Pal.c(0xc03030)); g.setStroke(new BasicStroke(1.6f));
                        g.drawLine(tickX[i] - 4, yy - 5, tickX[i] + 4, yy + 5); g.drawLine(tickX[i] - 4, yy + 5, tickX[i] + 4, yy - 5);
                        g.setStroke(new BasicStroke(1f)); g.setColor(Pal.c(0x5a4a38));
                    }
                }
            }
            y += 8.5;
        }
        Fx.text(g, "The painting", 6, 12, Pal.c(0xc8c0d4));
        Fx.text(g, "Esc: back", W - 6 - Fx.width(g, "Esc: back"), 172, Pal.c(0xc8c0d4));
    }
}
