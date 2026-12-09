package game.story;

import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.rooms.EmptyLivingRoom;
import game.rooms.PresentLivingRoom;
import game.rooms.TangledRoom;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the MC has to find out in each room. The FIRST time the MC comes into a room, the screen shows the room's current step
 * (top left, "NEW OBJECTIVE"); only then does the objective appear in the notebook. What the notebook shows depends on the PHASE:
 *  - PRESENT (the prologue): no bookmarks, just the current objective of the Present room.
 *  - PAST (the puzzle house): one bookmark per room, each room's own bookmark appears when its notification has popped up.
 *  - ENDGAME (from the moment the chase begins): the room bookmarks are gone; like in the Present, only the current objective
 *    (the emptied living room, then the tangled house) is shown, and each new one replaces the last.
 *
 * Each objective is a list of STEPS. A step is done once its Fact has been reached; the room's current step is the first one not
 * done (steps may be done out of order). Session reports what is true now with learn(); facts only ever add up, so pouring the
 * glass out never takes back "you found the glass". The goal line (ui/hud/GoalLine) shows the current step, the notebook ticks the
 * done ones, and hint() gives the room's hints in turn when the MC is stuck.
 * The lines are a mix of short statements and questions; they only point at what to look at, never say what to do or name
 * anything not yet found (a step is only shown once the steps before it are done).
 * ENCAPSULATION: the table, the set of rooms already announced, the facts reached and the phase are private; Session calls
 * firstVisit(), phase(), learn(), current(); the notebook calls pages(), tabbed(), done(), current(), hints().
 * Each room also keeps the last CLUE found in it (an item's riddle about where to go next, see puzzle/Item.clue), with the fact
 * that retires it once what it points to is done (then the goal line no longer shows it, and the notebook crosses it out).
 * DSA: a LinkedHashMap (room id -> objective, kept in the order of the bookmarks), a HashSet (rooms already announced: once only), a
 * HashMap (room id -> its last clue),
 * an EnumSet of the facts reached (a set that only grows), and per room an ordered array of steps scanned for the first not done.
 */
public final class Objectives {
    /** Which part of the game the notebook is in. */
    public enum Phase { PRESENT, PAST, ENDGAME }

    /** Something true in the game that finishes a step. Session works out which are true now (Session.facts()). */
    public enum Fact {
        RADIO_SOLVED, DOORS_FREE, OFFICE_OPEN,
        MIRROR_SEEN, MIRROR_ITEMS, MIRROR_SOLVED,
        TABLE_FREE, HAS_GLASS, GLASS_FULL, WATER_SOLVED, KEY_TAKEN,
        SAFE_OPEN, VAULT_SOLVED, FRAME_WHOLE
    }

    /** One step of an objective: what to look at, the fact that finishes it (null: never, it is the scene's own goal), and its hints. */
    public static final class Step {
        public final String text;
        final Fact doneWhen;
        private final String[] hints;
        Step(String text, Fact doneWhen, String... hints) { this.text = text; this.doneWhen = doneWhen; this.hints = hints; }
        public List<String> hints() { return List.of(hints); }
    }

    /** One room's objective: the room's name, a short bookmark label, its steps in order, and the room's hints for the notebook. */
    public static final class Objective {
        public final String id, room, tab;
        private final Phase phase;
        private final Step[] steps;
        private final String[] questions;
        Objective(String id, String room, String tab, Phase phase, String[] questions, Step... steps) {
            this.id = id; this.room = room; this.tab = tab; this.phase = phase; this.questions = questions; this.steps = steps;
        }
        /** The first step: what the room is about before anything is done in it. */
        public String title() { return steps[0].text; }
        public List<Step> steps() { return List.of(steps); }
        /** Every step is finished by a fact of the game (not the Present's or the boss's scene), so "2/5" means something. */
        public boolean counted() { for (Step s : steps) if (s.doneWhen == null) return false; return true; }
        public List<String> questions() { return List.of(questions); }
    }

    private static final Map<String, Objective> TABLE = new LinkedHashMap<>();
    static {
        // STORY: placeholder words, like the rest of the lines. Keep them vague: just enough to know what to look at, and never
        // name a puzzle, item, clue or reward the player has not found yet (a step only shows once the steps before it are done).
        add(PresentLivingRoom.ID, "Living Room (now)", "Now", Phase.PRESENT, new String[0],
            new Step("Look around the room and see what the house has kept.", null));
        add(LivingRoom.ID, "Living Room", "Living", Phase.PAST, new String[]{"Not every door will open.", "Shadow clings to some of them."},
            new Step("Shadow clings to two doors. Look around the house.", Fact.DOORS_FREE, "Is there anything a shadow might be afraid of?"),
            new Step("One door is still locked.", Fact.OFFICE_OPEN, "Maybe something in another room opens it."));
        add(Kitchen.ID, "Kitchen", "Kitch.", Phase.PAST, new String[]{"What here could carry water to it?", "Something dark has settled over the table."},
            new Step("Something dark has settled over the table.", Fact.TABLE_FREE, "Has anything chased a shadow away before?"),
            new Step("What here could carry water?", Fact.HAS_GLASS, "Look in the drawers."),
            new Step("Fill it.", Fact.GLASS_FULL, "Where does water come from in a kitchen?"),
            new Step("The pitcher on the table needs water.", Fact.WATER_SOLVED),
            new Step("Take what the pitcher gave.", Fact.KEY_TAKEN));
        add(Bathroom.ID, "Bathroom", "Bath", Phase.PAST, new String[]{"Is the answer in this room?"},
            new Step("Something is wrong with the mirror.", Fact.MIRROR_SEEN, "Stand at the sink and look."),
            new Step("Find what the mirror showed you, around the house.", Fact.MIRROR_ITEMS, "They are not in the bathroom."),
            new Step("Give the mirror back what it showed.", Fact.MIRROR_SOLVED));
        add(MCBedroom.ID, "MC's Bedroom", "Bed", Phase.PAST, new String[]{"There may be a clue somewhere in this room."},
            new Step("Find out what the radio is for.", Fact.RADIO_SOLVED, "Is there anything on the walls?"));
        add(FathersOffice.ID, "Father's Office", "Office", Phase.PAST, new String[]{"Something in this room is locked.", "Is anything on the walls worth a closer look?"},
            new Step("Something in this room is locked.", Fact.SAFE_OPEN, "Did Father write anything down?"),
            new Step("Is anything on the walls worth a closer look?", Fact.VAULT_SOLVED));
        add(EmptyLivingRoom.ID, "Living Room", "Living", Phase.ENDGAME, new String[]{"Something is lying by the front door."},
            new Step("The photo frame is missing something.", Fact.FRAME_WHOLE));
        add(TangledRoom.ID, "Tangled House", "Tangled", Phase.ENDGAME, new String[]{"Father's things could be anywhere in here."},
            new Step("The shadow still holds on to something.", null));
    }
    private static void add(String roomId, String room, String tab, Phase phase, String[] questions, Step... steps) {
        TABLE.put(roomId, new Objective(roomId, room, tab, phase, questions, steps));
    }

    private final Set<String> announced = new HashSet<>();
    private final EnumSet<Fact> reached = EnumSet.noneOf(Fact.class);
    /** A clue and the fact that makes it old news (the thing it points to is done). */
    private static final class Clue {
        private final String text;
        private final Fact until;
        Clue(String text, Fact until) { this.text = text; this.until = until; }
        String text() { return text; }
        Fact until() { return until; }
    }
    private final Map<String, Clue> clues = new HashMap<>();     // room id -> the last clue found there (where to go next)
    private Phase phase = Phase.PRESENT;

    /** Session tells the notebook which part of the game it is in. */
    public void phase(Phase p) { phase = p; }
    /** Does the notebook show one bookmark per room now? (only in the puzzle house) */
    public boolean tabbed() { return phase == Phase.PAST; }

    /** The objective of this room if it is the first time the MC is here (and the room has one); null every time after that. */
    public Objective firstVisit(String roomId) {
        Objective o = TABLE.get(roomId);
        return o != null && announced.add(roomId) ? o : null;
    }

    /** What is true in the game now. The facts reached only ever add up. True if anything new was reached (progress). */
    public boolean learn(Set<Fact> now) { return reached.addAll(now); }
    public boolean reached(Fact f) { return reached.contains(f); }
    /** Every fact reached so far (a copy), for a save point. */
    public Set<Fact> reached() { return EnumSet.copyOf(reached); }
    /** The rooms whose objective has been announced (a copy), for a save point. */
    public Set<String> announced() { return new HashSet<>(announced); }
    /** A loaded save point: these rooms were announced already (no banner again, their bookmarks are in the notebook). */
    public void announced(Set<String> rooms) { announced.addAll(rooms); }

    /** A clue was found in this room (an item's riddle about where to go next); it counts until `until` is reached (null: always). */
    public void clue(String roomId, String text, Fact until) { clues.put(roomId, new Clue(text, until)); }
    /** The room's last clue while it still points somewhere, or null (none, or what it points to is done). */
    public String clue(String roomId) { Clue c = clues.get(roomId); return c == null || c.until != null && reached.contains(c.until) ? null : c.text; }
    /** The room's last clue once it is done with (the notebook crosses it out), or null. */
    public String oldClue(String roomId) { Clue c = clues.get(roomId); return c != null && clue(roomId) == null ? c.text : null; }

    private boolean done(Step s) { return s.doneWhen != null && reached.contains(s.doneWhen); }

    /** The room's current step: the first one not done, or null when every step is done (or the room has no objective). */
    public Step current(String roomId) {
        Objective o = TABLE.get(roomId);
        if (o == null) return null;
        for (Step s : o.steps) if (!done(s)) return s;
        return null;
    }
    /** Every step of the room is done. */
    public boolean finished(String roomId) { return TABLE.containsKey(roomId) && current(roomId) == null; }

    /** The steps already done in this room, in order (the notebook ticks them). Steps after the current one are never shown. */
    public List<Step> done(String roomId) {
        List<Step> out = new ArrayList<>();
        Objective o = TABLE.get(roomId);
        if (o != null) for (Step s : o.steps) if (done(s)) out.add(s);
        return out;
    }

    /** The hints for the room now: the current step's own hints first, then the room's notebook questions. */
    public List<String> hints(String roomId) {
        List<String> out = new ArrayList<>();
        Objective o = TABLE.get(roomId);
        if (o == null) return out;
        Step s = current(roomId);
        if (s != null) out.addAll(s.hints());
        out.addAll(o.questions());
        return out;
    }
    /** Hint number n (they take turns), or null when the room has none. */
    public String hint(String roomId, int n) {
        List<String> h = hints(roomId);
        return h.isEmpty() ? null : h.get(Math.floorMod(n, h.size()));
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
    /** The objective of this room, or null. */
    public static Objective of(String roomId) { return TABLE.get(roomId); }
    /** Every objective, in order (used by the test). */
    public static List<Objective> all() { return new ArrayList<>(TABLE.values()); }
}
