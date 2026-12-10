package game.ui.hud;

import game.ui.Screen;
import game.ui.fx.Pal;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** The small button at the foot of the bag tab that opens the pause menu: three lines, gold under the mouse. */
public final class MenuButton {
    private MenuButton() { }

    private static final Rectangle AREA = new Rectangle(Screen.VIEW_W + 5, 184, 22, 8);

    /** Is this point (screen coordinates) on the button? */
    public static boolean contains(double x, double y) { return AREA.contains(x, y); }

    public static void draw(Graphics2D g, boolean hover) {
        g.setColor(hover ? Pal.GOLD : Pal.MID); g.fillRect(AREA.x, AREA.y, AREA.width, AREA.height);
        g.setColor(Pal.DARK);
        for (int i = 0; i < 3; i++) g.fillRect(AREA.x + 6, AREA.y + 2 + i * 2, 10, 1);
    }
}
