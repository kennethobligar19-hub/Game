package game.puzzle.dots;

/** The case has a door that opens and closes. */
public interface Openable {
    void open();
    void close();
    boolean isOpen();
}
