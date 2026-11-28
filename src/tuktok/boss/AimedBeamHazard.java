package tuktok.boss;

import tuktok.core.Settings;

import java.awt.*;
import java.awt.geom.Rectangle2D;

/** A narrow beam fired from a point along a fixed angle. The warning line shows exactly where it will land: sidestep it. */
public class AimedBeamHazard extends Hazard {
    private final double x, y, angle, len, width;

    public AimedBeamHazard(double x, double y, double angle, double len, double width, double warn) {
        super(warn, 0.35);
        this.x = x; this.y = y; this.angle = angle; this.len = len; this.width = width;
    }
    @Override protected boolean geometryHits(Rectangle2D b, double off) {
        double dx = b.getCenterX() - x, dy = b.getCenterY() - y, c = Math.cos(angle), s = Math.sin(angle);
        double lx = dx * c + dy * s, ly = -dx * s + dy * c;
        return lx >= -4 && lx <= len && Math.abs(ly) <= width / 2 + 4;
    }
    private Polygon shape(double hw) {
        double c = Math.cos(angle), s = Math.sin(angle);
        return new Polygon(new int[]{(int) (x - s * hw), (int) (x + c * len - s * hw), (int) (x + c * len + s * hw), (int) (x + s * hw)},
                           new int[]{(int) (y + c * hw), (int) (y + s * len + c * hw), (int) (y + s * len - c * hw), (int) (y - c * hw)}, 4);
    }
    @Override public void render(Graphics2D g) {
        if (warning()) {
            int a = 30 + (int) (45 * Math.abs(Math.sin(time() * (Settings.calm() ? 3 : 12))));
            g.setColor(new Color(255, 90, 168, a)); g.fillPolygon(shape(width / 2));
            g.setColor(new Color(255, 90, 168, 190)); g.drawPolygon(shape(width / 2));
            stripes(g, shape(width / 2), false);
            warnMark(g, x + Math.cos(angle) * 40, y + Math.sin(angle) * 40);
        } else {
            g.setColor(new Color(255, 90, 168, 215)); g.fillPolygon(shape(width / 2));
            g.setColor(new Color(255, 235, 248, 235)); g.fillPolygon(shape(width / 6));
            stripes(g, shape(width / 2), true);
        }
    }
}
