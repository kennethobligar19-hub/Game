package game.puzzle.radio;

import game.puzzle.radio.Control.ConfirmKnob;
import game.puzzle.radio.Control.Dial;
import java.util.*;

/**
 * The radio puzzle. Tune the slider to a stop, then press the right knob to lock it in. Lock in the 8 stops in the
 * right order (the painting in the bedroom shows them) and the static clears. A wrong stop makes the radio crackle
 * and the sequence starts over. A Queue holds the stops still needed; a Deque used as a stack holds the stops locked in.
 */
public class Radio {
    /** The secret order of stops, read off the painting: the position of the X on each line, top to bottom. */
    public static final int[] SECRET = {1, 2, 3, 2, 3, 2, 1, 0};

    private final Dial dial = new Dial();
    private final Map<String, Control> controls = new LinkedHashMap<>();
    private final Queue<Integer> remaining = new ArrayDeque<>();
    private final Deque<Integer> history = new ArrayDeque<>();
    private boolean solved, crackled;

    public Radio() {
        controls.put(dial.getName(), dial);
        ConfirmKnob knob = new ConfirmKnob();
        controls.put(knob.getName(), knob);
        resetSequence();
    }
    private void resetSequence() { remaining.clear(); for (int s : SECRET) remaining.add(s); history.clear(); }

    public String use(String controlName, String arg) {
        crackled = false;
        if (solved) return "The radio is playing clearly.";
        Control c = controls.get(controlName);
        if (c == null) return "No such control. Try: " + controls.keySet();
        return c.operate(this, arg);
    }

    /** Called by the knob. */
    String lockIn() {
        int stop = dial.getStop();
        if (remaining.peek() != null && remaining.peek() == stop) {
            remaining.poll(); history.push(stop);
            if (remaining.isEmpty()) { solved = true; return "*click* The static clears. Music!"; }
            return "*click*  " + history.size() + " of " + SECRET.length;
        }
        resetSequence(); crackled = true;
        return "*KRRRSSHH* Wrong. The radio crackles and starts over.";
    }

    public Dial dial() { return dial; }
    public boolean isSolved() { return solved; }
    public int progress() { return history.size(); }
    /** True when the last thing done made the radio crackle (a wrong stop). */
    public boolean crackled() { return crackled; }
}
