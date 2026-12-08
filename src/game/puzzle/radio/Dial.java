package game.puzzle.radio;

/** The tuner slider: 4 stops (0-3), 10 MHz apart. */
public class Dial extends Control implements Tunable {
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
