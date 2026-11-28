package tuktok.story;

import tuktok.core.Text;
import tuktok.ds.RoomGraph;
import tuktok.gfx.Assets;
import tuktok.model.GameState;
import tuktok.model.Items;
import tuktok.puzzle.ArrangePuzzle;
import tuktok.puzzle.ArrangePuzzle.Piece;
import tuktok.puzzle.ClockPuzzle;
import tuktok.puzzle.CodePuzzle;
import tuktok.puzzle.RhythmPuzzle;
import tuktok.world.*;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Builds every room (layout, furniture, puzzles) from the current game state, so saves restore cleanly. Text is in en.properties under "w.". */
public class WorldBuilder {
    private static final int T = Room.T;
    private final GameState s;
    private final Map<String, Room> rooms = new LinkedHashMap<>();
    private final RoomGraph graph = new RoomGraph();
    private final PuzzleKit.Plan plan;
    private final SequenceLock hallLock;

    public WorldBuilder(GameState s) {
        this.s = s;
        this.plan = new PuzzleKit.Plan(s);
        this.hallLock = new SequenceLock(plan.hallOrder());
        for (Room r : new Room[]{pEntry(), pHall(), pBedroom(), bedroom(), hallway(), living(), office("office", false), office("office_final", true), loopHall(), hiding(), chase(), storeroom()}) rooms.put(r.id, r);
        graph.connect("p_entry", "p_hall");
        graph.connect("p_hall", "p_bedroom");
        graph.connect("bedroom", "hallway");
        graph.connect("hallway", "living");
        graph.connect("hallway", "office");
        graph.connect("hallway", "storeroom");
        graph.connect("p_hall", "office_final");
        graph.connect("loop_hall", "hiding");
    }
    public Map<String, Room> rooms() { return rooms; }
    public PuzzleKit.Plan plan() { return plan; }
    public RoomGraph graph() { return graph; }

    private static String[] none() { return new String[0]; }
    private static String t(String key) { return Text.get(key); }
    private static Room room(String id, int w, int h, String floor) { return new Room(id, t("room." + id), w, h, floor); }

    /** One piece of furniture that may or may not hide an item, depending on this game's random plan. */
    private Searchable spot(String sprite, double x, double y, double solidH, String itemId, String requires, String foundKey, String emptyKey, String lockedKey) {
        String found = t(foundKey);
        if (itemId != null) {
            String what = itemId.startsWith("photo") ? "w.found.photo" : itemId.startsWith("tape") ? "w.found.tape" : itemId.equals("handm") ? "w.found.handm" : "w.found.doc";
            found = found + " " + t(what);
        }
        return new Searchable(sprite, x, y, solidH, itemId, requires, found, t(emptyKey), lockedKey == null ? null : t(lockedKey));
    }

    // ------------------------------------------------------------------ the present-day house (prologue / tutorial)
    private void cobwebs(Room r, int rightTile) {
        r.add(new Prop("cobweb_l", T, T, 0).onGround());
        r.add(new Prop("cobweb_r", rightTile * T, T, 0).onGround());
    }
    private void windowShaft(Room r, int tx) {
        r.add(new Prop("old_window", tx * T, 0, 0).onGround());
        r.add(new Prop("light_shaft", tx * T - 7, T, 0).sprite(st -> st.has("boss_done") ? "light_shaft_sun" : "light_shaft").onGround());   // morning sun at the end
    }
    /** Furniture under a sheet in the present-day house. At the end Mama has pulled the sheets off. */
    private Inspectable sheeted(String covered, String bare, double x, double y, double solidH, String prompt, String key) {
        Inspectable i = new Inspectable(covered, x, y, solidH, t(prompt), c -> {
            if (c.state().has("boss_done")) { c.say(t("w.sheets_off")); return; }
            if (key.equals("w.p_entry.sofa")) { c.audio().creak(); c.say(Text.lines(key)); }
            else c.say(t(key));
        });
        i.sprite(st -> st.has("boss_done") ? bare : covered);
        return i;
    }

