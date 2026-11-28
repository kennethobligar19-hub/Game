package tuktok.story;

import tuktok.model.GameState;
import tuktok.puzzle.ArrangePuzzle.Piece;

import java.util.*;

/**
 * Builds this game's randomised puzzle details from the game seed: where things are hidden, which events appear
 * in the three text puzzles, and the clue documents that explain how to solve them. The puzzle screens themselves
 * only show the situation; the way to solve them is written in documents found around the house.
 */
public final class PuzzleKit {
    private PuzzleKit() {}

    // ---- event pools, each listed in the order the events really happened -------------------------
    private static final String[][] JOURNAL = {
        {"The first note slid under our door. No name.", "the note"},
        {"A stranger took pictures of the house from a car.", "the stranger"},
        {"Two men now watch the house from the corner.", "the watchers"},
        {"They offered money to keep quiet. I said no.", "the offer"},
        {"A phone call: they know which school the child attends.", "the call"},
        {"I moved the papers under the office floor.", "the floorboard"}};
    private static final String[][] TAPE = {
        {"\"...another note by the door tonight. No name.\"", "the note by the door"},
        {"\"...I cannot sleep. What if they come inside?\"", "her fear of them coming inside"},
        {"\"...Papa says it will pass. He hums to calm me.\"", "Papa humming"},
        {"\"...he keeps every paper safe, just in case.\"", "the papers"},
        {"\"...whatever happens, tell the child we were happy.\"", "the promise to the child"}};
    private static final String[][] LOG = {
        {"A note under the door. No signature.", "the note"},
        {"Two men outside the house again, until dawn.", "the men outside"},
        {"A phone call. They know the school.", "the call about the school"},
        {"A man followed me to the market.", "the man at the market"},
        {"Copied the papers. Copies hidden in three places.", "the copies"}};
    private static final String[][] HALL = {   // id, adjective
        {"pic", "crooked"}, {"lamp", "dark"}, {"door", "scratched"}, {"clock", "stopped"}, {"chair", "overturned"}};

    /** Everything random about one game, derived from its seed. Build it once and read from it. */
    public static final class Plan {
        public final Map<String, String> photoSpots = new LinkedHashMap<>();   // spot -> item id (null = empty)
        public final Map<String, String> livingSpots = new LinkedHashMap<>();
        public final Map<String, String> docSpots = new LinkedHashMap<>();
        public final int handhSpot;
        private final int[] journal, tape, log;
        private final String[] hall;

        public Plan(GameState s) {
            Random r = s.rng("spots");
            fill(photoSpots, r, new String[]{"bed", "shelf", "dresser", "bin", "chair"}, new String[]{"photo1", "photo2", "photo3"});
            fill(livingSpots, r, new String[]{"sofa", "counterA", "counterB", "dining", "chairL", "chairR"}, new String[]{"tape1", "tape2", "tape3", "handm"});
            docSpots.put("cabinet", "doc1");                                     // always locked until the journals are solved
            fill(docSpots, r, new String[]{"bin", "dresser", "chair"}, new String[]{"doc2", "doc3"});
            handhSpot = r.nextInt(4);
            Random t = s.rng("text");
            journal = pick(t, JOURNAL.length, 4); tape = pick(t, TAPE.length, 3); log = pick(t, LOG.length, 3);
            List<String> ids = new ArrayList<>(); for (String[] h : HALL) ids.add(h[0]);
            Collections.shuffle(ids, s.rng("hall"));
            hall = new String[]{ids.get(0), ids.get(1), ids.get(2)};
        }
        private static void fill(Map<String, String> out, Random r, String[] pool, String[] items) {
            List<String> spots = new ArrayList<>(Arrays.asList(pool));
            Collections.shuffle(spots, r);
            for (int i = 0; i < spots.size(); i++) out.put(spots.get(i), i < items.length ? items[i] : null);
        }
        private static int[] pick(Random r, int n, int k) {
            List<Integer> all = new ArrayList<>(); for (int i = 0; i < n; i++) all.add(i);
            Collections.shuffle(all, r);
            int[] out = new int[k]; for (int i = 0; i < k; i++) out[i] = all.get(i);
            Arrays.sort(out);
            return out;
        }

        // ---- the three text puzzles: the cards say what happened, the document says in which order ----
        public List<Piece> journalPieces() { return pieces(JOURNAL, journal); }
        public List<Piece> tapePieces() { return pieces(TAPE, tape); }
        public List<Piece> logPieces() { return pieces(LOG, log); }
        private static List<Piece> pieces(String[][] pool, int[] idx) {
            List<Piece> ps = new ArrayList<>();
            for (int i : idx) ps.add(new Piece(pool[i][0], null, null, i));
            return ps;
        }
        public String journalClue() { return "Read my journals the way the fear grew: " + sentence(JOURNAL, journal) + "."; }
        public String tapeClue() { return "Mama's label on the tape: 'So it makes sense when I play it: " + sentence(TAPE, tape) + ".'"; }
        public String logClue() { return "Papa's calendar, with a mark on each day: " + sentence(LOG, log) + "."; }
        public List<String> journalKeys() { return keys(JOURNAL, journal); }
        public List<String> tapeKeys() { return keys(TAPE, tape); }
        public List<String> logKeys() { return keys(LOG, log); }
        private static List<String> keys(String[][] pool, int[] idx) { List<String> k = new ArrayList<>(); for (int i : idx) k.add(pool[i][1]); return k; }
        private static String sentence(String[][] pool, int[] idx) {
            String[] lead = {"first ", ", then ", ", then ", ", and last "};
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < idx.length; i++) {
                String l = idx.length == 3 && i == 2 ? ", and last " : lead[i];
                sb.append(l).append(pool[idx[i]][1]);
            }
            return sb.toString();
        }

        // ---- the looping hallway ----
        public String[] hallOrder() { return hall; }
        public String adjective(String id) { for (String[] h : HALL) if (h[0].equals(id)) return h[1]; return "?"; }
        public String hallSaying() {
            return "Papa used to say: 'When the house lies to you, look at what is " + adjective(hall[0]) + ", then what is "
                    + adjective(hall[1]) + ", then what is " + adjective(hall[2]) + ".'";
        }
    }
}
