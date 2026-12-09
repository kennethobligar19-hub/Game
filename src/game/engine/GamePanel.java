package game.engine;

import game.entity.Player;
import game.ui.Input;
import game.ui.fx.NightmareFx;
import game.ui.Screen;
import game.world.Room;
import game.world.World;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Shows the title menu, then the siren scene, then (GameFlow) the game. In the game it draws ONLY the current room and runs the loop. The window is fixed: the play area (320x192, the Living Room) at 3x,
 * plus the inventory tab (32 wide) on the right. Everything that happens while playing is in Session.
 * Arrows/WASD move, E uses what you are next to, 1-5 or a click picks an item, Q (or N) opens the notebook, B goes back, T changes the route target.
 * The Present is drawn plain; the Past gets the dream effect (NightmareFx). The prologue's darkness is drawn over both.
 */
@SuppressWarnings({"serial", "this-escape"})
public class GamePanel extends JPanel {
    private static final int SCALE = 3;
    /** Fixed play area: the biggest room (Living Room, 320x192). It never changes size. */
    public static final int VIEW_W = Screen.VIEW_W, VIEW_H = Screen.VIEW_H;

    private final NightmareFx fx = new NightmareFx(VIEW_W, VIEW_H);                       // the dream atmosphere
    private final BufferedImage frame = new BufferedImage(VIEW_W, VIEW_H, BufferedImage.TYPE_INT_ARGB);
    private final GameFlow flow;                                                          // title menu -> siren scene -> the game
    private final Input input = new Input();

    /** `newGame` builds a fresh game each time Play is picked (both worlds new). */
    public GamePanel(java.util.function.Supplier<Session> newGame) {
        this.flow = new GameFlow(newGame);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        setPreferredSize(new Dimension(Screen.TOTAL_W * SCALE, VIEW_H * SCALE));
        addKeyListener(input);
        input.scale = SCALE;
        addMouseListener(input.mouse);
        addMouseMotionListener(input.mouse);
        addMouseWheelListener(input.mouse);
        addMouseListener(new FocusOnClick());
        addFocusListener(new DropKeysOnBlur());
        new Timer(16, new Tick()).start();
    }

    /** A click anywhere on the game gives it the keyboard. */
    private final class FocusOnClick extends MouseAdapter {
        @Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); }
    }

    /** Losing focus releases every key (so nothing stays "held" while the window is in the background). */
    private final class DropKeysOnBlur extends FocusAdapter {
        @Override public void focusLost(FocusEvent e) { input.clear(); }
    }

    /** One tick of the game loop (about 16 ms). */
    private final class Tick implements ActionListener {
        @Override public void actionPerformed(ActionEvent e) {
            input.poll();
            flow.update(0.016, input);
            if (flow.quit()) System.exit(0);                                    // (exit, not dispose: sound threads would keep it running)
            fx.tick();
            repaint();
        }
    }

    /** The game, or null while the title menu or the siren scene is on. */

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        setBackground(Color.BLACK);
        if (flow.stage() != GameFlow.Stage.PLAY) {                              // the title menu, the siren scene or an ending
            g2.scale(SCALE, SCALE);
            if (flow.stage() == GameFlow.Stage.TITLE) flow.title().draw(g2);
            else if (flow.stage() == GameFlow.Stage.INTRO) flow.intro().draw(g2);
            else flow.ending().draw(g2);
            g2.scale(1.0 / SCALE, 1.0 / SCALE);
            return;
        }
        Session session = flow.session();

        Room room = session.world().getCurrent();
        Player player = session.player();
        // draw the room + player at pixel size into an off-screen frame, then let the nightmare warp it
        Graphics2D fg = frame.createGraphics();
        fg.setColor(Color.BLACK);
        fg.fillRect(0, 0, VIEW_W, VIEW_H);
        int ox = session.roomX(), oy = session.roomY();
        fg.translate(ox, oy);
        int feetY = player.getBounds().y + player.getBounds().height;
        room.draw(fg);       // POLYMORPHISM: every room is drawn through the same call
        room.drawRemnants(fg, feetY, false);                                    // the parents' faint memories (Past rooms only) that are behind the MC
        session.drawThings(fg, feetY, false);                                   // childhood things behind the player
        if (!session.playerBlinkedOut()) player.draw(fg);                       // (it blinks while the MC is safe after a hit in the boss fight)
        room.drawFront(fg, feetY);                                              // objects in front of the player
        room.drawRemnants(fg, feetY, true);                                     // the ones in front of the MC (after the furniture pass, so the bed does not hide them)
        session.drawThings(fg, feetY, true);                                    // childhood things in front of the player
        session.drawWorldOverlay(fg);                                           // marker over the thing you can use
        session.drawLantern(fg);                                                // the chase: the dark closes in around the MC
        fg.dispose();
        java.awt.Rectangle pb = player.getBounds();
        g2.scale(SCALE, SCALE);
        int sx = session.shakeX(), sy = session.shakeY();                       // the boss fight shakes the picture (not the text on top)
        g2.translate(sx, sy);
        fx.setIntensity(session.chaseRound());
        if (session.inPresent()) g2.drawImage(frame, 0, 0, null);                 // the Present: as it is
        else fx.apply(g2, frame, ox + pb.x + pb.width / 2, oy + pb.y + pb.height / 2);   // the Past: the dream effect
        g2.translate(-sx, -sy);
        int flash = session.flash();                                            // a white flash (a hit, the camera flash of the boss)
        if (flash > 0) {
            g2.setColor(new Color(255, 255, 255, flash));
            g2.fillRect(0, 0, VIEW_W, VIEW_H);
        }
        int dark = session.darkness();                                          // the prologue: darkening, blackout, waking up
        if (dark > 0) {
            g2.setColor(new Color(0, 0, 0, dark));
            g2.fillRect(0, 0, VIEW_W, VIEW_H);
        }
        session.drawOverlay(g2, input);                                         // prompt, messages, puzzle screens, inventory tab
        g2.scale(1.0 / SCALE, 1.0 / SCALE);
    }
}