    private Room pEntry() {
        Room r = room("p_entry", 20, 11, "floor_old").present().carve(1, 1, 18, 9, '.').carve(4, 3, 10, 7, ',').darkness(0.64).lightWhen("boss_done", 0.36);
        windowShaft(r, 5); windowShaft(r, 12); cobwebs(r, 18);
        r.add(new Inspectable("old_door", 2 * T, 0, 0, t("w.p_entry.door.prompt"), c -> c.say(t("w.p_entry.door"))).onGround());
        r.add(sheeted("covered_sofa", "old_sofa", 4 * T, 6 * T, 14, "w.lift_sheet", "w.p_entry.sofa"));
        r.add(sheeted("covered_shelf", "old_bookshelf", 8 * T, T, 20, "w.examine", "w.p_entry.shelf"));
        // Mama's message on the old answering machine (the light blinks until you play it)
        r.add(new Prop("old_table_low", 4 * T, 2 * T, 8));
        Inspectable phone = new Inspectable("old_phone", 4 * T, 2 * T - 6, 0, t("w.p_entry.phone.prompt"), c -> {
            c.audio().tick();
            c.state().addClue(Clues.ref("clue.voicemail"));
            if (!c.state().has("heard_voicemail")) c.flag("heard_voicemail");
            c.say(Text.lines("w.p_entry.phone"));
        });
        phone.blink("old_phone_lit", st -> !st.has("heard_voicemail"));
        phone.reach(10).front(3);
        r.add(phone);
        // the home altar: the Santo Nino, and the envelope the police gave back with Papa's belongings
        r.add(new Inspectable("old_altar_unlit", 14 * T, T, 10, t("w.p_entry.altar.prompt"), c -> {
            c.state().addClue(Clues.ref("clue.effects"));
            if (!c.state().has("read_effects")) c.flag("read_effects");
            c.say(Text.lines("w.p_entry.altar", s.knockText()));
        }));
        r.add(new Inspectable("old_clock_done", 11 * T, T, 20, t("w.p_entry.clock.prompt"), c -> {
            c.state().addClue(Clues.ref("clue.clock_present"));
            c.say(Text.get("w.p_entry.clock", s.knockText()));
        }));
        r.add(new Prop("old_table_low", 14 * T, 6 * T, 8));
        if (!s.has("got_letter")) r.add(new Pickup("letter", 14 * T + 8, 6 * T + 4, t("w.p_entry.letter")));
        r.add(sheeted("covered_chair", "old_chair", 12 * T + 2, 7 * T, 8, "w.examine", "w.p_entry.chair"));
        r.add(new Prop("covered_chair", 17 * T + 2, 7 * T, 8).sprite(st -> st.has("boss_done") ? "old_chair" : "covered_chair"));
        r.add(new Prop("puddle", 7 * T, 8 * T, 0).onGround());
        r.add(new DoorWay(16 * T, 0, "p_hall", 2, 1, st -> !st.has("opened_journal"), t("w.p_entry.hall_locked")).old());
        return r;
    }

    private Room pHall() {
        Room r = room("p_hall", 22, 6, "floor_hall_old").present().carve(1, 1, 20, 4, '.').carve(3, 3, 18, 3, ',').darkness(0.68).lightWhen("boss_done", 0.42);
        cobwebs(r, 20);
        r.add(new DoorWay(2 * T, 0, "p_entry", 16, 1, null, "").old());
        r.add(new DoorWay(10 * T, 0, "p_bedroom", 12, 1, null, "").old());
        r.add(new DoorWay(19 * T, 0, "office_final", 7, 1, st -> !st.has("boss_done"), t("w.p_hall.office_locked")).old());
        r.add(new Prop("old_pic_straight", 5 * T, 0, 0).onGround());
        r.add(new Prop("old_pic_tilt", 8 * T, 0, 0).onGround());
        r.add(new Prop("old_pic_straight", 14 * T, 0, 0).onGround());
        // the newspaper's version of that night, pinned to the wall
        Inspectable clip = new Inspectable("old_clipping", 12 * T, 0, 0, t("w.p_hall.clipping.prompt"), c -> {
            c.state().addClue(Clues.ref("clue.clipping"));
            if (!c.state().has("read_clipping")) c.flag("read_clipping");
            c.say(Text.lines("w.p_hall.clipping"));
        });
        clip.reach(16).onGround();
        r.add(clip);
        r.add(new Prop("old_lamp_on", 7 * T + 4, T, 6).flicker("old_lamp_off"));
        r.add(new Prop("old_lamp_on", 16 * T + 4, T, 6).flicker("old_lamp_off"));
        r.add(new TriggerZone(8 * T, T, 4 * T, 3 * T, "hall_whisper", c -> {
            c.audio().whisper(); c.shake(1, 0.4);
            c.say(Text.lines("w.p_hall.whisper"));
        }));
        return r;
    }

