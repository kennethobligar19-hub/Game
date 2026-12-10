package game.engine;

import game.story.Objectives;

/**
 * With no progress for STUCK_AFTER s of free play, the goal line shows one of the room's hints for HINT_SHOW s; the hints take turns.
 * ENCAPSULATION: the two countdowns and the turn counter are private; Session says "progress", "tick" and asks what to show.
 * DSA: two countdowns and a turn counter (Objectives.hint takes it modulo the room's list).
 */
final class HintTimer {
    static final double STUCK_AFTER = 90, HINT_SHOW = 10;

    private double stuckT, hintT;             // seconds of free play with no progress; seconds the current hint still shows
    private int hintNo;                       // which hint comes next (they take turns)

    /** Time passes while a hint shows (every frame, free play or not). */
    void tick(double dt) {
        if (hintT <= 0) return;
        hintT -= dt;
        if (hintT <= 0) hintNo++;             // that hint has had its turn
    }

    /** Progress was made: no hint is needed, and the one showing goes. */
    void progress() { stuckT = 0; hintT = 0; }

    /** One tick of free play with no progress: after STUCK_AFTER s a hint shows (if the room has one), then the wait starts again. True when one starts. */
    boolean waited(double dt, Objectives objectives, String roomId) {
        stuckT += dt;
        if (stuckT < STUCK_AFTER) return false;
        stuckT = 0;
        if (objectives.hint(roomId, hintNo) == null) return false;
        hintT = HINT_SHOW;
        return true;
    }

    /** A hint is on the goal line now (it pulses). */
    boolean showing() { return hintT > 0; }

    /** The hint to show in this room right now, or null. */
    String current(Objectives objectives, String roomId) { return hintT > 0 ? objectives.hint(roomId, hintNo) : null; }
}
