package game.story;

import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.rooms.MemoryRoom;
import game.rooms.PresentLivingRoom;
import game.rooms.TangledRoom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the MC has to find out in each room. The FIRST time he comes into a room, the screen shows its short `title` (top left,
 * "OBJECTIVE UPDATED"); only then does the objective appear in the notebook. The notebook has no "Notes" page. What it shows depends on the PHASE:
 *  - PRESENT (the prologue): no bookmarks, just the current objective of the Present room.
 *  - PAST (the puzzle house): one bookmark per room, each room's own bookmark appears when its notification has popped up.
 *  - ENDGAME (from the moment the chase begins): the room bookmarks are gone; like in the Present, only the current objective
 *    (the hidden room, then the tangled house) is shown, and each new one replaces the last.
 * The lines are a mix of short statements and questions; they only point at what to look at, never say what to do or name anything not yet found.
 * ENCAPSULATION: the table, the set of rooms already announced and the phase are private; Session calls firstVisit(), phase(); the notebook calls pages(), tabbed().
 * DSA: a LinkedHashMap (room id -> objective, kept in the order of the bookmarks) and a HashSet (rooms already announced: once only).
 */
public final class Objectives {
    /** Which part of the game the notebook is in. */
    public enum Phase { PRESENT, PAST, ENDGAME }

    /** One room's objective: a short line for the screen, a short bookmark label, and the questions for the notebook page. */
    public static final class Objective {
        public final String id, room, tab, title;
        private final Phase phase;
        private final String[] questions;
        Objective(String id, String room, String tab, String title, Phase phase, String... questions) {
            this.id = id; this.room = room; this.tab = tab; this.title = title; this.phase = phase; this.questions = questions;
        }
        public List<String> questions() { return List.of(questions); }
    }

    private static final Map<String, Objective> TABLE = new LinkedHashMap<>();
    static {
        // STORY: placeholder words, like the rest of the lines. Keep them vague: just enough to know what to look at, and never
        // name a puzzle, item, clue or reward the player has not found yet.
        add(PresentLivingRoom.ID, "Living Room (now)", "Now", "Look around the room and see what the house has kept.", Phase.PRESENT);
        add(LivingRoom.ID, "Living Room", "Living", "Find your way around the house.", Phase.PAST,
            "Not every door will open.",
            "Shadow clings to some of them.");
        add(Kitchen.ID, "Kitchen", "Kitch.", "The pitcher on the table needs something.", Phase.PAST,
            "What here could carry water to it?",
            "Something dark has settled over the table.");
        add(Bathroom.ID, "Bathroom", "Bath", "Something is wrong with the mirror.", Phase.PAST,
            "Is the answer in this room?");
        add(MCBedroom.ID, "MC's Bedroom", "Bed", "Find out what the radio is for.", Phase.PAST,
            "There may be a clue somewhere in this room.");
        add(FathersOffice.ID, "Father's Office", "Office", "Find out what Father kept in here.", Phase.PAST,
            "Something in this room is locked.",
            "Is anything on the walls worth a closer look?");
        add(MemoryRoom.ID, "Hidden Room", "Hidden", "The photo frame is missing something.", Phase.ENDGAME,
            "Something is lying on the floor.");
        add(TangledRoom.ID, "Tangled House", "Tangled", "The shadow still holds on to something.", Phase.ENDGAME,
            "Father's things could be anywhere in here.");
    }
    private static void add(String roomId, String room, String tab, String title, Phase phase, String... questions) {
        TABLE.put(roomId, new Objective(roomId, room, tab, title, phase, questions));
    }

    private final Set<String> announced = new HashSet<>();
    private Phase phase = Phase.PRESENT;

    /** Session tells the notebook which part of the game it is in. */
    public void phase(Phase p) { phase = p; }
    /** Does the notebook show one bookmark per room now? (only in the puzzle house) */
    public boolean tabbed() { return phase == Phase.PAST; }

    /** The objective of this room if it is the first time he is here (and the room has one); null every time after that. */
    public Objective firstVisit(String roomId) {
        Objective o = TABLE.get(roomId);
        return o != null && announced.add(roomId) ? o : null;
    }

    /** What the notebook shows now. PAST: every announced room, in order (one bookmark each). PRESENT / ENDGAME: only the newest announced objective of that phase. */
    public List<Objective> pages() {
        List<Objective> out = new ArrayList<>();
        for (Map.Entry<String, Objective> e : TABLE.entrySet())
            if (e.getValue().phase == phase && announced.contains(e.getKey())) out.add(e.getValue());
        return phase == Phase.PAST || out.isEmpty() ? out : List.of(out.get(out.size() - 1));
    }

    /** Does this room have an objective at all? (used by the test) */
    public static boolean has(String roomId) { return TABLE.containsKey(roomId); }
}