    private Room pBedroom() {
        Room r = room("p_bedroom", 14, 10, "floor_old").present().carve(1, 1, 12, 8, '.').carve(4, 4, 9, 7, ',').darkness(0.66).lightWhen("boss_done", 0.4);
        windowShaft(r, 3); windowShaft(r, 9); cobwebs(r, 12);
        r.add(sheeted("covered_bed", "old_bed", T, T, 26, "w.lift_sheet", "w.p_bedroom.bed"));
        r.add(sheeted("covered_shelf", "old_bookshelf", 6 * T, T, 20, "w.examine", "w.p_bedroom.shelf"));
        r.add(new Inspectable("old_dresser", 10 * T, T, 12, t("w.p_bedroom.dresser.prompt"), c -> c.say(t("w.p_bedroom.dresser"))));
        r.add(new Prop("old_desk", 9 * T, 6 * T, 12));
        Inspectable frame = new Inspectable("old_frame_torn", 9 * T + 8, 6 * T - 10, 0, t("w.p_bedroom.frame.prompt"), c -> {
            GameState st = c.state();
            if (st.has("memory_started")) return;
            st.set("memory_started");
            c.sayThen(() -> { c.audio().knock(); c.shake(3, 0.8); c.flash(tuktok.core.Fx.PINK, 0.6); c.startMemory(); },
                Text.lines("w.p_bedroom.frame", s.dateText()));
        });
        frame.reach(16).front(20);
        frame.showIf(st -> !st.has("boss_done"));
        frame.goal(st -> !st.has("memory_started"));
        r.add(frame);
        Inspectable whole = new Inspectable("old_frame_done", 9 * T + 8, 6 * T - 10, 0, t("w.p_bedroom.photo.prompt"), c -> c.say(Text.lines("w.p_bedroom.photo")));
        whole.reach(16).front(20);
        whole.showIf(st -> st.has("boss_done"));
        r.add(whole);
        r.add(new TriggerZone(11 * T, T, 2 * T, 2 * T, "pbed_enter", c -> {
            c.audio().creak();
            c.say(Text.lines("w.p_bedroom.enter"));
        }));
        r.add(new DoorWay(12 * T, 0, "p_hall", 10, 1, null, "").old());
        return r;
    }

    // ------------------------------------------------------------------ bedroom
    private Room bedroom() {
        Room r = room("bedroom", 14, 10, "floor_wood").carve(1, 1, 12, 8, '.').carve(4, 4, 9, 7, ',').darkness(0.32).lightWhen("photo_done", 0.22);
        r.add(new Prop("window", 3 * T, 0, 0).onGround());
        r.add(new Prop("window", 9 * T, 0, 0).onGround());
        r.add(new Prop("lamp_off", 12 * T + 4, 4 * T, 6).sprite(st -> st.has("photo_done") ? "lamp_on" : "lamp_off"));
        // Five places a child might hide things; three of them hold a piece of the photograph (which three changes every game).
        Map<String, String> p = plan.photoSpots;
        r.add(spot("bed", T, T, 26, p.get("bed"), null, "w.bedroom.bed.found", "w.bedroom.bed.empty", null));
        r.add(spot("bookshelf", 6 * T, T, 20, p.get("shelf"), null, "w.bedroom.shelf.found", "w.bedroom.shelf.empty", null));
        r.add(spot("dresser", 9 * T, T, 12, p.get("dresser"), null, "w.bedroom.dresser.found", "w.bedroom.dresser.empty", null));
        r.add(spot("wastebin", 11 * T + 2, 7 * T + 2, 8, p.get("bin"), null, "w.bedroom.bin.found", "w.bedroom.bin.empty", null));
        r.add(spot("chair", 2 * T + 2, 7 * T, 8, p.get("chair"), null, "w.bedroom.chair.found", "w.bedroom.chair.empty", null));
        r.add(new Prop("desk", 9 * T, 6 * T, 12));
        Station frame = new Station("frame_torn", 9 * T + 8, 6 * T - 10, 0, t("w.bedroom.frame.prompt"), "photo_done", new String[]{"photo1", "photo2", "photo3"},
                t("w.bedroom.frame.missing"), t("w.bedroom.frame.done"),
                () -> new ArrangePuzzle(t("puz.photo.title"), t("puz.arrange.help"), photoPieces(), false, s.seed()), null);
        frame.sprite(st -> st.has("photo_done") ? "frame_done" : "frame_torn").reach(16).front(20);
        r.add(frame);
        r.add(new Echo("father", 8, 3, 1, t("echo.papa"), Text.lines("echo.bedroom"), null).showWhen(st -> !st.has("photo_done")).tag("papa_bedroom"));
        r.add(new DoorWay(12 * T, 0, "hallway", 2, 1, st -> !st.has("photo_done"), t("w.bedroom.locked")));
        return r;
    }
    private List<Piece> photoPieces() {
        BufferedImage full = Assets.img("photo_full");
        List<Piece> ps = new ArrayList<>();
        for (int i = 0; i < 3; i++) ps.add(new Piece("", null, full.getSubimage(i * 16, 0, 16, 32), i));
        return ps;
    }

