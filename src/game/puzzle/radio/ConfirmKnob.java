package game.puzzle.radio;

/** The right-hand knob: locks in the stop the slider is on. */
public class ConfirmKnob extends Control {
    public ConfirmKnob() { super("knob"); }
    @Override public String operate(Radio radio, String arg) { return radio.lockIn(); }
}
