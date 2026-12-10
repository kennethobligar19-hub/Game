package game.engine;

import java.awt.Rectangle;
import javax.swing.JFrame;
import javax.swing.JPanel;

/**
 * The game's window: an ordinary window (which can be resized or maximized, the picture grows with it), or full screen, filling
 * the whole monitor with no border. F11 or the settings menu switches between them; the choice is kept in settings.txt.
 * ENCAPSULATION: the window is private; the rest of the game only asks for full screen on or off.
 */
public final class Display {
    private static JFrame frame;
    private static JPanel panel;
    private static boolean full;

    private Display() { }

    /** Called once by Main when the window is open: it takes on the full screen setting that was loaded. */
    public static void attach(JFrame f, JPanel p) {
        frame = f;
        panel = p;
        if (full) apply();
    }

    public static boolean isFullScreen() { return full; }

    public static void toggle() { setFullScreen(!full); }

    /** Full screen on or off (before the window opens, only remembered). */
    public static void setFullScreen(boolean on) {
        if (on == full) return;
        full = on;
        if (frame != null) apply();
    }

    /** Rebuilds the window: the border can only be taken off or put back while it is closed. */
    private static void apply() {
        Rectangle monitor = frame.getGraphicsConfiguration().getBounds();   // the monitor the window is on now
        frame.dispose();
        frame.setUndecorated(full);
        if (full) {
            frame.setExtendedState(JFrame.NORMAL);
            frame.setBounds(monitor);
        } else {
            frame.setExtendedState(JFrame.NORMAL);
            frame.pack();                                                    // back to its first size, in the middle
            frame.setLocationRelativeTo(null);
        }
        frame.setVisible(true);
        frame.toFront();
        panel.requestFocusInWindow();
    }
}