    // ------------------------------------------------------------------ hallway
    private Room hallway() {
        // The hallway shows how far you have come: the rebuilt photograph hangs here, the crooked pictures
        // straighten, and the lamps come back on once the clock is running again.
        Room r = room("hallway", 22, 6, "floor_hall").carve(1, 1, 20, 4, '.').carve(3, 3, 18, 3, ',').darkness(0.5)
                .lightWhen("clock_done", 0.36).lightWhen("tv_event", 0.32);
        r.add(new DoorWay(2 * T, 0, "bedroom", 12, 1, null, ""));
        r.add(new DoorWay(10 * T, 0, "living", 10, 1, null, ""));
        r.add(new DoorWay(19 * T, 0, "office", 7, 1, st -> !st.hasItem("key"), t("w.hallway.office_locked")));
        r.add(new DoorWay(6 * T, 0, "storeroom", 2, 1, st -> st.chapter() != 3, t("w.hallway.store_locked")));
        r.add(new Prop("pic_tilt", 4 * T, 0, 0).sprite(st -> st.has("photo_done") ? "pic_family" : "pic_tilt").onGround());
        r.add(new Prop("pic_tilt", 14 * T, 0, 0).sprite(st -> st.has("tape_done") ? "pic_straight" : "pic_tilt").onGround());
        r.add(new Prop("lamp_off", 7 * T + 4, T, 6).sprite(st -> st.has("clock_done") ? "lamp_on" : "lamp_off"));
        r.add(new Prop("lamp_off", 16 * T + 4, T, 6).sprite(st -> st.has("clock_done") ? "lamp_on" : "lamp_off"));
        return r;
    }

    // ------------------------------------------------------------------ living room & kitchen
    private Room living() {
        Room r = room("living", 22, 13, "floor_wood").carve(1, 1, 20, 11, '.').carve(2, 5, 10, 10, ',').carve(13, 1, 20, 11, 'K').darkness(0.4)
                .lightWhen("clock_done", 0.36).lightWhen("tv_event", 0.3);
        String time = s.knockText();
        r.add(new DoorWay(10 * T, 0, "hallway", 10, 1, null, ""));
        r.add(new TriggerZone(9 * T, T, 2 * T, 2 * T, "mother_voice", c -> c.say(t("w.living.mother_voice"))));
        r.add(new AnimatedProp(new String[]{"tv0", "tv1", "tv2", "tv3"}, 3 * T, T, 16, 6, st -> st.has("tv_event")));
        Station clock = new Station("clock_broken", 7 * T, T, 20, t("w.living.clock.prompt"), "clock_done", new String[]{"handh", "handm"},
                t("w.living.clock.missing"), Text.get("w.living.clock.done", time),
                () -> new ClockPuzzle(s.knockHour(), s.knockMinute()),
                c -> c.gainFragment(2, () -> c.say(Text.get("w.living.clock.solved", time))));
        clock.sprite(st -> st.has("clock_done") ? "clock_done" : "clock_broken");
        r.add(clock);
        r.add(new Prop("table_low", 5 * T, 6 * T, 8));
        r.add(new Prop("lamp_off", 2 * T, T, 6).sprite(st -> st.has("tape_done") ? "lamp_on" : "lamp_off"));
        // the radio on its side table: the news that every family on the street was hearing
        r.add(new Prop("table_low", T, 4 * T, 8));
        Inspectable radio = new Inspectable("radio", T, 4 * T - 6, 0, t("w.living.radio.prompt"), c -> {
            c.audio().glitch();
            c.state().addClue(Clues.ref("clue.radio"));
            if (!c.state().has("heard_radio")) c.flag("heard_radio");
            c.say(Text.lines("w.living.radio"));
        });
        radio.sprite(st -> st.has("heard_radio") ? "radio_on" : "radio").reach(10).front(3);
        r.add(radio);
        // Mama's altar: the Santo Nino in its red robe, Papa's wooden rosary in its hand
        Inspectable altar = new Inspectable("altar", 8 * T + 8, T, 10, t("w.living.altar.prompt"), c -> c.say(Text.lines("w.living.altar")));
        altar.reach(10);
        r.add(altar);
        Station rec = new Station("recorder", 5 * T, 6 * T - 6, 0, t("w.living.rec.prompt"), "tape_done", new String[]{"tape1", "tape2", "tape3"},
                t("w.living.rec.missing"), t("w.living.rec.done"),
                () -> new ArrangePuzzle(t("puz.tape.title"), t("puz.arrange.help"), plan.tapePieces(), false, s.seed()),
                c -> c.gainFragment(3, () -> c.say(t("w.living.rec.solved"))));
        rec.sprite(st -> st.has("tape_done") ? "recorder_done" : "recorder").reach(10).front(3);
        r.add(rec);
        // Six places where Mama might have hidden something; four hold items this game (three tape strips and the minute hand).
        Map<String, String> p = plan.livingSpots;
        String empty = "w.living.empty";
        r.add(spot("sofa", 3 * T, 8 * T, 16, p.get("sofa"), null, "w.living.sofa", empty, null));
        r.add(spot("counter", 13 * T, T, 12, p.get("counterA"), null, "w.living.counterA", empty, null));
        r.add(spot("counter", 15 * T, T, 12, p.get("counterB"), null, "w.living.counterB", empty, null));
        r.add(spot("dining", 14 * T, 6 * T, 12, p.get("dining"), null, "w.living.dining", empty, null));
        r.add(spot("chair", 13 * T + 2, 7 * T, 8, p.get("chairL"), null, "w.seat_cushion", empty, null));
        r.add(spot("chair", 17 * T + 2, 7 * T, 8, p.get("chairR"), null, "w.seat_cushion", empty, null));
        r.add(new Inspectable("fridge", 18 * T, T, 20, t("w.living.fridge.prompt"), c -> {
            c.state().addClue(Clues.ref("clue.fridge"));
            c.say(Text.get("w.living.fridge", time));
        }));
        Inspectable label = new Inspectable("board_done", 12 * T, 0, 0, t("w.living.label.prompt"), c -> {
            c.state().addClue(Clues.ref("clue.tape"));
            c.say(plan.tapeClue());
        });
        label.onGround().reach(16);
        r.add(label);
        int[][] floor = {{13, 10}, {7, 10}, {18, 10}, {10, 8}};
        if (!s.has("got_handh")) r.add(new Pickup("handh", floor[plan.handhSpot][0] * T + 8, floor[plan.handhSpot][1] * T + 4, t("w.living.handh")));
        if (!s.has("got_key")) r.add(new Pickup("key", 5 * T + 8, 3 * T + 8, t("w.living.key")).showIf(st -> st.has("tv_event")));
        r.add(new Echo("father", 4, 4, 2, t("echo.papa"), Text.lines("echo.living_papa", time), new double[][]{{4, 4}, {9, 4}}).showWhen(st -> !st.has("clock_done")).tag("papa_living"));
        r.add(new Echo("mother", 14, 2, 3, t("echo.mama"), Text.lines("echo.living_mama"), null).showWhen(st -> !st.has("tape_done")).tag("mama_living"));
        return r;
    }

