package tuktok.core;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Set;

/**
 * Keyboard state: held keys plus edge-triggered "tapped this frame" keys.
 * Actions read their main key from Keys (rebindable) and also accept the fixed spare keys (arrows, Space, Enter, J).
 */
public class Input extends KeyAdapter {
    private final Set<Integer> down = new HashSet<>(), pending = new HashSet<>(), tapped = new HashSet<>();
    private int wheelPending, wheelNow, lastPressed;

    @Override public synchronized void keyPressed(KeyEvent e) {
        if (down.add(e.getKeyCode())) { pending.add(e.getKeyCode()); lastPressed = e.getKeyCode(); }
    }
    @Override public synchronized void keyReleased(KeyEvent e) { down.remove(e.getKeyCode()); }
    public synchronized void poll() { tapped.clear(); tapped.addAll(pending); pending.clear(); wheelNow = wheelPending; wheelPending = 0; }
    /** Forget every held key (called when the window loses focus, so the character does not keep walking). */
    public synchronized void clear() { down.clear(); pending.clear(); tapped.clear(); wheelPending = wheelNow = 0; }
    public synchronized void addWheel(int notches) { wheelPending += notches; }
    /** Mouse-wheel notches this frame (positive = scroll down). */
    public synchronized int wheel() { return wheelNow; }
    /** The key that was pressed this frame (0 if none), used when rebinding controls. */
    public synchronized int anyTapped() { return tapped.isEmpty() ? 0 : (tapped.contains(lastPressed) ? lastPressed : tapped.iterator().next()); }

    public synchronized boolean held(int k) { return down.contains(k); }
    public synchronized boolean tapped(int k) { return tapped.contains(k); }

    private boolean heldAction(int action) { return held(Keys.code(action)); }
    private boolean tappedAction(int action) { return tapped(Keys.code(action)); }

    public boolean left()  { return heldAction(Keys.LEFT) || held(KeyEvent.VK_LEFT); }
    public boolean right() { return heldAction(Keys.RIGHT) || held(KeyEvent.VK_RIGHT); }
    public boolean up()    { return heldAction(Keys.UP) || held(KeyEvent.VK_UP); }
    public boolean down()  { return heldAction(Keys.DOWN) || held(KeyEvent.VK_DOWN); }
    public boolean run()   { return heldAction(Keys.RUN); }
    public boolean holdAct() { return heldAction(Keys.ACT) || held(KeyEvent.VK_SPACE) || held(KeyEvent.VK_ENTER); }

    public boolean tapLeft()  { return tappedAction(Keys.LEFT) || tapped(KeyEvent.VK_LEFT); }
    public boolean tapRight() { return tappedAction(Keys.RIGHT) || tapped(KeyEvent.VK_RIGHT); }
    public boolean tapUp()    { return tappedAction(Keys.UP) || tapped(KeyEvent.VK_UP); }
    public boolean tapDown()  { return tappedAction(Keys.DOWN) || tapped(KeyEvent.VK_DOWN); }
    public boolean tapAct()   { return tappedAction(Keys.ACT) || tapped(KeyEvent.VK_SPACE) || tapped(KeyEvent.VK_ENTER); }
    public boolean tapBack()  { return tapped(KeyEvent.VK_ESCAPE); }
    public boolean tapJournal() { return tappedAction(Keys.JOURNAL) || tapped(KeyEvent.VK_J); }
    public boolean tapHint()  { return tappedAction(Keys.HINT); }
    public boolean tapListen() { return tappedAction(Keys.LISTEN); }
    /** F3: the debug overlay (Trauma's A* path and the room graph). */
    public boolean tapDebug() { return tapped(KeyEvent.VK_F3); }
}
