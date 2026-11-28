package tuktok.boss;

import tuktok.core.Settings;

import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Rectangle2D;

/**
 * A ring of distortion that expands from a point, with one gap. The warning shows where the ring will start and
 * which way the gap faces; run through the gap and it cannot touch you. Skill, not luck.
 */
public class RingHazard extends Hazard {
    private final double cx, cy, speed, thick, gapCenter, gapHalf;

    public RingHazard(double cx, double cy, double speed, double thick, double gapCenter, double gapWidth, double warn) {
        super(warn, 4.4);
        this.cx = cx; this.cy = cy; this.speed = speed; this.thick = thick; this.gapCenter = gapCenter; this.gapHalf = gapWidth / 2;
    }
    public double radius() { return Math.max(0, (time() - warnDur()) * speed); }

    private static double wrap(double a) { while (a > Math.PI) a -= 2 * Math.PI; while (a < -Math.PI) a += 2 * Math.PI; return a; }

    /** True when an angle (measured from the ring's centre) falls inside the safe gap. */
    public boolean inGap(double angle) { return Math.abs(wrap(angle - gapCenter)) <= gapHalf; }

    @Override protected boolean geometryHits(Rectangle2D b, double off) {
        double dx = b.getCenterX() - cx, dy = b.getCenterY() - cy, d = Math.hypot(dx, dy);
        double rad = Math.max(0, (time() + off - warnDur()) * speed);
        if (Math.abs(d - rad) > thick / 2 + 3) return false;
        return !inGap(Math.atan2(dy, dx));
    }
    @Override public void render(Graphics2D g) {
        Object aa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (warning()) {
            double pulse = Math.abs(Math.sin(time() * (Settings.calm() ? 3 : 9)));
            g.setColor(new Color(255, 90, 168, 80 + (int) (100 * pulse)));
            g.drawOval((int) cx - 9, (int) cy - 9, 18, 18);
            g.setColor(new Color(120, 255, 160, 170));                         // the way out
            g.setStroke(new BasicStroke(2f));
            g.drawLine((int) cx, (int) cy, (int) (cx + Math.cos(gapCenter) * 44), (int) (cy + Math.sin(gapCenter) * 44));
            g.setStroke(new BasicStroke(1f));
            if (Settings.attackCues) {                                              // an arrow head on the way out, not just a green line
                double ex = cx + Math.cos(gapCenter) * 44, ey = cy + Math.sin(gapCenter) * 44, a1 = gapCenter + 2.6, a2 = gapCenter - 2.6;
                g.setColor(Color.WHITE);
                g.fillPolygon(new int[]{(int) ex, (int) (ex + Math.cos(a1) * 7), (int) (ex + Math.cos(a2) * 7)}, new int[]{(int) ey, (int) (ey + Math.sin(a1) * 7), (int) (ey + Math.sin(a2) * 7)}, 3);
                warnMark(g, cx, cy);
            }
        } else if (live()) {
            double r = radius();
            Arc2D.Double arc = new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, Math.toDegrees(-gapCenter + gapHalf), Math.toDegrees(2 * Math.PI - 2 * gapHalf), Arc2D.OPEN);
            g.setStroke(new BasicStroke((float) thick));
            g.setColor(new Color(255, 90, 168, 210)); g.draw(arc);
            g.setStroke(new BasicStroke((float) Math.max(1, thick / 3)));
            g.setColor(new Color(255, 235, 248, 230)); g.draw(arc);
            g.setStroke(new BasicStroke(1f));
            if (Settings.attackCues) {                                              // white posts mark both edges of the gap
                g.setColor(Color.WHITE); g.setStroke(new BasicStroke(2f));
                for (double edge : new double[]{gapCenter - gapHalf, gapCenter + gapHalf})
                    g.drawLine((int) (cx + Math.cos(edge) * (r - thick)), (int) (cy + Math.sin(edge) * (r - thick)), (int) (cx + Math.cos(edge) * (r + thick)), (int) (cy + Math.sin(edge) * (r + thick)));
                g.setStroke(new BasicStroke(1f));
            }
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, aa == null ? RenderingHints.VALUE_ANTIALIAS_DEFAULT : aa);
    }
}