    // ------------------------------------------------------------------ office (and its restored final version)
    private Room office(String id, boolean fin) {
        Room r = new Room(id, t("room.office"), 16, 11, fin ? "floor_old" : "floor_wood").carve(1, 1, 14, 9, '.').carve(5, 4, 10, 8, ',').darkness(fin ? 0.5 : 0.42);
        if (fin) r.present().lightWhen("boss_done", 0.3);
        else r.lightWhen("books_done", 0.38).lightWhen("pc_done", 0.34);
        // at the end the present-day office opens onto the old hallway, so the house can be walked once more
        DoorWay od = fin ? new DoorWay(7 * T, 0, "p_hall", 19, 1, st -> !st.has("boss_done"), t("w.office.not_yet"))
                         : new DoorWay(7 * T, 0, "hallway", 19, 1, null, "");
        r.add(fin ? od.old() : od);
        if (fin) {
            windowShaft(r, 11); windowShaft(r, 13); cobwebs(r, 14);
            r.add(new Prop("old_bookshelf_open", 2 * T, T, 20));
            r.add(new Prop("old_desk_pc_on", 8 * T, T, 14));
            r.add(new Prop("old_board_done", 4 * T, 0, 0).onGround());
            r.add(new Prop("old_cabinet", 13 * T, T, 14));
            r.add(new Inspectable("old_desk", 10 * T, T, 12, t("w.office.final_desk.prompt"), this::ending).goal(st -> true));
            if (s.has("mother_here")) r.add(new Npc("mother", 9, 5, 3));
            return r;
        }
        r.add(new Prop("window", 11 * T, 0, 0).onGround());
        r.add(new Prop("window", 13 * T, 0, 0).onGround());
        String[] papa = Text.lines("echo.office");
        papa = new String[]{papa[0], papa[1], s.pcByTime() ? t("echo.office.pc_time") : t("echo.office.pc_date"), t("echo.office.store")};
        r.add(new Echo("father", 4, 6, 2, t("echo.papa"), papa, null).showWhen(st -> !st.has("books_done")).tag("papa_office"));
        Station books = new Station("bookshelf", 2 * T, T, 20, t("w.office.books.prompt"), "books_done", new String[]{"note"},
                t("w.office.books.missing"), t("w.office.books.done"),
                () -> new ArrangePuzzle(t("puz.journals.title"), t("puz.arrange.help"), plan.journalPieces(), false, s.seed()),
                c -> { c.state().addClue(Clues.ref("clue.cabkey")); c.say(t("w.office.books.solved")); c.give(Items.get("cabkey")); });
        books.sprite(st -> st.has("books_done") ? "bookshelf_open" : "bookshelf");
        r.add(books);
        Station pc = new Station("desk_pc_off", 8 * T, T, 14, t("w.office.pc.prompt"), "pc_done", none(),
                "", t("w.office.pc.done"),
                () -> new CodePuzzle(t("puz.pc.title"), s.pcHint(), s.pcCode()),
                c -> { c.state().addClue(Clues.ref("clue.pc"));
                       c.say(Text.lines("w.office.pc.solved")); });
        pc.sprite(st -> st.has("pc_done") ? "desk_pc_on" : "desk_pc_off");
        r.add(pc);
        Station board = new Station("board_torn", 4 * T, 0, 0, t("w.office.board.prompt"), "doc_done", new String[]{"doc1", "doc2", "doc3"},
                t("w.office.board.missing"), t("w.office.board.done"),
                () -> new ArrangePuzzle(t("puz.logbook.title"), t("puz.arrange.help"), plan.logPieces(), false, s.seed()),
                c -> { c.state().addClue(Clues.ref("clue.logbook")); c.say(t("w.office.board.solved")); });
        board.sprite(st -> st.has("doc_done") ? "board_done" : "board_torn").reach(16);
        r.add(board);
        r.add(new Searchable("desk", 10 * T, T, 12, "note", null, Text.get("w.office.desk.found", plan.journalClue()), t("w.office.desk.empty"), null));
        Map<String, String> d = plan.docSpots;
        String noPage = "w.office.nopage";
        r.add(spot("cabinet", 13 * T, T, 14, d.get("cabinet"), "cabkey", "w.office.cabinet.found", "w.office.cabinet.empty", "w.office.cabinet.locked"));
        r.add(spot("wastebin", 12 * T, 8 * T + 4, 8, d.get("bin"), null, "w.office.bin.found", noPage, null));
        r.add(spot("dresser", 2 * T, 8 * T, 12, d.get("dresser"), null, "w.office.dresser.found", noPage, null));
        r.add(spot("chair", 13 * T + 2, 4 * T, 8, d.get("chair"), null, "w.seat_cushion", noPage, null));
        Inspectable calendar = new Inspectable("pic_straight", 6 * T, 0, 0, t("w.office.calendar.prompt"), c -> {
            c.state().addClue(Clues.ref("clue.calendar"));
            c.say(plan.logClue());
        });
        calendar.reach(16).onGround();
        r.add(calendar);
        // props that glitch during the Chapter 3 distortion
        Inspectable lamp = new Inspectable("lamp_off", 12 * T, 5 * T, 6, t("w.office.lamp.prompt"), c -> { c.say(t("w.office.lamp")); c.flag("fix_lamp"); });
        lamp.sprite(st -> st.has("fix_lamp") ? "lamp_on" : "lamp_off").glitchWhen(st -> st.has("office_distort") && !st.has("fix_lamp"));
        lamp.enabledWhen(st -> st.has("office_distort") && !st.has("fix_lamp"));
        lamp.goal(st -> st.has("office_distort") && !st.has("fix_lamp"));
        r.add(lamp);
        Inspectable pic = new Inspectable("pic_straight", 8 * T, 0, 0, t("w.office.pic.prompt"), c -> { c.say(t("w.office.pic")); c.flag("fix_pic"); });
        pic.sprite(st -> st.has("fix_pic") || !st.has("office_distort") ? "pic_straight" : "pic_tilt").glitchWhen(st -> st.has("office_distort") && !st.has("fix_pic")).reach(16).onGround();
        pic.enabledWhen(st -> st.has("office_distort") && !st.has("fix_pic"));
        pic.goal(st -> st.has("office_distort") && !st.has("fix_pic"));
        r.add(pic);
        Inspectable chair = new Inspectable("chair", 9 * T, 5 * T, 6, t("w.office.chair.prompt"), c -> { c.say(t("w.office.chair")); c.flag("fix_chair"); });
        chair.sprite(st -> st.has("fix_chair") || !st.has("office_distort") ? "chair" : "fallen_chair").glitchWhen(st -> st.has("office_distort") && !st.has("fix_chair"));
        chair.enabledWhen(st -> st.has("office_distort") && !st.has("fix_chair"));
        chair.goal(st -> st.has("office_distort") && !st.has("fix_chair"));
        r.add(chair);
        return r;
    }
    private void ending(Context c) {
        if (s.has("mother_here")) { askChoice(c); return; }
        s.set("mother_here");
        c.room().add(new Npc("mother", 9, 5, 3));
        String[] lines = Text.lines("ch7.mother");
        if (Endings.thorough(s)) {                       // she offers the third way only to someone who listened and looked
            String[] more = new String[lines.length + 1];
            for (int i = 0; i < lines.length; i++) more[i] = lines[i];
            more[lines.length] = t("ch7.mother.together");
            lines = more;
        }
        c.sayThen(() -> askChoice(c), lines);
    }
    private void askChoice(Context c) {
        String[] options = Endings.thorough(s)
                ? new String[]{t("ch7.choice.reveal"), t("ch7.choice.keep"), t("ch7.choice.together")}
                : new String[]{t("ch7.choice.reveal"), t("ch7.choice.keep")};
        c.choose(t("ch7.choice"), options, c::finish);
    }

