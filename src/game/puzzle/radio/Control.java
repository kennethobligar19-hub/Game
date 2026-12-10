package game.puzzle.radio;

/**
 * Abstraction: a control on the radio. operate() does something different per control.
 * INHERITANCE / POLYMORPHISM: Dial and ConfirmKnob (below) extend it and override operate(); Dial is also Tunable.
 */
public abstract class Control {
    private final String name;
    protected Control(String name) { this.name = name; }
    public String getName() { return name; }
    public abstract String operate(Radio radio, String arg);

    /** Something that can be tuned to a stop. */
    public interface Tunable {
        void tuneTo(int stop);
        int getStop();
    }

    /** The tuner slider: 4 stops (0-3), 10 MHz apart. */
    public static class Dial extends Control implements Tunable {
        public static final int STOPS = 4, BASE_FREQ = 85, STEP = 10;
        private int stop = 0;

        public Dial() { super("dial"); }
        @Override public void tuneTo(int s) {
            if (s < 0 || s >= STOPS) throw new IllegalArgumentException("Stop must be 0-" + (STOPS - 1));
            stop = s;
        }
        @Override public int getStop() { return stop; }
        public int frequency() { return BASE_FREQ + stop * STEP; }
        public static int frequencyOf(int s) { return BASE_FREQ + s * STEP; }

        @Override public String operate(Radio radio, String arg) {
            try { tuneTo(Integer.parseInt(arg.trim())); return "The slider moves to " + frequency() + " MHz."; }
            catch (NumberFormatException e) { return "Usage: dial <0-" + (STOPS - 1) + ">"; }
            catch (IllegalArgumentException e) { return e.getMessage(); }
        }
    }

    /** The right-hand knob: locks in the stop the slider is on. */
    public static class ConfirmKnob extends Control {
        public ConfirmKnob() { super("knob"); }
        @Override public String operate(Radio radio, String arg) { return radio.lockIn(); }
    }
}
