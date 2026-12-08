package game.puzzle.dots;

/** Abstraction: everything on the peg board has a name and can describe itself. */
public abstract class GameObject {
    private final String name;
    protected GameObject(String name) { this.name = name; }
    public String getName() { return name; }
    public abstract String describe();
}