    // ------------------------------------------------------------------ the endless hallway (chapter 4)
    private Inspectable hallThing(String id, String sprite, double x, double y, double solidH) {
        String prompt = Text.get("w.loop.examine", plan.adjective(id), t("w.loop.thing." + id));
        Inspectable thing = new Inspectable(sprite, x, y, solidH, prompt, c -> hallLock.attempt(c, id, t("w.loop." + id)));
        thing.goal(st -> !st.has("loop_solved"));
        return thing;
    }
    private Room loopHall() {
        Room r = room("loop_hall", 30, 6, "floor_hall").carve(1, 1, 28, 4, '.').darkness(0.62).loop(24 * T, 20 * T);
        for (int x : new int[]{4, 11, 17, 21}) r.add(new Prop("pic_straight", x * T, 0, 0).onGround());
        // Five things in the hall are wrong; only three matter, and only in the order Papa's saying gives (random per game).
        Inspectable pic = hallThing("pic", "pic_tilt", 8 * T, 0, 0);
        pic.onGround().reach(16).glitchWhen(st -> !st.has("loop_solved"));
        r.add(pic);
        Inspectable lamp = hallThing("lamp", "lamp_off", 12 * T + 4, T, 6);
        lamp.glitchWhen(st -> !st.has("loop_solved"));
        r.add(lamp);
        Inspectable door = hallThing("door", "door_scratched", 14 * T, 0, 0);
        door.onGround().reach(16).glitchWhen(st -> !st.has("loop_solved"));
        r.add(door);
        Inspectable clock = hallThing("clock", "clock_broken", 19 * T, T, 20);
        clock.glitchWhen(st -> !st.has("loop_solved"));
        r.add(clock);
        Inspectable chair = hallThing("chair", "fallen_chair", 22 * T, 3 * T, 6);
        chair.glitchWhen(st -> !st.has("loop_solved"));
        r.add(chair);
        DoorWay exit = new DoorWay(27 * T, 0, "hiding", 5, 7, null, "");
        exit.showIf(st -> st.has("loop_solved"));
        r.add(exit);
        return r;
    }

