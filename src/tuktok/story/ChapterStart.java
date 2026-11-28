package tuktok.story;

import tuktok.core.Text;
import tuktok.model.Fragments;
import tuktok.model.GameState;
import tuktok.model.Items;

/**
 * Chapter select (unlocked after finishing the game once): a fresh game that starts at a chapter, with everything
 * before it already done, exactly as a playthrough would have left it. Each step adds one chapter's results.
 */
public final class ChapterStart {
    private ChapterStart() {}

    /** Places you can start from: chapters 1 to 6, the boss, and the final choice. */
    public static final int COUNT = 8;

    /** The name shown in the chapter list for start point i (1..COUNT). */
    public static String title(int i) {
        if (i == 7) return Text.get("chsel.boss");
        GameState s = new GameState();
        s.setChapter(i == 8 ? 7 : i);
        return new Story().current(s).title();
    }

    private static void flags(GameState s, String... f) { for (String x : f) s.set(x); }
    private static void items(GameState s, String... ids) { for (String id : ids) s.addItem(Items.get(id)); }
    private static void place(GameState s, String room, int tx, int ty) { s.place(room, tx * 16 + 4, ty * 16 + 8); }

    /** A new game (with this seed) that begins at start point `start` (1..COUNT). */
    public static GameState build(int start, long seed) {
        GameState s = new GameState();
        s.setSeed(seed);
        s.set("chapter_select");                        // this run's time does not count as a best time
        // the prologue is done
        flags(s, "c0_intro", "got_letter", "c0_letter", "opened_journal", "memory_started", "hall_whisper", "pbed_enter");
        items(s, "letter");
        s.addClue(Clues.ref("clue.mama_note"));
        s.setChapter(1); place(s, "bedroom", 4, 5);
        if (start >= 2) {                               // the photograph is whole
            flags(s, "ch1_intro", "photo_done", "ch1_end");
            items(s, "photo1", "photo2", "photo3");
            s.addFragment(Fragments.get(1));
            s.addClue(Clues.ref("clue.photo_back"));
            s.setChapter(2); place(s, "hallway", 10, 2);
        }
        if (start >= 3) {                               // the tape and the clock, and the office key
            flags(s, "mother_voice", "got_handh", "tape_done", "clock_done", "tv_event", "got_key");
            items(s, "tape1", "tape2", "tape3", "handh", "handm", "key");
            s.addFragment(Fragments.get(2)); s.addFragment(Fragments.get(3));
            s.addClue(Clues.ref("clue.fridge")); s.addClue(Clues.ref("clue.tape"));
            s.setChapter(3); place(s, "hallway", 18, 2);
        }
        if (start >= 4) {                               // Papa's office is done
            flags(s, "c3_noteclue", "books_done", "doc_done", "pc_done", "c3_frag", "office_distort", "fix_lamp", "fix_pic", "fix_chair", "c3_end");
            items(s, "note", "cabkey", "doc1", "doc2", "doc3");
            s.addFragment(Fragments.get(4));
            s.addClue(Clues.ref("clue.papa_note")); s.addClue(Clues.ref("clue.cabkey")); s.addClue(Clues.ref("clue.calendar"));
            s.addClue(Clues.ref("clue.logbook")); s.addClue(Clues.ref("clue.pc")); s.addClue(Clues.ref("clue.hall"));
            s.setChapter(4); place(s, "loop_hall", 2, 2);
        }
        if (start >= 5) {                               // the hallway and the hiding place
            flags(s, "loop_solved", "got_toy", "got_jacket", "got_brokenphoto", "c4_timeline", "knock_done", "hide_done", "c4_end");
            items(s, "toy", "jacket", "brokenphoto");
            s.addFragment(Fragments.get(5));
            s.addClue(Clues.ref("clue.timeline"));
            s.setChapter(5); place(s, "chase", 6, 10);
        }
        if (start >= 6) {                               // the chase is over: the reconstruction starts
            flags(s, "got_chasekey", "c5_cp2", "chase_door_open", "c5_cp3", "c5_frag", "c5_end");
            s.addFragment(Fragments.get(6));
            s.setChapter(6); place(s, "chase", 28, 17);
        }
        if (start >= 7) flags(s, "reconstructed", "c6_end");          // straight into the boss
        if (start >= 8) {                               // the boss is beaten: the choice
            flags(s, "boss_done");
            s.setChapter(7); place(s, "office_final", 7, 4);
        }
        return s;
    }
}
