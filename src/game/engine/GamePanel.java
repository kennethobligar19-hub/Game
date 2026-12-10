package game.engine;

import game.entity.Player;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Haze;
import game.ui.fx.NightmareFx;
import game.ui.fx.Shatter;
import game.world.Room;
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
 * Runs the game loop and draws ONLY the current room. The picture is the play area (320x192, the Living Room) plus the
 * inventory tab (32 wide) on the right; it opens at 3x and grows to fill the window when it is maximized or full screen (F11). GameFlow says what is up: the main menu or the game, and the pause menu
 * or the save slots over it. Everything that happens while playing is in Session.
 * Arrows/WASD move, E uses what you are next to, 1-5 or a click picks an item, Q (or N) opens the notebook, B goes back, Esc or P pauses.
 */
public class GamePanel extends JPanel {
    private static final int SCALE = 3;                       // how big the window opens: 3 window pixels to a game pixel
    private static final int TICK_MILLIS = 16;
    private static final double TICK_SECONDS = 0.016;
    /** Fixed play area: the biggest room (Living Room, 320x192). It never changes size. */
    public static final int VIEW_W = Screen.VIEW_W, VIEW_H = Screen.VIEW_H;

    private final BufferedImage frame = new BufferedImage(VIEW_W, VIEW_H, BufferedImage.TYPE_INT_ARGB);
    private final BufferedImage composed = new BufferedImage(VIEW_W, VIEW_H, BufferedImage.TYPE_INT_RGB);   // the room with its effects, before it is enlarged
    private final GameFlow flow;                                                            // the main menu, the game, the pause menu
    private final NightmareFx fx = new NightmareFx(VIEW_W, VIEW_H);                          // the picture warping like a bad dream
    private final Haze haze = new Haze(VIEW_W, VIEW_H);                                      // eyes that will not focus (a cutscene's blur)
    private final Shatter glass = new Shatter(VIEW_W, VIEW_H);                               // a memory breaking like a mirror
    private final BufferedImage close = new BufferedImage(VIEW_W, VIEW_H, BufferedImage.TYPE_INT_ARGB);   // the camera moved in
    private final Input input = new Input();

    /** Straight into this game, with no main menu first. */
    public GamePanel(Session session) { this(new GameFlow(session)); }

    public GamePanel(GameFlow flow) {
        this.flow = flow;
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        setPreferredSize(new Dimension(Screen.TOTAL_W * SCALE, VIEW_H * SCALE));
        addKeyListener(input);
        input.scale = SCALE;
        setBackground(Color.BLACK);
        addMouseListener(input.mouse);
        addMouseMotionListener(input.mouse);
        addMouseWheelListener(input.mouse);
        addMouseListener(new FocusOnClick());
        addFocusListener(new DropKeysOnBlur());
        new Timer(TICK_MILLIS, new Tick()).start();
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
            if (input.tapped(java.awt.event.KeyEvent.VK_F11)) { Display.toggle(); game.save.Settings.save(); }
            flow.update(TICK_SECONDS, input);
            if (flow.quit()) System.exit(0);
            fx.tick();
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        // The picture is made as big as the window allows, keeping its shape; what is left over either side is black.
        double scale = Math.min(getWidth() / (double) Screen.TOTAL_W, getHeight() / (double) VIEW_H);
        if (scale <= 0) return;
        double left = Math.floor((getWidth() - Screen.TOTAL_W * scale) / 2), top = Math.floor((getHeight() - VIEW_H * scale) / 2);
        input.scale = scale;                                                    // the mouse is read through the same sum
        input.left = left;
        input.top = top;
        Graphics2D gs = (Graphics2D) g2.create();
        gs.translate(left, top);
        gs.scale(scale, scale);
        gs.clipRect(0, 0, Screen.TOTAL_W, VIEW_H);
        if (flow.session() == null) flow.drawFrontScreen(gs);
        else drawGame(gs, flow.session());
        flow.drawMenus(gs);                                                     // paused, or choosing a save slot
        gs.dispose();
    }