    // ------------------------------------------------------------------ childhood hiding place
    private Room hiding() {
        Room r = room("hiding", 12, 9, "floor_wood").carve(1, 1, 10, 7, '.').darkness(0.6);
        r.add(new Inspectable("closet", 4 * T, T, 22, t("w.hiding.closet.prompt"), c -> hidingCloset(c)).goal(st -> !st.has("hide_done")));
        if (!s.has("got_toy")) r.add(new Pickup("toy", 2 * T + 8, 5 * T + 8, t("w.hiding.toy")));
        if (!s.has("got_jacket")) r.add(new Pickup("jacket", 9 * T + 8, 5 * T + 8, t("w.hiding.jacket")));
        if (!s.has("got_brokenphoto")) r.add(new Pickup("brokenphoto", 6 * T + 8, 6 * T + 8, t("w.hiding.brokenphoto")));
        return r;
    }
    private void hidingCloset(Context c) {
        GameState g = c.state();
        if (g.has("hide_done")) { c.say(t("w.hiding.closet.done")); return; }
        int n = g.countItems("toy", "jacket", "brokenphoto");
        if (n < 3) c.say(Text.get("w.hiding.closet.need", n));
        else if (!g.has("knock_done")) {
            // Papa's knock comes from inside the closet: knock it back to be let in (the rhythm differs per game)
            double[] pattern = RhythmPuzzle.PATTERNS[s.rng("rhythm").nextInt(RhythmPuzzle.PATTERNS.length)];
            c.sayThen(() -> c.openPuzzle(new RhythmPuzzle(pattern), () -> {
                g.set("knock_done");
                c.sayThen(() -> c.flag("hide_done"), Text.lines("w.hiding.closet.in"));
            }), Text.lines("w.hiding.knock"));
        }
        else c.sayThen(() -> c.flag("hide_done"), Text.lines("w.hiding.closet.in"));
    }
    // ------------------------------------------------------------------ the storeroom (chapter 3, optional)
    /**
     * Where Trauma walks while it has not noticed you: a loop through the lower half of the room (tile coordinates).
     * The top aisle and the right-hand wall stay out of its sight if you walk.
     */
    public static final int[][] STORE_PATROL = {{12, 8}, {12, 6}, {3, 6}, {3, 8}};
    /**
     * Papa's storeroom. In chapter 3 Trauma is waiting between the shelves. Walk (running is loud), keep out of its
     * sight, hide in a closet if it comes for you, and bring back Papa's payslip. Being caught only puts you back
     * at the door. It takes under a minute, and it is optional: the payslip is one of the truths for the endings.
     */
    private Room storeroom() {
        Room r = room("storeroom", 18, 11, "floor_hall").carve(1, 1, 16, 9, '.').darkness(0.62);
        r.add(new DoorWay(2 * T, 0, "hallway", 6, 1, null, ""));
        // two rows of shelves, sacks and crates, with gaps to slip through
        for (int x : new int[]{4, 5, 6}) r.add(new Prop("crates", x * T, 5 * T, 12));
        r.add(new Prop("sacks", 8 * T, 5 * T, 12));
        for (int x : new int[]{12, 13}) r.add(new Prop("crates", x * T, 5 * T, 12));
        r.add(new Prop("sacks", 5 * T, 2 * T, 12));
        r.add(new Prop("cabinet", 10 * T, T, 14));
        r.add(new Prop("crates", 12 * T, 2 * T, 12));
        r.add(new Prop("sacks", 6 * T, 8 * T + 4, 10));
        r.add(new HideSpot("closet", 14 * T, T, 22));
        r.add(new HideSpot("closet", T, 7 * T, 22));
        r.add(new Inspectable("metal_box", 15 * T, 9 * T, 8, t("w.store.box.prompt"), c -> storeBox(c)).goal(st -> !st.has("got_payslip")));
        r.onEnter(c -> {
            if (c.state().chapter() != 3 || c.state().has("got_payslip")) return;
            c.checkpoint("storeroom", 2, 1, STORE_PATROL[0][0], STORE_PATROL[0][1]);
            c.startStalk(STORE_PATROL);
            c.say(Text.lines("w.store.enter"));
        });
        return r;
    }
    private void storeBox(Context c) {
        GameState g = c.state();
        if (g.has("got_payslip")) { c.say(t("w.store.box.empty")); return; }
        g.set("got_payslip");
        g.addClue(Clues.ref("clue.payslip"));
        c.give(Items.get("payslip"));
        c.say(Text.lines("w.store.box"));
        c.alertStalker();
    }

