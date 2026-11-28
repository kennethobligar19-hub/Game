package tuktok.boss;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** A burst of distortion centred on a point. */
public class CircleHazard extends Hazard {
    private final double cx, cy, r;

    public CircleHazard(double cx, double cy, double r, double warn) { super(warn, 0.35); this.cx = cx; this.cy = cy; this.r = r; }

    @Override protected boolean geometryHits(Rectangle2D b, double off) {
        double nx = Math.max(b.getMinX(), Math.min(cx, b.getMaxX())), ny = Math.max(b.getMinY(), Math.min(cy, b.getMaxY()));
        return Math.hypot(nx - cx, ny - cy) <= r;
    }
    @Override public void render(Graphics2D g) {
        int x = (int) (cx - r), y = (int) (cy - r), d = (int) (2 * r);
        if (warning()) {
            int a = 40 + (int) (50 * Math.abs(Math.sin(time() * (tuktok.core.Settings.calm() ? 4 : 14))));
            g.setColor(new Color(255, 90, 168, 28)); g.fillOval(x, y, d, d);
            g.setColor(new Color(255, 90, 168, a + 80)); g.drawOval(x, y, d, d);
            int rr = (int) (r * warnProgress());
            g.drawOval((int) cx - rr, (int) cy - rr, 2 * rr, 2 * rr);
            stripes(g, new java.awt.geom.Ellipse2D.Double(x, y, d, d), false);
            warnMark(g, cx, cy);
        } else {
            g.setColor(new Color(255, 90, 168, 200)); g.fillOval(x, y, d, d);
            g.setColor(new Color(255, 230, 245, 230)); g.fillOval(x + d / 4, y + d / 4, d / 2, d / 2);
            stripes(g, new java.awt.geom.Ellipse2D.Double(x, y, d, d), true);
        }
    }
}