    /** The room, the people in it and everything on top (g2 is in screen pixels). */
    private void drawGame(Graphics2D g2, Session session) {
        Room room = session.shownRoom();
        Player player = session.player();
        Graphics2D fg = frame.createGraphics();
        fg.setColor(Color.BLACK);
        fg.fillRect(0, 0, VIEW_W, VIEW_H);
        int ox = session.roomX(), oy = session.roomY();
        fg.translate(ox, oy);
        int feetY = player.getBounds().y + player.getBounds().height;
        boolean empty = session.inVoid();                                       // a scene has taken the room away: only its people are seen
        if (!empty) room.draw(fg);       // POLYMORPHISM: every room is drawn through the same call
        if (!empty && session.showsRemnants()) room.drawRemnants(fg, feetY, false);       // the faint memories that are behind the MC
        session.drawThings(fg, feetY, false);                                   // a scene's people behind the player
        if (session.showsPlayer()) player.draw(fg);
        if (!empty) room.drawFront(fg, feetY);                                  // objects in front of the player
        if (!empty && session.showsRemnants()) room.drawRemnants(fg, feetY, true);        // the ones in front of the MC (after the furniture pass, so the bed does not hide them)
        session.drawThings(fg, feetY, true);                                    // a scene's people in front of the player
        session.drawWorldOverlay(fg);                                           // marker over the thing you can use
        fg.dispose();
        // The effects are laid over each other at the picture's own size; only the finished picture is enlarged to the window, once.
        // Enlarging every layer by itself costs nine times the pixels each time.
        Graphics2D cg = composed.createGraphics();
        cg.setColor(Color.BLACK);
        cg.fillRect(0, 0, VIEW_W, VIEW_H);
        int sx = session.shakeX(), sy = session.shakeY();                       // a hit or a shot shakes the picture (not the text on top)
        cg.translate(sx, sy);
        double blur = session.blur();
        BufferedImage seen = blur > 0 ? haze.apply(frame, blur) : frame;   // a cutscene's blurred, unsteady eyes
        seen = glass.apply(seen, session.shatter());                        // whole unless a cutscene is breaking it
        java.awt.Point on = session.focus();                                 // a cutscene's camera, following someone
        if (on != null && session.zoom() > 1) seen = closeUp(seen, ox + on.x, oy + on.y, session.zoom());
        if (!empty && (session.pastAura() || session.dream() > 0)) {           // the Past is seen as in a dream; so are the story's bad moments (not the void: its fog would show on the black)
            fx.setIntensity(session.dream());
            java.awt.Rectangle b = player.getBounds();
            fx.apply(cg, seen, ox + b.x + b.width / 2, oy + b.y + b.height / 2);
        } else cg.drawImage(seen, 0, 0, null);
        cg.translate(-sx, -sy);
        int flash = session.flash(), dark = session.darkness();
        Color fc = session.flashColor();
        if (flash > 0) { cg.setColor(new Color(fc.getRed(), fc.getGreen(), fc.getBlue(), flash)); cg.fillRect(0, 0, VIEW_W, VIEW_H); }
        if (dark > 0) { cg.setColor(new Color(0, 0, 0, dark)); cg.fillRect(0, 0, VIEW_W, VIEW_H); }
        cg.dispose();
        g2.drawImage(composed, 0, 0, null);
        session.drawOverlay(g2, input);                                         // prompt, messages, puzzle screens, inventory tab
    }

    /** The part of the picture round (x, y), enlarged `zoom` times to fill the view; it stops at the picture's edges. */
    private BufferedImage closeUp(BufferedImage seen, int x, int y, double zoom) {
        int w = (int) Math.round(VIEW_W / zoom), h = (int) Math.round(VIEW_H / zoom);
        int left = Math.max(0, Math.min(VIEW_W - w, x - w / 2)), top = Math.max(0, Math.min(VIEW_H - h, y - h / 2));
        Graphics2D g = close.createGraphics();
        g.drawImage(seen, 0, 0, VIEW_W, VIEW_H, left, top, left + w, top + h, null);
        g.dispose();
        return close;
    }
}
