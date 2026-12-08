package game.puzzle;

/**
 * The office safe: a four-digit code opens it, and inside is the clue case for the dots puzzle.
 * The code is written on a crumpled paper hidden in the grey cabinet. Change CODE here to change it.
 */
public final class SafePuzzle {
    public static final String CODE = "3719";
    private boolean open;

    public boolean isOpen() { return open; }
    /** Tries a code; opens the safe and returns true when it is right. */
    public boolean tryCode(String entered) {
        if (open) return true;
        if (CODE.equals(entered)) { open = true; return true; }
        return false;
    }
}
