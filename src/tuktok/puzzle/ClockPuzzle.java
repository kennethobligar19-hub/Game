package tuktok.puzzle;

import tuktok.core.Fx;
import tuktok.core.Input;

import java.awt.*;

/** Set the clock hands to the remembered time. */
public class ClockPuzzle extends Puzzle {
    private final int targetH, targetM;
    private int hour = 6, min = 0;

    public ClockPuzzle(int targetH, int targetM) {
        super("The Grandfather Clock", "Up/Down: hour   Left/Right: minute   E: set   Esc: close");
        this.targetH = targetH; this.targetM = targetM;
    }
    @Override protected void step(double dt, Input in) {
        if (in.tapUp()) hour = hour % 12 + 1;
        if (in.tapDown()) hour = (hour + 10) % 12 + 1;
        if (in.tapRight()) min = (min + 5) % 60;
        if (in.tapLeft()) min = (min + 55) % 60;
        if (in.tapAct()) {
            if (hour == targetH && min == targetM) win();
            else fail("The ticking falters. That is not the time I remember.");
        }
    }
    @Override protected void body(Graphics2D g) {
        Object aa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int cx = 160, cy = 86, r = 40;
        g.setColor(new Color(0x5a3a27)); g.fillOval(cx - r - 4, cy - r - 4, 2 * r + 8, 2 * r + 8);
        g.setColor(new Color(0xe6dec6)); g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
        g.setColor(new Color(0x201810));
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(i * 30 - 90);
            g.drawLine((int) (cx + Math.cos(a) * (r - 6)), (int) (cy + Math.sin(a) * (r - 6)), (int) (cx + Math.cos(a) * (r - 2)), (int) (cy + Math.sin(a) * (r - 2)));
        }
        double ha = Math.toRadians(((hour % 12) + min / 60.0) * 30 - 90), ma = Math.toRadians(min * 6 - 90);
        g.setStroke(new BasicStroke(3f)); g.drawLine(cx, cy, (int) (cx + Math.cos(ha) * 20), (int) (cy + Math.sin(ha) * 20));
        g.setStroke(new BasicStroke(1.5f)); g.drawLine(cx, cy, (int) (cx + Math.cos(ma) * 32), (int) (cy + Math.sin(ma) * 32));
        g.setStroke(new BasicStroke(1f));
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, aa == null ? RenderingHints.VALUE_ANTIALIAS_DEFAULT : aa);
        g.setFont(Fx.MID);
        Fx.textC(g, String.format("%d:%02d", hour, min), 160, 140, Fx.PALE);
        g.setFont(Fx.SMALL);
    }
}
