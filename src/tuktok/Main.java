package tuktok;

import tuktok.core.Game;
import tuktok.gfx.Assets;
import tuktok.scene.TitleScene;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** Entry point. */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        tuktok.core.Settings.load();
        tuktok.model.Progress.load();
        Assets.img("floor_wood");   // force sprite generation before the window opens
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Tuktok (KnockKnock)");
            Game g = new Game();
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.add(g);
            f.pack();
            f.setLocationRelativeTo(null);
            f.setVisible(true);
            Game.fullscreenHook = on -> SwingUtilities.invokeLater(() -> {
                java.awt.GraphicsDevice dev = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
                try {
                    f.dispose(); f.setUndecorated(on);
                    dev.setFullScreenWindow(on ? f : null);
                    f.setVisible(true); g.requestFocusInWindow();
                } catch (Throwable t) { /* fullscreen unsupported: stay windowed */ }
            });
            if (tuktok.core.Settings.fullscreen) Game.applyFullscreen(true);
            g.requestFocusInWindow();
            g.push(new TitleScene());
        });
    }
}
