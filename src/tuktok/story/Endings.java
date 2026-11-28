package tuktok.story;

import tuktok.model.GameState;

/**
 * How the way you played shapes the ending. Everything is read from story flags (which are saved with the game):
 *  - which Echoes of Mama and Papa you stopped to listen to,
 *  - which optional truths you found (the voicemail, the clipping, the returned belongings, the radio, the payslip),
 *  - whether you hid in a closet during the chase or only ran.
 * A player who listened and looked is offered a third choice at the end.
 */
public final class Endings {
    private Endings() {}

    public static final int REVEAL = 0, KEEP = 1, TOGETHER = 2;

    /** Set when you listen to each Echo (see Echo.tag). */
    public static final String[] ECHOES = {"echo_papa_bedroom", "echo_papa_living", "echo_mama_living", "echo_papa_office"};
    /** Optional discoveries that contradict the official story. */
    public static final String[] TRUTHS = {"heard_voicemail", "read_clipping", "read_effects", "heard_radio", "got_payslip"};
    /** Echoes and truths needed for the third choice. */
    public static final int NEED_ECHOES = 3, NEED_TRUTHS = 3;

    public static int count(GameState s, String[] flags) {
        int n = 0;
        for (String f : flags) if (s.has(f)) n++;
        return n;
    }
    public static int echoes(GameState s) { return count(s, ECHOES); }
    public static int truths(GameState s) { return count(s, TRUTHS); }
    /** The hidden third choice ("decide together") appears for a player who listened and looked. */
    public static boolean thorough(GameState s) { return echoes(s) >= NEED_ECHOES && truths(s) >= NEED_TRUTHS; }
}
