package tuktok.story;

import tuktok.core.Text;
import tuktok.model.GameState;

/**
 * Clues are saved as "@key" (for example "@clue.fridge"), not as finished sentences, so the Journal can show them in
 * whichever language is chosen. This class turns a saved clue into the text to show. Saves from older versions hold
 * the English sentence itself; those are shown unchanged.
 */
public final class Clues {
    private Clues() {}

    private static PuzzleKit.Plan plan;
    private static long planSeed;

    /** The value to store with GameState.addClue for a clue key. */
    public static String ref(String key) { return "@" + key; }

    /** The readable text of a saved clue. */
    public static String text(GameState s, String saved) {
        if (!saved.startsWith("@")) return saved;
        String t = Text.get(saved.substring(1));
        t = t.replace("{knock}", s.knockText()).replace("{date}", s.dateText());
        if (t.contains("{journal}") || t.contains("{tape}") || t.contains("{log}") || t.contains("{hall}") || t.contains("{timeline}")) {
            PuzzleKit.Plan p = plan(s);
            t = t.replace("{journal}", p.journalClue()).replace("{tape}", p.tapeClue()).replace("{log}", p.logClue()).replace("{hall}", p.hallSaying());
            t = t.replace("{timeline}", p.timelineClue());
        }
        return t;
    }

    /** All clues as readable text joined together (used by the tests to search them). */
    public static String all(GameState s) {
        StringBuilder sb = new StringBuilder();
        for (String c : s.clues()) sb.append(text(s, c)).append('\n');
        return sb.toString();
    }

    /** The plan only depends on the seed, so the last one is kept instead of rebuilding it every frame. */
    private static synchronized PuzzleKit.Plan plan(GameState s) {
        if (plan == null || planSeed != s.seed()) { plan = new PuzzleKit.Plan(s); planSeed = s.seed(); }
        return plan;
    }
}
