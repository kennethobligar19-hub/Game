package game;

import game.ui.Fx;
import game.ui.Input;
import game.ui.Screen;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Draws ONLY the current room and runs the game loop. The window is fixed: the play area (320x192, the Living Room) at 3x,
 * plus the inventory tab (32 wide) on the right. Everything that happens while playing is in Session.
 * Arrows/WASD move, E uses what you are next to, 1-5 or a click picks an item, B goes back, T changes the route target.
 * The Present is drawn plain; the Past gets the dream effect (NightmareFx). The prologue's darkness is drawn over both.
 */
public class GamePanel extends JPanel {
    private static final int SCALE = 3;
    /** Fixed play area: the biggest room (Living Room, 320x192). It never changes size. */
    public static final int VIEW_W = Screen.VIEW_W, VIEW_H = Screen.VIEW_H;

    private final NightmareFx fx = new NightmareFx(VIEW_W, VIEW_H);                       // the dream atmosphere
    private final BufferedImage frame = new BufferedImage(VIEW_W, VIEW_H, BufferedImage.TYPE_INT_ARGB);
    private final Session session;
    private final Input input = new Input();

    public GamePanel(World present, World past) {
        this.session = new Session(present, past);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        setPreferredSize(new Dimension(Screen.TOTAL_W * SCALE, VIEW_H * SCALE));
        addKeyListener(input);
        input.toVirtual = p -> new double[]{p.x / (double) SCALE, p.y / (double) SCALE};
        addMouseListener(input.mouse);
        addMouseMotionListener(input.mouse);
        addMouseWheelListener(input.mouse);
        addMouseListener(new MouseAdapter() { @Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); } });
        addFocusListener(new FocusAdapter() { @Override public void focusLost(FocusEvent e) { input.clear(); } });
        new Timer(16, e -> { input.poll(); session.update(0.016, input); fx.tick(); repaint(); }).start();
    }

    public Session getSession() { return session; }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        setBackground(Color.BLACK);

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
        session.drawThings(fg, feetY, false);                                   // childhood things behind the player
        player.draw(fg);
        room.drawFront(fg, feetY);                                              // objects in front of the player
        session.drawThings(fg, feetY, true);                                    // childhood things in front of the player
        session.drawWorldOverlay(fg);                                           // marker over the thing you can use
        fg.dispose();
        java.awt.Rectangle pb = player.getBounds();
        g2.scale(SCALE, SCALE);
        if (session.inPresent()) g2.drawImage(frame, 0, 0, null);                 // the Present: as it is
        else fx.apply(g2, frame, ox + pb.x + pb.width / 2, oy + pb.y + pb.height / 2);   // the Past: the dream effect
        int dark = session.darkness();                                          // the prologue: darkening, blackout, waking up
        if (dark > 0) {
            g2.setColor(new Color(0, 0, 0, dark));
            g2.fillRect(0, 0, VIEW_W, VIEW_H);
        }
        session.drawOverlay(g2, input);                                         // prompt, messages, puzzle screens, inventory tab
        g2.scale(1.0 / SCALE, 1.0 / SCALE);

        if (!session.viewOpen() && !session.scenePlaying()) {
            java.util.List<String> lines = Fx.wrap(g2, room.getName() + " - " + room.describe(), VIEW_W * SCALE - 16);
            int lineH = g2.getFontMetrics().getHeight();
            g2.setColor(new Color(0x0b, 0x07, 0x10, 170));
            g2.fillRect(0, 0, VIEW_W * SCALE, 10 + lines.size() * lineH);   // readable strip behind the text
            g2.setColor(new Color(0xe6, 0xdc, 0xcb));
            for (int i = 0; i < lines.size(); i++) g2.drawString(lines.get(i), 8, 16 + i * lineH);
        }
    }
}
