package game.ui;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.HashSet;
import java.util.Set;

/**
 * Keyboard and mouse state. Arrows or WASD move, Shift runs, E / Space / Enter interact, 1-5 pick an inventory slot.
 * The mouse position is reported in virtual-screen pixels (the game screen), the left button as a one-frame "clicked".
 */
public class Input extends KeyAdapter {
    private final Set<Integer> down = new HashSet<>(), pending = new HashSet<>(), tapped = new HashSet<>();
    private double mx = -1, my = -1;
    private boolean pendingClick, clicked, pendingRelease, released, mouseDown;
    private int pendingWheel, wheel;
    private boolean pendingMoved, moved;
    /** Set by GamePanel: window pixels per virtual-screen pixel (the window shows the game scaled up). */
    public double scale = 1;
    /** Set by GamePanel: where the game's picture starts in the window (the black bars round it when the shape does not fit). */
    public double left, top;
    private double ox, oy;
    /** Everything that reads mx()/my() sees the mouse relative to this origin (used by the full-screen puzzle views). */
    public synchronized void origin(double x, double y) { ox = x; oy = y; }

    public final MouseAdapter mouse = new Mouse();

    /** The mouse side of the input: position, left button and wheel, all in virtual-screen pixels. */
    private final class Mouse extends MouseAdapter {
        @Override public void mouseMoved(MouseEvent e) { move(e); }
        @Override public void mouseDragged(MouseEvent e) { move(e); }
        @Override public void mousePressed(MouseEvent e) {
            move(e);
            if (e.getButton() == MouseEvent.BUTTON1) synchronized (Input.this) { pendingClick = true; mouseDown = true; }
        }
        @Override public void mouseReleased(MouseEvent e) {
            move(e);
            if (e.getButton() == MouseEvent.BUTTON1) synchronized (Input.this) { pendingRelease = true; mouseDown = false; }
        }
        @Override public void mouseWheelMoved(MouseWheelEvent e) { synchronized (Input.this) { pendingWheel += e.getWheelRotation(); } }
        private void move(MouseEvent e) { double x = (e.getX() - left) / scale, y = (e.getY() - top) / scale; synchronized (Input.this) { pendingMoved |= x != mx || y != my; mx = x; my = y; } }
    }

    @Override public synchronized void keyPressed(KeyEvent e) { if (down.add(e.getKeyCode())) pending.add(e.getKeyCode()); }
    @Override public synchronized void keyReleased(KeyEvent e) { down.remove(e.getKeyCode()); }
    public synchronized void poll() {
        tapped.clear(); tapped.addAll(pending); pending.clear();
        clicked = pendingClick; pendingClick = false;
        released = pendingRelease; pendingRelease = false;
        wheel = pendingWheel; pendingWheel = 0;
        moved = pendingMoved; pendingMoved = false;
    }
    public synchronized void clear() { down.clear(); pending.clear(); tapped.clear(); pendingClick = clicked = pendingRelease = released = mouseDown = false; }
    /** Forgets this frame's (and the waiting) taps and clicks but not the keys still held, so a held key does not tap again. */
    public synchronized void dropTaps() { pending.clear(); tapped.clear(); pendingClick = clicked = false; }
    public synchronized boolean held(int k) { return down.contains(k); }
    public synchronized boolean tapped(int k) { return tapped.contains(k); }
    public synchronized double mx() { return mx < 0 ? -1 : mx - ox; }
    public synchronized double my() { return my < 0 ? -1 : my - oy; }
    /** True for a frame in which the pointer moved (so a menu ignores a mouse that is only lying over it). */
    public synchronized boolean mouseMoved() { return moved; }
    /** True for the single frame in which the left mouse button was pressed. */
    public synchronized boolean clicked() { return clicked; }
    /** True while the left mouse button is held down (for dragging). */
    public synchronized boolean mouseHeld() { return mouseDown; }
    /** True for the single frame in which the left mouse button was let go. */
    public synchronized boolean released() { return released; }
    /** Mouse-wheel notches this frame (positive = down). */
    public synchronized int wheel() { return wheel; }

    public boolean left()  { return held(KeyEvent.VK_A) || held(KeyEvent.VK_LEFT); }
    public boolean right() { return held(KeyEvent.VK_D) || held(KeyEvent.VK_RIGHT); }
    public boolean up()    { return held(KeyEvent.VK_W) || held(KeyEvent.VK_UP); }
    public boolean down()  { return held(KeyEvent.VK_S) || held(KeyEvent.VK_DOWN); }
    public boolean run()   { return held(KeyEvent.VK_SHIFT); }
    public boolean tapLeft()  { return tapped(KeyEvent.VK_A) || tapped(KeyEvent.VK_LEFT); }
    public boolean tapRight() { return tapped(KeyEvent.VK_D) || tapped(KeyEvent.VK_RIGHT); }
    public boolean tapAct() { return tapped(KeyEvent.VK_E) || tapped(KeyEvent.VK_SPACE) || tapped(KeyEvent.VK_ENTER); }
    public boolean tapBack() { return tapped(KeyEvent.VK_ESCAPE); }
    public synchronized boolean tappedKey(int k) { return tapped.contains(k); }
    /** The inventory slot (0-4) whose number key was tapped, or -1. */
    public int tappedSlot() { for (int i = 0; i < 5; i++) if (tapped(KeyEvent.VK_1 + i)) return i; return -1; }
}