    // ------------------------------------------------------------------ the chase map (chapter 5)
    private Room chase() {
        Room r = room("chase", 40, 24, "floor_hall").darkness(0.74);
        r.carve(1, 7, 7, 12, '.');          // start room
        r.carve(8, 9, 11, 10, '.');         // corridor to the big room
        r.carve(12, 6, 19, 13, '.');        // big room
        r.carve(15, 4, 16, 5, '.');         // north exit
        r.carve(9, 2, 33, 3, '.');          // north corridor
        r.carve(20, 4, 24, 7, '.');         // pantry alcove
        r.carve(30, 4, 31, 9, '.');         // descent to the locked door
        r.carve(30, 10, 31, 15, 'C');       // crumbling hallway
        r.carve(22, 16, 34, 19, '.');       // office
        r.carve(20, 9, 27, 10, '.');        // decoy: direct route east (blocked)
        r.carve(26, 11, 27, 15, '.');
        // furniture to weave through
        r.add(new Prop("sofa", 2 * T, 11 * T, 16));
        r.add(new Prop("fallen_chair", 6 * T, 8 * T + 2, 8));
        r.add(new Prop("fallen_chair", 13 * T, 7 * T + 2, 8));
        r.add(new Prop("fallen_chair", 18 * T, 12 * T + 2, 8));
        r.add(new Prop("fallen2", 15 * T, 12 * T, 12));
        // the decoy route is blocked by a toppled wardrobe
        r.add(new Prop("fallen1", 19 * T, 9 * T, 16));
        r.add(new Prop("fallen1", 19 * T, 10 * T, 16));
        // closets to hide in (each can be used once)
        r.add(new HideSpot("closet", 3 * T, 7 * T, 22));
        r.add(new HideSpot("closet", 17 * T, 6 * T, 22));
        r.add(new HideSpot("closet", 23 * T, 4 * T, 22));
        // pantry
        r.add(new Prop("counter", 20 * T, 4 * T, 12));
        if (!s.has("got_chasekey")) r.add(new Pickup("chasekey", 23 * T + 8, 6 * T + 8, null).hold(2.4, t("w.chase.key_hold")));
        // locked door and the collapse trigger
        if (!s.has("chase_door_open")) r.add(new Barrier("door_locked", 30 * T, 9 * T, 2, "chasekey", Context::evaluate));
        r.add(new TriggerZone(30 * T, 10 * T, 2 * T, T, "collapse_started", c -> {
            c.room().startCollapse(30, 10, 31, 15, 0.3);
            c.shake(2, 1.5); c.audio().thunder();
            c.toast(t("w.chase.collapse"));
        }));
        // goal
        r.add(new Prop("desk", 24 * T, 17 * T, 12));
        r.add(new Prop("bookshelf", 22 * T, 16 * T, 20));
        r.add(new Inspectable("cabinet", 33 * T, 16 * T, 14, t("w.chase.drawer.prompt"), c -> drawer(c)).goal(st -> !st.has("c5_frag")));
        return r;
    }
    private void drawer(Context c) {
        if (c.state().has("c5_frag")) return;
        c.state().set("c5_frag");
        c.sayThen(() -> c.gainFragment(6, null), t("w.chase.drawer"));
    }
}
