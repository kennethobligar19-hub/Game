package tuktok.boss;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** A full-width (or full-height) bar of distortion. */
public class BeamHazard extends Hazard {
    private final Rectangle2D.Double rect;

    public BeamHazard(Rectangle2D.Double rect, double warn) { super(warn, 0.4); this.rect = rect; }

    @Override protected boolean geometryHits(Rectangle2D b, double off) { return rect.intersects(b); }
    @Override public void render(Graphics2D g) {
        if (warning()) {
            g.setColor(new Color(255, 90, 168, 30 + (int) (40 * Math.abs(Math.sin(time() * (tuktok.core.Settings.calm() ? 3 : 12))))));
            g.fill(rect);
            g.setColor(new Color(255, 90, 168, 170)); g.draw(rect);
            stripes(g, rect, false);
            warnMark(g, rect.getCenterX(), rect.getCenterY());
        } else {
            g.setColor(new Color(255, 90, 168, 210)); g.fill(rect);
            g.setColor(new Color(255, 235, 248, 230));
            g.fillRect((int) rect.x + (rect.width > rect.height ? 0 : (int) rect.width / 3), (int) rect.y + (rect.width > rect.height ? (int) rect.height / 3 : 0),
                    rect.width > rect.height ? (int) rect.width : (int) rect.width / 3, rect.width > rect.height ? (int) rect.height / 3 : (int) rect.height);
            stripes(g, rect, true);
        }
    }
}
