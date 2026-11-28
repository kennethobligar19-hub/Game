package tuktok.story;

import tuktok.ds.RoomGraph;
import tuktok.gfx.Assets;
import tuktok.model.GameState;
import tuktok.model.Items;
import tuktok.puzzle.ArrangePuzzle;
import tuktok.puzzle.ArrangePuzzle.Piece;
import tuktok.puzzle.ClockPuzzle;
import tuktok.puzzle.CodePuzzle;
import tuktok.world.*;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Builds every room (layout, furniture, puzzles) from the current game state, so saves restore cleanly. */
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
        for (Room r : new Room[]{pEntry(), pHall(), pBedroom(), bedroom(), hallway(), living(), office("office", false), office("office_final", true), loopHall(), hiding(), chase()}) rooms.put(r.id, r);
        graph.connect("p_entry", "p_hall");
        graph.connect("p_hall", "p_bedroom");
        graph.connect("bedroom", "hallway");
        graph.connect("hallway", "living");
        graph.connect("hallway", "office");
    }
    public Map<String, Room> rooms() { return rooms; }
    public PuzzleKit.Plan plan() { return plan; }
    public RoomGraph graph() { return graph; }

    private static String[] none() { return new String[0]; }

    /** One piece of furniture that may or may not hide an item, depending on this game's random plan. */
    private Searchable spot(String sprite, double x, double y, double solidH, String itemId, String requires, String prefix, String empty, String locked) {
        String what = itemId == null ? "" : (itemId.startsWith("photo") ? " a torn piece of a photograph."
                : itemId.startsWith("tape") ? " a strip of cassette tape." : itemId.equals("handm") ? " a thin brass minute hand." : " another torn page of the logbook.");
        return new Searchable(sprite, x, y, solidH, itemId, requires, prefix + what, empty, locked);
    }



    // ------------------------------------------------------------------ the present-day house (prologue / tutorial)
    private void cobwebs(Room r, int rightTile) {
        r.add(new Prop("cobweb_l", T, T, 0).onGround());
        r.add(new Prop("cobweb_r", rightTile * T, T, 0).onGround());
    }
    private void windowShaft(Room r, int tx) {
        r.add(new Prop("old_window", tx * T, 0, 0).onGround());
        r.add(new Prop("light_shaft", tx * T - 7, T, 0).onGround());
    }

    private Room pEntry() {
        Room r = new Room("p_entry", "Old living room", 20, 11, "floor_old").present().carve(1, 1, 18, 9, '.').carve(4, 3, 10, 7, ',').darkness(0.64);
        windowShaft(r, 5); windowShaft(r, 12); cobwebs(r, 18);
        r.add(new Inspectable("old_door", 2 * T, 0, 0, "Try the front door",
                c -> c.say("I try the handle. It will not turn. The rain has swollen the wood. Or something on the other side is holding it shut.")).onGround());
        r.add(new Inspectable("covered_sofa", 4 * T, 6 * T, 14, "Lift the sheet",
                c -> { c.audio().creak(); c.say("Dust rises when I touch the sheet. Mama and I used to fall asleep here during storms.", "Nobody has sat here in fifteen years."); }));
        r.add(new Inspectable("covered_shelf", 8 * T, T, 20, "Examine",
                c -> c.say("Shelves under a sheet. Papa's books. I never learned what was in them.")));
        r.add(new Inspectable("old_clock_done", 11 * T, T, 20, "Look at the clock", c -> {
            c.state().addClue("The grandfather clock in the living room is stopped at " + s.knockText() + ".");
            c.say("The grandfather clock stopped at " + s.knockText() + ". Mama never let anyone fix it.");
        }));
        r.add(new Prop("old_table_low", 14 * T, 6 * T, 8));
        if (!s.has("got_letter")) r.add(new Pickup("letter", 14 * T + 8, 6 * T + 4, "A folded note rests on the little table, pinned down by a dried flower. It is addressed to me."));
        r.add(new Inspectable("covered_chair", 12 * T + 2, 7 * T, 8, "Examine", c -> c.say("Even the chairs are wearing sheets. The room looks like it is waiting for someone to die.")));
        r.add(new Prop("covered_chair", 17 * T + 2, 7 * T, 8));
        r.add(new Prop("puddle", 7 * T, 8 * T, 0).onGround());
        r.add(new DoorWay(16 * T, 0, "p_hall", 2, 1, st -> !st.has("opened_journal"),
                "I should read Mama's note first. It must be on a table somewhere. (Pick it up with E, then press Tab to read it in your journal.)").old());
        return r;
    }

    private Room pHall() {
        Room r = new Room("p_hall", "Old hallway", 22, 6, "floor_hall_old").present().carve(1, 1, 20, 4, '.').carve(3, 3, 18, 3, ',').darkness(0.68);
        cobwebs(r, 20);
        r.add(new DoorWay(2 * T, 0, "p_entry", 16, 1, null, "").old());
        r.add(new DoorWay(10 * T, 0, "p_bedroom", 12, 1, null, "").old());
        r.add(new DoorWay(19 * T, 0, "office_final", 7, 1, st -> !st.has("boss_done"),
                "Papa's office. The door has been locked for fifteen years. I am not ready to open it.").old());
        r.add(new Prop("old_pic_straight", 5 * T, 0, 0).onGround());
        r.add(new Prop("old_pic_tilt", 8 * T, 0, 0).onGround());
        r.add(new Prop("old_pic_straight", 14 * T, 0, 0).onGround());
        r.add(new Prop("old_lamp_on", 7 * T + 4, T, 6).flicker("old_lamp_off"));
        r.add(new Prop("old_lamp_on", 16 * T + 4, T, 6).flicker("old_lamp_off"));
        r.add(new TriggerZone(8 * T, T, 4 * T, 3 * T, "hall_whisper", c -> {
            c.audio().whisper(); c.shake(1, 0.4);
            c.say("A voice, thin as paper, from the far end of the hall: 'Tuktok...'", "I turn around. Nothing. Only the rain on the roof.");
        }));
        return r;
    }

    private Room pBedroom() {
        Room r = new Room("p_bedroom", "My old room", 14, 10, "floor_old").present().carve(1, 1, 12, 8, '.').carve(4, 4, 9, 7, ',').darkness(0.66);
        windowShaft(r, 3); windowShaft(r, 9); cobwebs(r, 12);
        r.add(new Inspectable("covered_bed", T, T, 26, "Lift the sheet", c -> c.say("My bed. Smaller than I remember. Someone tucked the sheet in tight, as if I might come back.")));
        r.add(new Inspectable("covered_shelf", 6 * T, T, 20, "Examine", c -> c.say("My old books are under here. I used to read them with a flashlight when the lights went out.")));
        r.add(new Inspectable("old_dresser", 10 * T, T, 12, "Open the drawers", c -> c.say("Every drawer is empty. Someone cleared them out a long time ago.")));
        r.add(new Prop("old_desk", 9 * T, 6 * T, 12));
        Inspectable frame = new Inspectable("old_frame_torn", 9 * T + 8, 6 * T - 10, 0, "Turn over the frame", c -> {
            GameState st = c.state();
            if (st.has("memory_started")) return;
            st.set("memory_started");
            c.sayThen(() -> { c.audio().knock(); c.shake(3, 0.8); c.flash(tuktok.core.Fx.PINK, 0.6); c.startMemory(); },
                "The frame is lying face-down on the desk. I turn it over.",
                "Cracked glass. A family photograph with three pieces torn out. On the back, in Papa's handwriting: '" + s.dateText() + ".'",
                "Behind me, the house goes quiet. The rain stops. Then...",
                "Tuktok.  Tuktok.  Tuktok.");
        });
        frame.reach(16).front(20);
        r.add(frame);
        r.add(new TriggerZone(11 * T, T, 2 * T, 2 * T, "pbed_enter", c -> {
            c.audio().creak();
            c.say("My old room. Someone covered everything with sheets, as if the room itself had died.", "Only the picture frame on the desk was left uncovered.");
        }));
        r.add(new DoorWay(12 * T, 0, "p_hall", 10, 1, null, "").old());
        return r;
    }

    // ------------------------------------------------------------------ bedroom
    private Room bedroom() {
        Room r = new Room("bedroom", "Bedroom", 14, 10, "floor_wood").carve(1, 1, 12, 8, '.').carve(4, 4, 9, 7, ',').darkness(0.32);
        r.add(new Prop("window", 3 * T, 0, 0).onGround());
        r.add(new Prop("window", 9 * T, 0, 0).onGround());
        // Five places a child might hide things; three of them hold a piece of the photograph (which three changes every game).
        Map<String, String> p = plan.photoSpots;
        r.add(spot("bed", T, T, 26, p.get("bed"), null, "Wedged against the slats under the bed:", "Nothing else under the bed but dust.", null));
        r.add(spot("bookshelf", 6 * T, T, 20, p.get("shelf"), null, "Something slipped behind the shelf:", "Old books. Nothing hidden here.", null));
        r.add(spot("dresser", 9 * T, T, 12, p.get("dresser"), null, "Inside the top drawer, under my old shirts:", "Just clothes that no longer fit.", null));
        r.add(spot("wastebin", 11 * T + 2, 7 * T + 2, 8, p.get("bin"), null, "Crumpled at the bottom of the wastebin:", "Only scraps of paper.", null));
        r.add(spot("chair", 2 * T + 2, 7 * T, 8, p.get("chair"), null, "Pushed under the seat cushion:", "Nothing under the cushion.", null));
        r.add(new Prop("desk", 9 * T, 6 * T, 12));
        Station frame = new Station("frame_torn", 9 * T + 8, 6 * T - 10, 0, "Rebuild photograph", "photo_done", new String[]{"photo1", "photo2", "photo3"},
                "A torn photograph sits on the desk. Three pieces are missing", "The photograph is whole again.",
                () -> new ArrangePuzzle("The Family Photograph", "Left/Right: move    E: pick / swap    Esc: close", photoPieces(), false, s.seed()), null);
        frame.sprite(st -> st.has("photo_done") ? "frame_done" : "frame_torn").reach(16).front(20);
        r.add(frame);
        r.add(new Echo("father", 8, 3, 1, "Papa", new String[]{
                "Your photograph is in pieces, anak.",
                "Look where a child hides things: under, behind, inside. Not every hiding place has something in it.",
                "Put us back where we stood. Me on the left, Mama in the middle, and our house on the right."}, null).showWhen(st -> !st.has("photo_done")));
        r.add(new DoorWay(12 * T, 0, "hallway", 2, 1, st -> !st.has("photo_done"), "I cannot leave yet. Something in this room is calling me."));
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
        Room r = new Room("hallway", "Hallway", 22, 6, "floor_hall").carve(1, 1, 20, 4, '.').carve(3, 3, 18, 3, ',').darkness(0.42);
        r.add(new DoorWay(2 * T, 0, "bedroom", 12, 1, null, ""));
        r.add(new DoorWay(10 * T, 0, "living", 10, 1, null, ""));
        r.add(new DoorWay(19 * T, 0, "office", 7, 1, st -> !st.hasItem("key"), "Papa's office. The door is locked. There has to be a key somewhere in this house."));
        for (int x : new int[]{5, 14}) r.add(new Prop("pic_straight", x * T, 0, 0).onGround());
        r.add(new Prop("lamp_on", 7 * T + 4, T, 6));
        r.add(new Prop("lamp_on", 16 * T + 4, T, 6));
        return r;
    }

    // ------------------------------------------------------------------ living room & kitchen
    private Room living() {
        Room r = new Room("living", "Living room", 22, 13, "floor_wood").carve(1, 1, 20, 11, '.').carve(2, 5, 10, 10, ',').carve(13, 1, 20, 11, 'K').darkness(0.4);
        String time = s.knockText();
        r.add(new DoorWay(10 * T, 0, "hallway", 10, 1, null, ""));
        r.add(new TriggerZone(9 * T, T, 2 * T, 2 * T, "mother_voice", c ->
                c.say("Mother|(far away, from the present) He was not a good man, anak. Stop looking for him in this house.")));
        r.add(new AnimatedProp(new String[]{"tv0", "tv1", "tv2", "tv3"}, 3 * T, T, 16, 6, st -> st.has("tv_event")));
        Station clock = new Station("clock_broken", 7 * T, T, 20, "Set the clock", "clock_done", new String[]{"handh", "handm"},
                "The grandfather clock stopped long ago. It has no hands", "The clock is set to " + time + ".",
                () -> new ClockPuzzle(s.knockHour(), s.knockMinute()),
                c -> c.gainFragment(2, () -> c.say("The clock ticks again, and stops at " + time + ". The exact minute they came.")));
        clock.sprite(st -> st.has("clock_done") ? "clock_done" : "clock_broken");
        r.add(clock);
        r.add(new Prop("table_low", 5 * T, 6 * T, 8));
        Station rec = new Station("recorder", 5 * T, 6 * T - 6, 0, "Play cassette", "tape_done", new String[]{"tape1", "tape2", "tape3"},
                "A cassette recorder with a cut tape. I need all the pieces", "The recorder is silent now.",
                () -> new ArrangePuzzle("The Cut Cassette", "Left/Right: move    E: pick / swap    Esc: close", plan.tapePieces(), false, s.seed()),
                c -> c.gainFragment(3, () -> c.say("The tape ends in static. Mama sounded so afraid.")));
        rec.sprite(st -> st.has("tape_done") ? "recorder_done" : "recorder").reach(10).front(3);
        r.add(rec);
        // Six places where Mama might have hidden something; four hold items this game (three tape strips and the minute hand).
        Map<String, String> p = plan.livingSpots;
        String empty = "Nothing here but dust and old crumbs.";
        r.add(spot("sofa", 3 * T, 8 * T, 16, p.get("sofa"), null, "Between the cushions:", empty, null));
        r.add(spot("counter", 13 * T, T, 12, p.get("counterA"), null, "In a drawer, under the spoons:", empty, null));
        r.add(spot("counter", 15 * T, T, 12, p.get("counterB"), null, "In a chipped jar:", empty, null));
        r.add(spot("dining", 14 * T, 6 * T, 12, p.get("dining"), null, "Taped under the table:", empty, null));
        r.add(spot("chair", 13 * T + 2, 7 * T, 8, p.get("chairL"), null, "Under the seat cushion:", empty, null));
        r.add(spot("chair", 17 * T + 2, 7 * T, 8, p.get("chairR"), null, "Under the seat cushion:", empty, null));
        r.add(new Inspectable("fridge", 18 * T, T, 20, "Read the note", c -> {
            c.state().addClue("A note on the fridge in Mama's handwriting: 'They came at " + time + ". Write it down. Never forget.'");
            c.say("A yellowed note under a magnet: 'They came at " + time + ". Write it down. Never forget.'");
        }));
        Inspectable label = new Inspectable("board_done", 12 * T, 0, 0, "Read the pinned note", c -> {
            c.state().addClue(plan.tapeClue());
            c.say(plan.tapeClue());
        });
        label.onGround().reach(16);
        r.add(label);
        int[][] floor = {{13, 10}, {7, 10}, {18, 10}, {10, 8}};
        if (!s.has("got_handh")) r.add(new Pickup("handh", floor[plan.handhSpot][0] * T + 8, floor[plan.handhSpot][1] * T + 4, "A brass hour hand, lying on the floorboards."));
        if (!s.has("got_key")) r.add(new Pickup("key", 5 * T + 8, 3 * T + 8, "I pull it from behind the television stand.").showIf(st -> st.has("tv_event")));
        r.add(new Echo("father", 4, 4, 2, "Papa", new String[]{
                "(a warm voice, as if from underwater) Anak, did you eat? You are too thin.",
                "The clock in this room stopped at the worst minute of my life. Set it right and the house will talk to you.",
                "Remember the time they came: " + time + ". Never forget it."}, new double[][]{{4, 4}, {9, 4}}).showWhen(st -> !st.has("clock_done")));
        r.add(new Echo("mother", 14, 2, 3, "Mama", new String[]{
                "(humming a tune that never ends)",
                "I cut the tape into pieces so nobody could ever play it. I pinned a note on the wall to remember how it goes.",
                "Where did I hide them... where we sit, where we cook, where we eat. Not every place has something in it."}, null).showWhen(st -> !st.has("tape_done")));
        return r;
    }
    private List<Piece> tapePieces() { return plan.tapePieces(); }
    // ------------------------------------------------------------------ office (and its restored final version)
    private Room office(String id, boolean fin) {
        Room r = new Room(id, "Papa's office", 16, 11, fin ? "floor_old" : "floor_wood").carve(1, 1, 14, 9, '.').carve(5, 4, 10, 8, ',').darkness(fin ? 0.5 : 0.42);
        if (fin) r.present();
        DoorWay od = new DoorWay(7 * T, 0, "hallway", 19, 1, fin ? st -> true : null, "Not yet. There is something I have to do here first.");
        r.add(fin ? od.old() : od);
        if (fin) {
            windowShaft(r, 11); windowShaft(r, 13); cobwebs(r, 14);
            r.add(new Prop("old_bookshelf_open", 2 * T, T, 20));
            r.add(new Prop("old_desk_pc_on", 8 * T, T, 14));
            r.add(new Prop("old_board_done", 4 * T, 0, 0).onGround());
            r.add(new Prop("old_cabinet", 13 * T, T, 14));
            r.add(new Inspectable("old_desk", 10 * T, T, 12, "Look at the desk", this::ending));
            if (s.has("mother_here")) r.add(new Npc("mother", 9, 5, 3));
            return r;
        }
        r.add(new Prop("window", 11 * T, 0, 0).onGround());
        r.add(new Prop("window", 13 * T, 0, 0).onGround());
        r.add(new Echo("father", 4, 6, 2, "Papa", new String[]{
                "I wrote everything down. Everything.",
                "My desk drawer has a note about my journals. Read it, then put the entries in the order the story happened.",
                s.pcByTime() ? "The number for the computer is the minute the knock came." : "The number for the computer is the date on the back of our photograph."}, null).showWhen(st -> !st.has("books_done")));
        Station books = new Station("bookshelf", 2 * T, T, 20, "Arrange journals", "books_done", new String[]{"note"},
                "Papa's journals are shelved at random. I need a note explaining how to read them", "The shelf is silent now.",
                () -> new ArrangePuzzle("Papa's Journals", "Left/Right: move    E: pick / swap    Esc: close", plan.journalPieces(), false, s.seed()),
                c -> { c.state().addClue("Behind the journals: a hidden compartment held a small silver key."); c.say("The shelf clicks. A hidden compartment slides open. Inside: a small silver key."); c.give(Items.get("cabkey")); });
        books.sprite(st -> st.has("books_done") ? "bookshelf_open" : "bookshelf");
        r.add(books);
        Station pc = new Station("desk_pc_off", 8 * T, T, 14, "Use computer", "pc_done", none(),
                "", "The unfinished message is still on the screen.",
                () -> new CodePuzzle("Papa's Computer", s.pcHint(), s.pcCode()),
                c -> { c.state().addClue("Papa's unfinished message: 'The documents are under the floor. Do not be afraid to tell the truth.'");
                       c.say("FILE: unfinished_message.txt", "'To my family. If you are reading this, I could not finish what I started. I never sold anything to anyone. I kept a record of the men who did.'",
                             "'Everything is under the floor of the office. Do not be afraid to tell the truth.'"); });
        pc.sprite(st -> st.has("pc_done") ? "desk_pc_on" : "desk_pc_off");
        r.add(pc);
        Station board = new Station("board_torn", 4 * T, 0, 0, "Rebuild the logbook", "doc_done", new String[]{"doc1", "doc2", "doc3"},
                "A cork board with a torn logbook pinned to it. Three pages are missing", "The logbook is complete. Someone was threatening Papa for months.",
                () -> new ArrangePuzzle("Papa's Logbook", "Left/Right: move    E: pick / swap    Esc: close", plan.logPieces(), false, s.seed()),
                c -> { c.state().addClue("Papa's logbook: months of threats, every one written down."); c.say("Dates, names, times. Papa kept a careful record of everyone who threatened him."); });
        board.sprite(st -> st.has("doc_done") ? "board_done" : "board_torn").reach(16);
        r.add(board);
        r.add(new Searchable("desk", 10 * T, T, 12, "note", null, "In the drawer: a note in Papa's hand. '" + plan.journalClue() + "'", "The drawer is empty now.", null));
        Map<String, String> d = plan.docSpots;
        String noPage = "Nothing here but old stationery.";
        r.add(spot("cabinet", 13 * T, T, 14, d.get("cabinet"), "cabkey", "The silver key fits. Inside:", "The cabinet is empty.", "The filing cabinet is locked. A small key might fit."));
        r.add(spot("wastebin", 12 * T, 8 * T + 4, 8, d.get("bin"), null, "Crumpled at the bottom of the bin:", noPage, null));
        r.add(spot("dresser", 2 * T, 8 * T, 12, d.get("dresser"), null, "Behind a jammed drawer:", noPage, null));
        r.add(spot("chair", 13 * T + 2, 4 * T, 8, d.get("chair"), null, "Under the seat cushion:", noPage, null));
        Inspectable calendar = new Inspectable("pic_straight", 6 * T, 0, 0, "Read the calendar", c -> {
            c.state().addClue(plan.logClue());
            c.say(plan.logClue());
        });
        calendar.reach(16).onGround();
        r.add(calendar);
        // props that glitch during the Chapter 3 distortion
        Inspectable lamp = new Inspectable("lamp_off", 12 * T, 5 * T, 6, "Set the lamp upright", c -> { c.say("I steady the lamp. It glows warm again."); c.flag("fix_lamp"); });
        lamp.sprite(st -> st.has("fix_lamp") ? "lamp_on" : "lamp_off").glitchWhen(st -> st.has("office_distort") && !st.has("fix_lamp"));
        lamp.enabledWhen(st -> st.has("office_distort") && !st.has("fix_lamp"));
        r.add(lamp);
        Inspectable pic = new Inspectable("pic_straight", 8 * T, 0, 0, "Straighten the picture", c -> { c.say("I straighten the frame. It stays."); c.flag("fix_pic"); });
        pic.sprite(st -> st.has("fix_pic") || !st.has("office_distort") ? "pic_straight" : "pic_tilt").glitchWhen(st -> st.has("office_distort") && !st.has("fix_pic")).reach(16).onGround();
        pic.enabledWhen(st -> st.has("office_distort") && !st.has("fix_pic"));
        r.add(pic);
        Inspectable chair = new Inspectable("chair", 9 * T, 5 * T, 6, "Pick up the chair", c -> { c.say("I set the chair back on its feet."); c.flag("fix_chair"); });
        chair.sprite(st -> st.has("fix_chair") || !st.has("office_distort") ? "chair" : "fallen_chair").glitchWhen(st -> st.has("office_distort") && !st.has("fix_chair"));
        chair.enabledWhen(st -> st.has("office_distort") && !st.has("fix_chair"));
        r.add(chair);
        return r;
    }
    private void ending(Context c) {
        if (s.has("mother_here")) { askChoice(c); return; }
        s.set("mother_here");
        c.room().add(new Npc("mother", 9, 5, 3));
        c.sayThen(() -> askChoice(c),
            "Mother|I knew you would come here, anak. I heard the knocking too. Every night.",
            "Mother|Your father was not what they said. I have known that for fifteen years.",
            "Mother|I was afraid. If anyone knew we had the papers, they would come back.",
            "Mother|The papers, the tapes, the photograph... they are yours now. Whatever you decide, I will stand beside you.");
    }
    private void askChoice(Context c) {
        c.choose("What will you do with the truth?", "Reveal it. Bring the documents and recordings into the light.", "Keep it. Protect what is left of the family.", c::finish);
    }

    // ------------------------------------------------------------------ the endless hallway (chapter 4)
    private Room loopHall() {
        Room r = new Room("loop_hall", "Endless hallway", 30, 6, "floor_hall").carve(1, 1, 28, 4, '.').darkness(0.62).loop(24 * T, 20 * T);
        for (int x : new int[]{4, 11, 17, 21}) r.add(new Prop("pic_straight", x * T, 0, 0).onGround());
        // Five things in the hall are wrong; only three matter, and only in the order Papa's saying gives (random per game).
        Inspectable pic = new Inspectable("pic_tilt", 8 * T, 0, 0, "Examine the " + plan.adjective("pic") + " frame",
                c -> hallLock.attempt(c, "pic", "The frame hangs crooked, as if someone struck the wall in a hurry."));
        pic.onGround().reach(16).glitchWhen(st -> !st.has("loop_solved"));
        r.add(pic);
        Inspectable lamp = new Inspectable("lamp_off", 12 * T + 4, T, 6, "Examine the " + plan.adjective("lamp") + " lamp",
                c -> hallLock.attempt(c, "lamp", "The lamp is dark. The bulb is still warm, as if it was just switched off."));
        lamp.glitchWhen(st -> !st.has("loop_solved"));
        r.add(lamp);
        Inspectable door = new Inspectable("door_scratched", 14 * T, 0, 0, "Examine the " + plan.adjective("door") + " door",
                c -> hallLock.attempt(c, "door", "Scratches cover the door, from the inside. Small ones, low down. A child's."));
        door.onGround().reach(16).glitchWhen(st -> !st.has("loop_solved"));
        r.add(door);
        Inspectable clock = new Inspectable("clock_broken", 19 * T, T, 20, "Examine the " + plan.adjective("clock") + " clock",
                c -> hallLock.attempt(c, "clock", "The clock has stopped. Its glass is cracked, as if something struck it from the inside."));
        clock.glitchWhen(st -> !st.has("loop_solved"));
        r.add(clock);
        Inspectable chair = new Inspectable("fallen_chair", 22 * T, 3 * T, 6, "Examine the " + plan.adjective("chair") + " chair",
                c -> hallLock.attempt(c, "chair", "A chair lies on its side, as if someone left in a hurry."));
        chair.glitchWhen(st -> !st.has("loop_solved"));
        r.add(chair);
        DoorWay exit = new DoorWay(27 * T, 0, "hiding", 5, 7, null, "");
        exit.showIf(st -> st.has("loop_solved"));
        r.add(exit);
        return r;
    }

    // ------------------------------------------------------------------ childhood hiding place
    private Room hiding() {
        Room r = new Room("hiding", "Hiding place", 12, 9, "floor_wood").carve(1, 1, 10, 7, '.').darkness(0.6);
        r.add(new Inspectable("closet", 4 * T, T, 22, "Open the closet", c -> {
            tuktok.model.GameState g = c.state();
            if (g.has("hide_done")) { c.say("The slats still show a sliver of the hall."); return; }
            int n = g.countItems("toy", "jacket", "brokenphoto");
            if (n < 3) c.say("My hiding place. I should bring back what I had that night (" + n + "/3).");
            else c.sayThen(() -> c.flag("hide_done"), "I climb inside with the toy, the jacket and the broken photograph.", "Through the slats: a sliver of the hall. A light under the door.");
        }));
        if (!s.has("got_toy")) r.add(new Pickup("toy", 2 * T + 8, 5 * T + 8, "My toy. One ear is still chewed."));
        if (!s.has("got_jacket")) r.add(new Pickup("jacket", 9 * T + 8, 5 * T + 8, "Papa's jacket. It still smells like rain."));
        if (!s.has("got_brokenphoto")) r.add(new Pickup("brokenphoto", 6 * T + 8, 6 * T + 8, "A cracked frame, split right across Papa's face."));
        return r;
    }
    // ------------------------------------------------------------------ the chase map (chapter 5)
    private Room chase() {
        Room r = new Room("chase", "The house", 40, 24, "floor_hall").darkness(0.74);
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
        if (!s.has("got_chasekey")) r.add(new Pickup("chasekey", 23 * T + 8, 6 * T + 8, null).hold(2.4, "Prying the key off its rusted hook..."));
        // locked door and the collapse trigger
        if (!s.has("chase_door_open")) r.add(new Barrier("door_locked", 30 * T, 9 * T, 2, "chasekey", Context::evaluate));
        r.add(new TriggerZone(30 * T, 10 * T, 2 * T, T, "collapse_started", c -> {
            c.room().startCollapse(30, 10, 31, 15, 0.3);
            c.shake(2, 1.5); c.audio().thunder();
            c.toast("The floor is giving way. RUN!");
        }));
        // goal
        r.add(new Prop("desk", 24 * T, 17 * T, 12));
        r.add(new Prop("bookshelf", 22 * T, 16 * T, 20));
        r.add(new Inspectable("cabinet", 33 * T, 16 * T, 14, "Open the drawer", c -> {
            if (c.state().has("c5_frag")) return;
            c.state().set("c5_frag");
            c.sayThen(() -> c.gainFragment(6, null), "Papa's drawer. Under the papers, a photograph of a door, and my own small handwriting: 'Knock knock.'");
        }));
        return r;
    }
}
