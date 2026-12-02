package game.ui;

import game.ui.Fx;
import game.ui.Input;
import game.puzzle.SafePuzzle;

import java.awt.*;
import java.awt.geom.AffineTransform;

/** The crumpled paper from the grey cabinet, close up: the safe's code is written on it by hand. */
public final class PaperView implements View {
    private static final int W = Screen.PAGE_W, H = Screen.PAGE_H;
    private boolean done;

    @Override public boolean done() { return done; }
    @Override public void update(double dt, Input in) { if (in.tapBack()) done = true; }

    @Override public void render(Graphics2D g) {
        Backdrop.draw(g, Backdrop.DESK);
        g.setFont(Fx.SMALL);
        // the paper: uneven edges, a few creases and a stain
        Polygon sheet = new Polygon(new int[]{52, 118, 170, 236, 232, 238, 228, 174, 112, 56, 60, 50},
                                    new int[]{22, 18, 24, 20, 70, 118, 160, 156, 162, 158, 96, 60}, 12);
        g.setColor(new Color(0, 0, 0, 90)); g.translate(3, 3); g.fillPolygon(sheet); g.translate(-3, -3);
        g.setColor(Pal.c(0xe8dcb4)); g.fillPolygon(sheet);
        g.setColor(Pal.c(0xd4c69a));
        g.drawLine(54, 62, 232, 74); g.drawLine(112, 18, 120, 160); g.drawLine(174, 24, 168, 156); g.drawLine(58, 112, 236, 104);
        g.setColor(Pal.c(0xc0a69a)); g.fillOval(180, 118, 34, 26);
        // the code, in uneven handwriting
        String code = SafePuzzle.CODE;
        AffineTransform keep = g.getTransform();
        Font big = new Font(Font.MONOSPACED, Font.BOLD, 30);
        g.setFont(big);
        int x = 78;
        for (int i = 0; i < code.length(); i++) {
            AffineTransform t = new AffineTransform(keep);
            t.translate(x, 100 + (i % 2 == 0 ? -3 : 3)); t.rotate(Math.toRadians(i % 2 == 0 ? -6 : 5));
            g.setTransform(t);
            g.setColor(Pal.c(0x1c2448)); g.drawString(String.valueOf(code.charAt(i)), 0, 0);
            x += 38;
        }
        g.setTransform(keep);
        g.setColor(Pal.c(0x1c2448)); g.setStroke(new BasicStroke(1.4f));
        g.drawLine(74, 112, 140, 109); g.drawLine(142, 109, 220, 113);          // an underline, drawn in a hurry
        g.setStroke(new BasicStroke(1f));
        g.setFont(Fx.SMALL);
        Fx.text(g, "A crumpled paper", 6, 12, Pal.c(0xc8c0d4));
        Fx.text(g, "Esc: back", W - 6 - Fx.width(g, "Esc: back"), 172, Pal.c(0xc8c0d4));
    }
}
