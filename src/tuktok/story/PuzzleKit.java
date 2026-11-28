package tuktok.story;

import tuktok.core.Text;
import tuktok.model.GameState;
import tuktok.puzzle.ArrangePuzzle.Piece;

import java.util.*;

/**
 * Builds this game's randomised puzzle details from the game seed: where things are hidden, which events appear
 * in the three text puzzles, and the clue documents that explain how to solve them. The puzzle screens themselves
 * only show the situation; the way to solve them is written in documents found around the house.
 * The event texts are in en.properties as pz.journal.N, pz.tape.N and pz.log.N (listed in the order they happened).
 */
public final class PuzzleKit {
    private PuzzleKit() {}

    // ---- event pools: how many events each has, in the order they really happened ------------------
    private static final int JOURNAL = 6, TAPE = 5, LOG = 5;
    private static final String[] HALL = {"pic", "lamp", "door", "clock", "chair"};

    /** Everything random about one game, derived from its seed. Build it once and read from it. */
    public static final class Plan {
        public final Map<String, String> photoSpots = new LinkedHashMap<>();   // spot -> item id (null = empty)
        public final Map<String, String> livingSpots = new LinkedHashMap<>();
        public final Map<String, String> docSpots = new LinkedHashMap<>();
        public final int handhSpot;
        private final int[] journal, tape, log;
        private final String[] hall;
        /** The relative statements written in each clue document (see Facts). */
        private final List<Facts.Fact> journalFacts, tapeFacts, logFacts, timelineFacts;

        public Plan(GameState s) {
            Random r = s.rng("spots");
            fill(photoSpots, r, new String[]{"bed", "shelf", "dresser", "bin", "chair"}, new String[]{"photo1", "photo2", "photo3"});
            fill(livingSpots, r, new String[]{"sofa", "counterA", "counterB", "dining", "chairL", "chairR"}, new String[]{"tape1", "tape2", "tape3", "handm"});
            docSpots.put("cabinet", "doc1");                                     // always locked until the journals are solved
            fill(docSpots, r, new String[]{"bin", "dresser", "chair"}, new String[]{"doc2", "doc3"});
            handhSpot = r.nextInt(4);
            Random t = s.rng("text");
            journal = pick(t, JOURNAL, 4); tape = pick(t, TAPE, 3); log = pick(t, LOG, 3);
            journalFacts = Facts.generate(4, t); tapeFacts = Facts.generate(3, t); logFacts = Facts.generate(3, t);
            timelineFacts = Facts.generate(6, s.rng("timeline"));
            List<String> ids = new ArrayList<>(Arrays.asList(HALL));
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
        public List<Piece> journalPieces() { return pieces("journal", journal); }
        public List<Piece> tapePieces() { return pieces("tape", tape); }
        public List<Piece> logPieces() { return pieces("log", log); }
        private static List<Piece> pieces(String pool, int[] idx) {
            List<Piece> ps = new ArrayList<>();
            for (int i : idx) ps.add(new Piece(Text.get("pz." + pool + "." + i + ".card"), null, null, i));
            return ps;
        }
        public String journalClue() { return Text.get("pz.journal.lead", Facts.render(journalFacts, names("journal", journal))); }
        public String tapeClue() { return Text.get("pz.tape.lead", Facts.render(tapeFacts, names("tape", tape))); }
        public String logClue() { return Text.get("pz.log.lead", Facts.render(logFacts, names("log", log))); }
        public List<String> journalKeys() { return Arrays.asList(names("journal", journal)); }
        public List<String> tapeKeys() { return Arrays.asList(names("tape", tape)); }
        public List<String> logKeys() { return Arrays.asList(names("log", log)); }
        /** Short names of the chosen events, earliest first. */
        private static String[] names(String pool, int[] idx) {
            String[] k = new String[idx.length];
            for (int i = 0; i < idx.length; i++) k[i] = Text.get("pz." + pool + "." + idx[i] + ".key");
            return k;
        }
        public List<Facts.Fact> journalFacts() { return journalFacts; }
        public List<Facts.Fact> tapeFacts() { return tapeFacts; }
        public List<Facts.Fact> logFacts() { return logFacts; }

        // ---- the memory reconstruction: Mama's page in Papa's jacket says what came before what ----
        public List<Facts.Fact> timelineFacts() { return timelineFacts; }
        /** Short names of the six memories, earliest first (fragment ids sorted by when they happened). */
        public static String[] memoryNames() {
            String[] k = new String[6];
            for (tuktok.model.MemoryFragment f : tuktok.model.Fragments.ALL) k[f.chrono() - 1] = Text.get("frag." + f.id() + ".key");
            return k;
        }
        public String timelineClue() { return Text.get("clue.timeline.text", Facts.render(timelineFacts, memoryNames())); }

        // ---- the looping hallway ----
        public String[] hallOrder() { return hall; }
        public String adjective(String id) { return Text.has("pz.hall." + id) ? Text.get("pz.hall." + id) : "?"; }
        public String hallSaying() { return Text.get("pz.hall.saying", adjective(hall[0]), adjective(hall[1]), adjective(hall[2])); }
    }
}
