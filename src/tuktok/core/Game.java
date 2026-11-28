package tuktok.core;

import tuktok.ds.LinkedStack;

import javax.swing.JPanel;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The window surface and main loop. Renders a 320x180 virtual screen scaled to any window size. */
public class Game extends JPanel {
    public static final int W = 320, H = 180;
    public final Input input = new Input();
    public final Audio audio = new Audio();
    /** Set by Main: switches the window in and out of fullscreen. */
    public static java.util.function.Consumer<Boolean> fullscreenHook;
    public static void applyFullscreen(boolean on) { if (fullscreenHook != null) fullscreenHook.accept(on); }
    private final LinkedStack<Scene> stack = new LinkedStack<>();
    private final Random rng = new Random();
    private long last = System.nanoTime();
    private int fadeState;            // 0 none, 1 fading out, 2 fading in
    private double fade, shakeT, shakeMag, flashT, flashDur = 1, flashScale = 1;
    private Runnable fadeAction;
    private Color flashColor = Color.WHITE;

    public Game() {
        setPreferredSize(new Dimension(960, 540));
        setBackground(Color.BLACK);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);   // so Tab reaches the game
        addKeyListener(input);
        addMouseWheelListener(e -> input.addWheel(e.getWheelRotation()));
        addFocusListener(new java.awt.event.FocusAdapter() { @Override public void focusLost(java.awt.event.FocusEvent e) { input.clear(); } });
        new javax.swing.Timer(16, e -> { tick(); repaint(); }).start();
    }

    // ---- scene management -------------------------------------------------------------------
    public void push(Scene s) { stack.push(s); s.enter(this); }
    public void pop() { stack.pop().exit(); }
    public void replace(Scene s) { while (!stack.isEmpty()) pop(); push(s); }
    public Scene current() { return stack.peek(); }

    /** Fade to black, run the action (swap rooms/scenes), fade back in. */
    public void transition(Runnable action) {
        if (fadeState == 1) return;
        fadeState = 1; fade = Math.max(fade, 0); fadeAction = action;
    }
    public void shake(double mag, double dur) { if (!Settings.shake) return; shakeMag = Settings.calm() ? mag * 0.5 : mag; shakeT = dur; }
    public void flash(Color c, double dur) { flashColor = c; flashT = dur; flashDur = dur; flashScale = Settings.calm() ? 0.25 : 1.0; }

    // ---- loop -------------------------------------------------------------------------------
    private void tick() {
        long now = System.nanoTime();
        double dt = Math.min(0.05, (now - last) / 1e9);
        last = now;
        input.poll();
        if (input.tapped(KeyEvent.VK_M)) audio.toggleMute();
        audio.update(dt);
        Captions.update(dt);
        if (input.tapped(KeyEvent.VK_F11)) { Settings.fullscreen = !Settings.fullscreen; Settings.save(); applyFullscreen(Settings.fullscreen); }
        shakeT = Math.max(0, shakeT - dt);
        flashT = Math.max(0, flashT - dt);
        if (fadeState == 1) {
            fade += dt * 3.2;
            if (fade >= 1) {
                fade = 1; fadeState = 2;
                Runnable a = fadeAction; fadeAction = null;
                if (a != null) a.run();
            }
        } else if (fadeState == 2) {
            fade -= dt * 3.2;
            if (fade <= 0) { fade = 0; fadeState = 0; }
        }
        Scene s = stack.peek();
        if (s != null && fadeState != 1) s.update(dt, input);
    }

    @Override protected void paintComponent(Graphics gr) {
        super.paintComponent(gr);
        Graphics2D g = (Graphics2D) gr.create();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, getWidth(), getHeight());
        double sc = Math.min(getWidth() / (double) W, getHeight() / (double) H);
        g.translate((getWidth() - W * sc) / 2, (getHeight() - H * sc) / 2);
        g.scale(sc, sc);
        g.setClip(0, 0, W, H);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setFont(Fx.SMALL);
        Graphics2D sg = (Graphics2D) g.create();
        if (shakeT > 0) sg.translate((rng.nextDouble() - .5) * shakeMag * 2, (rng.nextDouble() - .5) * shakeMag * 2);
        List<Scene> list = new ArrayList<>();
        for (Scene s : stack) { list.add(s); if (!s.transparent()) break; }
        Collections.reverse(list);
        for (Scene s : list) { sg.setFont(Fx.SMALL); s.render(sg, W, H); }
        sg.dispose();
        Captions.render(g);
        if (flashT > 0) {
            g.setColor(new Color(flashColor.getRed(), flashColor.getGreen(), flashColor.getBlue(), (int) (200 * flashScale * flashT / flashDur)));
            g.fillRect(0, 0, W, H);
        }
        if (fade > 0) { g.setColor(new Color(0, 0, 0, (int) (255 * Math.min(1, fade)))); g.fillRect(0, 0, W, H); }
        g.dispose();
    }
}
