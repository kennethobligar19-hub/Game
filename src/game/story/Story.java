package game.story;

/**
 * Watches the puzzles and says when a memory is due: the radio's, the mirror's, the key's, and (once its glass is in the bag)
 * the office's, which leads on to the chase and everything after it. Each plays once.
 * ENCAPSULATION: which memories have played and the pause before the next are private.
 * DSA: an array of "already played" flags, checked in story order; a countdown so the puzzle is seen giving in first.
 */
public final class Story {
    /** The memories the puzzles bring, in order. */
    public static final int RADIO = 0, MIRROR = 1, KEY = 2, OFFICE = 3;
    private static final double PAUSE = 1.5;                       // the puzzle is seen giving in before the memory starts

    private final boolean[] played = new boolean[4];
    private int due = -1;
    private double wait;
    private int latest = -1;                                      // the memory started last

    /**
     * One tick. `solved` says, for each memory, whether what brings it has happened. Returns the scene to start now, or null.
     */
    public Scene update(double dt, boolean... solved) {
        if (due < 0) {
            for (int i = 0; i < played.length && due < 0; i++) if (solved[i] && !played[i]) { due = i; wait = PAUSE; }
            if (due < 0) return null;
        }
        wait -= dt;
        if (wait > 0) return null;
        int now = due;
        due = -1;
        played[now] = true;
        latest = now;
        switch (now) {
            case RADIO:  return StoryScenes.radio();
            case MIRROR: return StoryScenes.mirror();
            case KEY:    return StoryScenes.argument();
            default:     return StoryScenes.office();
        }
    }

    /** A memory is about to start: the player waits, and the glass does not fly yet. */
    public boolean waiting() { return due >= 0; }

    public boolean played(int i) { return played[i]; }
    /** The memory started last, or -1. */
    public int latest() { return latest; }
    /** A loaded game: this memory has been seen. */
    public void markPlayed(int i) { played[i] = true; }
    public int count() { return played.length; }

    /** For the testing jumps: these memories count as seen. */
    public void skipAll() { for (int i = 0; i < played.length; i++) played[i] = true; due = -1; }
}
