package game.puzzle.dots;

/** The case has a door that opens and closes. */
public interface Viewable {
    void open();
    void close();
    boolean isOpen();
}
