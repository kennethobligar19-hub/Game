package tuktok.core;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Set;

/** Keyboard state: held keys plus edge-triggered "tapped this frame" keys. */
public class Input extends KeyAdapter {
    private final Set<Integer> down = new HashSet<>(), pending = new HashSet<>(), tapped = new HashSet<>();
    private int wheelPending, wheelNow;

    @Override public synchronized void keyPressed(KeyEvent e) { if (down.add(e.getKeyCode())) pending.add(e.getKeyCode()); }
    @Override public synchronized void keyReleased(KeyEvent e) { down.remove(e.getKeyCode()); }
    public synchronized void poll() { tapped.clear(); tapped.addAll(pending); pending.clear(); wheelNow = wheelPending; wheelPending = 0; }
    /** Forget every held key (called when the window loses focus, so the character does not keep walking). */
    public synchronized void clear() { down.clear(); pending.clear(); tapped.clear(); wheelPending = wheelNow = 0; }
    public synchronized void addWheel(int notches) { wheelPending += notches; }
    /** Mouse-wheel notches this frame (positive = scroll down). */
    public synchronized int wheel() { return wheelNow; }

    public synchronized boolean held(int k) { return down.contains(k); }
    public synchronized boolean tapped(int k) { return tapped.contains(k); }

    public boolean left()  { return held(KeyEvent.VK_A) || held(KeyEvent.VK_LEFT); }
    public boolean right() { return held(KeyEvent.VK_D) || held(KeyEvent.VK_RIGHT); }
    public boolean up()    { return held(KeyEvent.VK_W) || held(KeyEvent.VK_UP); }
    public boolean down()  { return held(KeyEvent.VK_S) || held(KeyEvent.VK_DOWN); }
    public boolean run()   { return held(KeyEvent.VK_SHIFT); }
    public boolean holdAct() { return held(KeyEvent.VK_E) || held(KeyEvent.VK_SPACE) || held(KeyEvent.VK_ENTER); }

    public boolean tapLeft()  { return tapped(KeyEvent.VK_A) || tapped(KeyEvent.VK_LEFT); }
    public boolean tapRight() { return tapped(KeyEvent.VK_D) || tapped(KeyEvent.VK_RIGHT); }
    public boolean tapUp()    { return tapped(KeyEvent.VK_W) || tapped(KeyEvent.VK_UP); }
    public boolean tapDown()  { return tapped(KeyEvent.VK_S) || tapped(KeyEvent.VK_DOWN); }
    public boolean tapAct()   { return tapped(KeyEvent.VK_E) || tapped(KeyEvent.VK_SPACE) || tapped(KeyEvent.VK_ENTER); }
    public boolean tapBack()  { return tapped(KeyEvent.VK_ESCAPE); }
}
