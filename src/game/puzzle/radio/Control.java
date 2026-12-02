package game.puzzle.radio;

/** Abstraction: a control on the radio. operate() does something different per control. */
public abstract class Control {
    private final String name;
    protected Control(String name) { this.name = name; }
    public String getName() { return name; }
    public abstract String operate(Radio radio, String arg);
}
