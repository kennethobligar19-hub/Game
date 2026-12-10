package game.story;

import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * What is drawn over the 320x192 play area in a cutscene: the full screens where no room is seen (black, eyes that will not focus,
 * the title card and THE END), and the phone at the side of the room while the MC types on it. Everything else in a cutscene happens
 * in the rooms, seen from above.
 * ABSTRACTION: a shot names a picture by its number; only this class knows how it looks.
 * ENCAPSULATION: nothing is kept between frames: a picture is a function of its number and, for those that move, the seconds it has been up.
 */
final class Pictures {
    private Pictures() { }

    static final int NONE = 0, BLACK = 1, BLUR = 2, TITLE = 3, THE_END = 4, PHONE = 5;
    private static final int W = Screen.VIEW_W, H = Screen.VIEW_H;
    public static final String TAGLINE = "Some memories are buried to protect us. Others are buried to protect the lie.";

    static void draw(Graphics2D g0, int id, double t) {
        if (id == NONE) return;
        Graphics2D g = (Graphics2D) g0.create();
        g.setClip(0, 0, W, H);
        switch (id) {
            case BLACK: fill(g, Color.BLACK); break;
            case BLUR: blur(g, t); break;
            case TITLE: title(g, t); break;
            case THE_END: theEnd(g, t); break;
            case PHONE: PhoneArt.draw(g, t); break;
            default: break;
        }
        g.dispose();
    }

    private static void fill(Graphics2D g, Color c) { g.setColor(c); g.fillRect(0, 0, W, H); }

    /** Eyes that will not focus: black, with soft bands drifting across. */
    private static void blur(Graphics2D g, double t) {
        fill(g, Color.BLACK);
        for (int i = 0; i < 7; i++) {
            int y = (int) ((i * 31 + t * 9) % H);
            g.setColor(new Color(Pal.MID.getRed(), Pal.MID.getGreen(), Pal.MID.getBlue(), 18 + (int) (14 * Math.sin(t * 2 + i))));
            for (int k = 0; k < 6; k++) g.fillRect((int) (Math.sin(t + i + k) * 12) - 12, y + k * 2, W + 24, 1 + k % 2);
        }
    }

    private static void title(Graphics2D g, double t) {
        fill(g, Color.BLACK);
        double a = Fx.clamp(t / 2, 0, 1);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 38));
        g.setColor(new Color(Pal.LIGHT.getRed(), Pal.LIGHT.getGreen(), Pal.LIGHT.getBlue(), (int) (a * 255)));
        g.drawString("TUKTOK", (float) (W / 2.0 - g.getFontMetrics().getStringBounds("TUKTOK", g).getWidth() / 2), 82);
        if (t > 2) {
            g.setFont(Fx.SMALL);
            Fx.textWrapC(g, TAGLINE, W / 2.0, 108, 230, false, Pal.GOLD);
        }
    }

    private static void theEnd(Graphics2D g, double t) {
        fill(g, Color.BLACK);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 22));
        g.setColor(Pal.LIGHT);
        g.drawString("THE END", (float) (W / 2.0 - g.getFontMetrics().getStringBounds("THE END", g).getWidth() / 2), 96);
        if (t > 1) {
            g.setFont(Fx.SMALL);
            Fx.textC(g, "ENTER: play again", W / 2.0, 130, Pal.MID);
        }
    }
}
