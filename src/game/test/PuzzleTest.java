package game.test;

import game.Sound;
import game.entity.Player;
import game.entity.Remnant;
import game.entity.Shadow;
import game.puzzle.*;
import game.puzzle.dots.*;
import game.puzzle.radio.Radio;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.rooms.MemoryRoom;
import game.rooms.PresentLivingRoom;
import game.rooms.TangledRoom;
import game.story.Chase;
import game.story.Objectives;
import game.world.Door;
import game.world.Hotspot;
import game.world.Room;
import game.world.World;
import java.awt.Rectangle;
import java.util.*;
import java.util.function.BooleanSupplier;

/**
 * No window needed. Checks that every puzzle spot can be reached, and plays the whole chain through the rules.
 * Run: java -Djava.awt.headless=true -cp out game.test.PuzzleTest
 */
public class PuzzleTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "  ok   " : "  FAIL ") + what); if (!ok) fails++; }

    static final Item radioPiece = Fragments.item(Fragments.RADIO, 1), mirrorPiece = Fragments.item(Fragments.MIRROR, 2);

    public static void main(String[] args) throws Exception {
        World world = new World();
        world.addRoom(new LivingRoom()); world.addRoom(new Bathroom()); world.addRoom(new Kitchen());
        world.addRoom(new FathersOffice()); world.addRoom(new MCBedroom());
        world.start(LivingRoom.ID);
        Room living = world.getRoom(LivingRoom.ID);
        Door office = living.doorTo(FathersOffice.ID);

        reachableChecks(world);
        freshGameChecks(world);
        lockedDoorChecks(living, office);
        shadowDoorChecks(living, office);
        kitchenShadowChecks(world);
        shadowDrawingChecks();
        remnantChecks(world);
        chainChecks(world, living, office);
        fragmentChecks();
        fragmentLockChecks();

        prologueChecks(world);
        objectiveChecks(world);
        tagChecks();
        endgameChecks();
        soundChecks();
        goalChecks();                // after the sounds: it plays a game, which leaves its music on
        helpChecks();

        System.out.println(fails == 0 ? "ALL OK" : fails + " PROBLEM(S)");
        if (fails > 0) System.exit(1);
    }

    // ------------------------------------------------------------------ the Past house, one section per method
    static void reachableChecks(World world) {
        System.out.println("1) every puzzle spot can be reached on foot, and is the one offered there");
        for (String id : world.roomIds()) {
            Room room = world.getRoom(id);
            Door in = room.getDoors().get(0);
            for (Hotspot h : room.getHotspots()) {
                boolean found = false;
                // flood fill over the room from the arrival spot of its first door (2 px steps, like the player)
                Deque<int[]> q = new ArrayDeque<>(); Set<Integer> seen = new HashSet<>();
                q.add(new int[]{in.getSpawnX(), in.getSpawnY()}); seen.add(in.getSpawnX() * 1000 + in.getSpawnY());
                while (!q.isEmpty() && !found) {
                    int[] p = q.poll(); Rectangle pb = new Rectangle(p[0], p[1], 10, 10);
                    if (room.hotspotNear(pb) == h) found = true;
                    for (int[] d : new int[][]{{2,0},{-2,0},{0,2},{0,-2}}) {
                        int nx = p[0] + d[0], ny = p[1] + d[1];
                        if (seen.contains(nx * 1000 + ny)) continue;
                        if (room.isBlocked(new Rectangle(nx, ny, 10, 10))) continue;
                        seen.add(nx * 1000 + ny); q.add(new int[]{nx, ny});
                    }
                }
                check(found, id + ": " + h.getId() + " (" + h.getLabel() + ")");
            }
        }
    }

    static void freshGameChecks(World world) {
        System.out.println("1b) with a fresh game, every normal spot is offered by the same filter Session uses; the mirror's items are not");
        Interactions fresh = new Interactions(new Inventory(), new WaterPuzzle());
        for (String id : world.roomIds()) for (Hotspot h : world.getRoom(id).getHotspots())
            check(fresh.available(h.getId()) == !h.isPickup(), id + ": " + h.getId() + (h.isPickup() ? " hidden until the mirror" : " usable from the start"));
    }

    static void lockedDoorChecks(Room living, Door office) {
        System.out.println("2) the locked office door is a wall until the key is used");
        check(office.isLocked(), "office door starts locked");
        check(living.isBlocked(office.getBounds()), "locked door blocks walking");
    }

    static void shadowDoorChecks(Room living, Door office) {
        System.out.println("2a) the kitchen and bathroom doors are covered by shadow; the bedroom's fragment lifts both (the bedroom door stays open)");
        Door kDoor = living.doorTo(Kitchen.ID), bDoor = living.doorTo(Bathroom.ID), bedDoor = living.doorTo(MCBedroom.ID);
        check(!bedDoor.isLocked() && !living.isBlocked(new Rectangle(14, 56, 10, 10)), "bedroom door is open from the start");
        check(kDoor instanceof game.world.ShadowDoor && bDoor instanceof game.world.ShadowDoor && kDoor.isLocked() && bDoor.isLocked(), "kitchen and bathroom doors start shadowed");
        check(living.isBlocked(kDoor.getBounds()) && living.isBlocked(bDoor.getBounds()), "a shadowed door blocks walking");
        check(!(office instanceof game.world.ShadowDoor) && "Locked door".equals(office.label()) && "Shadowed door".equals(kDoor.label()), "the office keeps its key lock; the shadowed doors have their own name");
        Inventory bag = new Inventory();
        Interactions rl = new Interactions(bag, new WaterPuzzle());
        bag.add(radioPiece); bag.add(mirrorPiece);
        Interactions.Result dr = rl.door(bDoor, null);
        check(bDoor.isLocked() && !dr.passDoor && dr.message.contains("bedroom"), "E on the bathroom door with nothing selected: it says the bedroom's piece is the answer");
        dr = rl.door(kDoor, null);
        check(kDoor.isLocked() && dr.message.contains("bedroom"), "E on the kitchen door with nothing selected: it says the bedroom's piece too");
        rl.door(bDoor, mirrorPiece); rl.door(kDoor, mirrorPiece); rl.door(bDoor, Items.CUP);
        check(bDoor.isLocked() && kDoor.isLocked(), "the mirror's fragment (or any other item) does nothing to either door");
        check(bag.has(radioPiece.id) && bag.has(mirrorPiece.id), "a wrong try never uses a fragment up");
        rl.door(bDoor, radioPiece);
        check(!bDoor.isLocked() && kDoor.isLocked(), "the bedroom's fragment lifts the shadow from the bathroom door...");
        rl.door(kDoor, radioPiece);
        check(!kDoor.isLocked() && bag.has(radioPiece.id), "...and from the kitchen door, and it is NOT used up (the photo frame needs it later)");
        check(!living.isBlocked(new Rectangle(298, 124, 10, 10)) && !living.isBlocked(new Rectangle(12, 124, 10, 10)), "both doors are walkable once the shadow is gone");
    }

    static void kitchenShadowChecks(World world) {
        System.out.println("2a') the kitchen puzzle (the table) is covered by shadow; the bathroom's fragment lifts it");
        Inventory kb = new Inventory(); WaterPuzzle kw = new WaterPuzzle(); Interactions kr = new Interactions(kb, kw);
        kb.add(Items.CUP_WATER); kb.add(radioPiece); kb.add(mirrorPiece);
        check(kr.hasShadow("vessels") && kr.shadowed("vessels") && !kr.hasShadow("sink") && !kr.hasShadow("dishes"), "only the kitchen table is shadowed; the drawer and the sink are not");
        Interactions.Result tr = kr.use("vessels", null);
        check(!kw.started() && kr.shadowed("vessels") && tr.message.contains("bathroom"), "E on the table with nothing selected: it says the bathroom's piece is the answer");
        kr.use("vessels", Items.CUP_WATER);
        check(!kw.started() && kb.has("cup_water"), "the glass of water can't be poured while the shadow holds the table (and is not used up)");
        kr.use("vessels", radioPiece);
        check(kr.shadowed("vessels") && kb.has(radioPiece.id), "the bedroom's fragment does not lift the table's shadow");
        tr = kr.use("vessels", mirrorPiece);
        check(!kr.shadowed("vessels") && kr.shadowLiftedAt("vessels") > 0 && kb.has(mirrorPiece.id), "the bathroom's fragment lifts it, and stays in the bag");
        tr = kr.use("vessels", Items.CUP_WATER);
        check(kw.started() && tr.openPuzzle, "after that the water puzzle starts as usual");

        // no deadlock: the mirror's three items must lie where the player can get to them BEFORE the mirror's fragment exists
        // (the bedroom and the living room are open; the bathroom and the kitchen open with the radio's piece; the office needs the key that the table gives, after the mirror)
        for (String spot : new String[]{"hairtie_spot", "id_spot", "shoes_spot"})
            for (String rid : world.roomIds()) for (Hotspot h : world.getRoom(rid).getHotspots())
                if (h.getId().equals(spot)) check(!rid.equals(FathersOffice.ID), spot + " lies in " + rid + ", which can be reached before the mirror's fragment");
    }

    static void shadowDrawingChecks() {
        // the drawing: a shadowed door paints dark pixels over its doorway on both walls; once free it dissolves to the bare art
        Room shown = new LivingRoom(); shown.setup();
        java.awt.image.BufferedImage covered = frame(shown, 100);
        for (Door d : shown.getDoors()) d.unlock();
        try { Thread.sleep(1800); } catch (InterruptedException e) { }
        java.awt.image.BufferedImage bare = frame(shown, 100);
        int west = 0, east = 0; boolean solid = true;
        for (int y = 100; y < 156; y++) {
            for (int x = 0; x < 20; x++) { if (covered.getRGB(x, y) != bare.getRGB(x, y)) west++; solid &= (covered.getRGB(x, y) >>> 24) == 255; }
            for (int x = 300; x < 320; x++) if (covered.getRGB(x, y) != bare.getRGB(x, y)) east++;
        }
        check(west > 100 && east > 100, "a shadowed door is drawn over its doorway on both walls (" + west + " / " + east + " pixels differ from the bare art)");
        check(solid, "the shadow has no see-through pixels");
        int upNorth = 0;
        for (int y = 0; y < 90; y++) for (int x = 0; x < 320; x++) if (covered.getRGB(x, y) != bare.getRGB(x, y)) upNorth++;
        check(upNorth == 0, "the shadow stays on the two doorways (the bedroom and office walls are untouched)");
    }

    static void remnantChecks(World world) {
        System.out.println("2b) the parents vanish slowly when approached, and for good after the 3rd fragment");
        Remnant ghost = new Remnant("father_desk", 118, 42, 83);
        long t0 = System.currentTimeMillis();
        ghost.approach(new Rectangle(0, 0, 10, 10));
        check(!ghost.isGone(t0 + 60000), "far away it stays (and never fades by itself)");
        ghost.approach(new Rectangle(118, 90, 10, 10));
        check(!ghost.isGone(t0 + 1000) && ghost.isGone(t0 + 5000), "coming near: still there after 1 s, gone after " + Remnant.FADE_SECONDS + " s");
        Room kitchen = world.getRoom(Kitchen.ID);
        int before = kitchen.remnantCount();
        kitchen.updateRemnants(new Rectangle(230, 130, 10, 10));
        check(before == 2 && kitchen.remnantCount() == 2, "kitchen: both parents there while he is far away");
        world.dismissRemnants();
        check(kitchen.remnantCount() == 2, "dismissed: they fade first, they are not cut off");
        try { Thread.sleep((long) (Remnant.FADE_SECONDS * 1000) + 200); } catch (InterruptedException e) { }
        int left = 0;
        for (String id : world.roomIds()) { Room rm = world.getRoom(id); rm.updateRemnants(new Rectangle(0, 0, 1, 1)); left += rm.remnantCount(); }
        check(left == 0, "after the fade no parent is left in any room of the Past");

        // the parents must look the same wherever the MC stands: the bed / the father's chair are drawn over the player, never over them
        Object[][] spots = {{new MCBedroom(), new Rectangle(34, 41, 30, 20), "bed"}, {new Kitchen(), new Rectangle(112, 59, 16, 27), "kitchen chair"}};
        for (Object[] s : spots) {
            Room rm = (Room) s[0]; rm.setup(); Rectangle area = (Rectangle) s[1];
            java.awt.image.BufferedImage above = frame(rm, 70), below = frame(rm, 130);   // feet above / below the furniture's base line
            boolean same = true;
            for (int y = area.y; y < area.y + area.height; y++) for (int x = area.x; x < area.x + area.width; x++) if (above.getRGB(x, y) != below.getRGB(x, y)) same = false;
            check(same, "the parents at the " + s[2] + " look the same with his feet above or below it");
        }
    }

    static void chainChecks(World world, Room living, Door office) {
        System.out.println("3) the whole chain through the rules (select first, then E; nothing automatic)");
        Inventory inv = new Inventory();
        WaterPuzzle water = new WaterPuzzle(); SafePuzzle safe = new SafePuzzle(); PegPuzzle pegs = new PegPuzzle(); Radio radio = new Radio(); MirrorPuzzle mirror = new MirrorPuzzle();
        Interactions r = new Interactions(inv, water, safe, pegs, radio, mirror);

        r.use("dishes", null);                         check(inv.has("cup") && inv.selected() == null, "drawer gives the glass, not selected");
        r.use("sink", null);                           check(inv.has("cup") && !inv.has("cup_water"), "sink with nothing selected does not fill it");
        r.use("sink", Items.CUP);                      check(inv.has("cup_water"), "selected glass at the sink becomes a glass of water");
        r.use("vessels", Fragments.item(Fragments.MIRROR, 2));    check(!r.shadowed("vessels"), "the bathroom's fragment lifts the shadow from the kitchen table first");
        r.use("vessels", null);                        check(!water.started(), "vessels with nothing selected do not start it");
        Interactions.Result res = r.use("vessels", Items.CUP_WATER);
        check(water.started() && res.openPuzzle && !inv.has("cup_water"), "glass of water poured in: puzzle starts, glass used up");
        // solve by BFS over pours
        check(WaterPuzzle.solvable() && WaterPuzzle.deadEnds() == 0, "water puzzle solvable, no dead ends");
        List<int[]> pours = waterSolution();
        for (int[] p : pours) water.pour(p[0], p[1]);
        check(water.solved() && water.level(0) == 8 && water.keyAvailable(), "pitcher holds 8 after " + pours.size() + " pours; key available");
        check(!inv.has("officekey"), "key is not handed over automatically");
        water.takeKey(); inv.add(Items.OFFICE_KEY);
        res = r.door(office, null);                    check(office.isLocked() && !res.passDoor, "E at the locked door without the key does nothing");
        res = r.door(office, Items.OFFICE_KEY);        check(!office.isLocked() && !inv.has("officekey"), "selected key unlocks the office door and is used up");
        check(!living.isBlocked(new Rectangle(300, 56, 10, 10)), "door is walkable once unlocked");

        r.use("cabinet", Items.SHOES);                 check(!inv.has("codepaper"), "wrong item at the cabinet does nothing");
        r.use("cabinet", null);                        check(inv.has("codepaper"), "cabinet gives the crumpled paper");
        check(!safe.tryCode("0000") && safe.tryCode(SafePuzzle.CODE) && safe.isOpen(), "safe: wrong code fails, right code opens");
        check(PegPuzzle.solvable(), "dots puzzle solvable (shortest " + PegPuzzle.shortest() + " moves)");
        for (Move m : new Solver().solve(Board.startState())) pegs.rotate(m.hub(), m.label().endsWith("counter-clockwise") ? false : true);
        check(pegs.solved(), "dots puzzle solved by the solver's moves");
        Radio rd = new Radio(); for (int s : Radio.SECRET) { rd.use("dial", "" + s); rd.use("knob", ""); }
        check(rd.isSolved(), "radio solved by the painting's order");
        Radio wrong = new Radio(); wrong.use("dial", "0"); wrong.use("knob", "");
        check(wrong.crackled() && wrong.progress() == 0, "radio: a wrong stop crackles and starts over");
        mirrorChecks(world, r, inv, mirror);
    }

    /** The shortest list of pours (from, to) that leaves 8 in the pitcher, found by BFS over the states. */
    static List<int[]> waterSolution() {
        Map<String, String> prev = new HashMap<>(); Deque<int[]> q = new ArrayDeque<>(); q.add(WaterPuzzle.START.clone());
        Map<String, int[]> from = new HashMap<>(); String sk = Arrays.toString(WaterPuzzle.START); prev.put(sk, null); int[] goal = null;
        while (!q.isEmpty() && goal == null) {
            int[] s = q.poll();
            for (int a = 0; a < 3; a++) for (int b = 0; b < 3; b++) if (a != b) {
                int[] p = s.clone(); int n = Math.min(p[a], WaterPuzzle.CAP[b] - p[b]); p[a] -= n; p[b] += n;
                String k = Arrays.toString(p);
                if (n > 0 && !prev.containsKey(k)) { prev.put(k, Arrays.toString(s)); from.put(k, new int[]{a, b}); q.add(p); if (p[0] == 8) { goal = p; break; } }
            }
        }
        LinkedList<int[]> pours = new LinkedList<>();
        for (String k = Arrays.toString(goal); prev.get(k) != null; k = prev.get(k)) pours.addFirst(from.get(k));
        return pours;
    }

    /** The bathroom mirror: its items only exist after the mirror has been used, and each one lies in a different room. */
    static void mirrorChecks(World world, Interactions r, Inventory inv, MirrorPuzzle mirror) {
        check(!r.available("hairtie_spot") && !r.available("id_spot") && !r.available("shoes_spot"), "before the mirror is used, none of the three items is out in the house");
        r.use("hairtie_spot", null); r.use("id_spot", null); r.use("shoes_spot", null);
        check(!inv.has("hairtie") && !inv.has("idcard") && !inv.has("shoes"), "E on an item's spot before the mirror gives nothing");
        for (String id : world.roomIds()) for (Hotspot h : world.getRoom(id).getHotspots()) check(!h.isPickup() || !r.available(h.getId()), id + ": pickup " + h.getId() + " is not offered yet");
        check(!world.getRoom(Bathroom.ID).getHotspots().stream().anyMatch(Hotspot::isPickup), "the bathroom itself holds none of the items");
        Set<String> rooms = new HashSet<>(); int pickups = 0;
        for (String id : world.roomIds()) for (Hotspot h : world.getRoom(id).getHotspots()) if (h.isPickup()) { pickups++; rooms.add(id); }
        check(pickups == 3 && rooms.size() == 3, "three items, in three different rooms " + rooms);
        Interactions.Result res = r.use("mirror", null);
        check(r.mirrorUsed() && Interactions.Result.MIRROR.equals(res.view), "E on the mirror opens it and calls the three items out");
        check(r.available("hairtie_spot") && r.available("id_spot") && r.available("shoes_spot"), "now all three items are lying in their rooms");
        r.use("hairtie_spot", Items.CUP);              check(!inv.has("hairtie"), "a selected item at a pickup does nothing");
        r.use("hairtie_spot", null); r.use("id_spot", null); r.use("shoes_spot", null);
        check(inv.has("shoes") && inv.has("idcard") && inv.has("hairtie"), "hair tie, ID and shoes each picked up by E");
        check(!r.available("hairtie_spot") && !r.available("id_spot") && !r.available("shoes_spot"), "a taken item is gone from its spot");
        r.placeOnMirror(Items.CUP, 0);                 check(mirror.count() == 0 && inv.has("shoes"), "wrong item dropped on the mirror is never used up");
        r.placeOnMirror(Items.SHOES, 0); r.placeOnMirror(Items.ID_CARD, 2); r.placeOnMirror(Items.HAIR_TIE, 1);
        check(mirror.count() == 0 && inv.has("shoes") && inv.has("idcard") && inv.has("hairtie"), "the right item on the wrong part of the glass changes nothing");
        r.placeOnMirror(Items.HAIR_TIE, 0);
        check(mirror.isCleared(0) && !mirror.isCleared(1) && !mirror.isCleared(2) && !inv.has("hairtie"), "hair tie on the head reveals the head only and is used up");
        r.placeOnMirror(Items.ID_CARD, 1); r.placeOnMirror(Items.SHOES, 2);
        check(mirror.solved() && !inv.has("shoes") && !inv.has("idcard") && !inv.has("hairtie"), "mirror: ID on the body and shoes on the legs finish it; all three items used up");
        check(inv.notes().isEmpty(), "nothing is written in the notebook after waking up in the Past");
    }

    static void fragmentChecks() {
        System.out.println("4) memory fragments are numbered by how many the player already has, not by the puzzle");
        Fragments fr = new Fragments();
        check(fr.nextNumber() == 1 && fr.nextNumber() == 2 && fr.nextNumber() == 3 && fr.delivered() == 3, "numbers go 1, 2, 3 in the order they are given");
        check(Fragments.label(2).equals("Memory fragment 2 of 4") && Fragments.item(2, 1).name.equals("Memory fragment 1 of 4") && Fragments.item(2, 1).id.equals("frag3"),
              "the radio-or-vault piece received first is called fragment 1 of 4, and keeps its own piece of glass");
        check(Fragments.landed(1).contains("Memory fragment 1 of 4") && Fragments.landed(1).contains("3 more to find"), "the notification uses that number");
    }

    /** The MC stands still from the moment a fragment is earned until it has landed in the bag and its flash is over (Session.fragmentOnTheWay). */
    static void fragmentLockChecks() throws Exception {
        System.out.println("4b) the MC cannot move from the solve until the fragment has landed and its flash is over");
        World present = new World(); present.addRoom(new PresentLivingRoom()); present.start(PresentLivingRoom.ID);
        World past = new World(); past.addRoom(new LivingRoom()); past.start(LivingRoom.ID);
        game.engine.Session s = new game.engine.Session(present, past);
        game.ui.Input in = new game.ui.Input();
        java.lang.reflect.Field q = game.engine.Session.class.getDeclaredField("fragQueue"); q.setAccessible(true);
        java.lang.reflect.Method way = game.engine.Session.class.getDeclaredMethod("fragmentOnTheWay"); way.setAccessible(true);
        ((ArrayDeque<Integer>) q.get(s)).add(Fragments.RADIO);                         // a puzzle has just been solved
        in.keyPressed(new java.awt.event.KeyEvent(new javax.swing.JPanel(), java.awt.event.KeyEvent.KEY_PRESSED, 0, 0, java.awt.event.KeyEvent.VK_LEFT, '\0'));   // he is held walking left
        java.lang.reflect.Field f = game.engine.Session.class.getDeclaredField("inv"); f.setAccessible(true); Inventory bag = (Inventory) f.get(s);
        int x = s.player().getX(), y = s.player().getY(), ticks = 0;
        boolean still = true, was = (boolean) way.invoke(s);
        while ((boolean) way.invoke(s) && ticks++ < 2000) { s.update(0.016, in); if (!(boolean) way.invoke(s)) break; still &= s.player().getX() == x && s.player().getY() == y; }   // (the tick the flash ends is already free)
        check(was && ticks > 10 && still, "he stays put while the fragment waits and flies (" + ticks + " ticks)");
        check(!(boolean) way.invoke(s) && bag.has(Fragments.ITEMS[Fragments.RADIO].id), "the lock ends once the animation is over, and the fragment is in the bag");
        for (int i = 0; i < 10; i++) s.update(0.016, in);
        check(s.player().getX() != x || s.player().getY() != y, "after that he can walk again");
    }

    /**
     * Without a screen game.Sound opens no audio line, but it logs every request: so the hooks can be checked even before the files exist.
     * (That every name is one tools/MakeSounds makes is checked by tools.ToolsCheck.)
     */
    @SuppressWarnings("unchecked")
    static void soundChecks() throws Exception {
        System.out.println("11) sounds: a missing file plays nothing, loops end with their reason, and the game asks for its sounds");
        Sound.clearLog();
        Sound.play("no_such_sound");
        check(Sound.recent().contains("no_such_sound"), "a sound with no file is asked for, and nothing breaks");
        Sound.loop("radio_static"); Sound.endFrame();
        boolean on = Sound.loopsNow().contains("radio_static");
        Sound.endFrame();
        check(on && Sound.loopsNow().isEmpty(), "a loop runs while it is asked for every frame, and stops the frame it is not");
        Sound.clearLog(); Sound.music("music/past"); Sound.music("music/past");
        check(Sound.recent().size() == 1 && "music/past".equals(Sound.musicNow()), "asking for the music that plays changes nothing");

        World present = new World(); present.addRoom(new PresentLivingRoom()); present.start(PresentLivingRoom.ID);
        World past = new World(); past.addRoom(new LivingRoom()); past.start(LivingRoom.ID);
        game.engine.Session s = new game.engine.Session(present, past);
        game.ui.Input in = new game.ui.Input();
        s.update(0.016, in);
        check("music/present_room".equals(Sound.musicNow()), "the Present starts near silent (its room tone)");
        java.lang.reflect.Field q = game.engine.Session.class.getDeclaredField("fragQueue"); q.setAccessible(true);
        ((ArrayDeque<Integer>) q.get(s)).add(Fragments.RADIO);
        Sound.clearLog();
        boolean shimmered = false;
        for (int i = 0; i < 400; i++) { s.update(0.016, in); shimmered |= Sound.loopsNow().contains("frag_shimmer"); }
        List<String> heard = Sound.recent();
        check(heard.containsAll(List.of("frag_crack", "frag_burst", "frag_fly", "frag_land_1")) && heard.indexOf("frag_burst") < heard.indexOf("frag_land_1"),
                "a fragment: crack, burst, flight, then the landing tink " + heard);
        check(shimmered && !Sound.loopsNow().contains("frag_shimmer"), "its shimmer loops while it hangs and stops once it is gone");
        in.keyPressed(new java.awt.event.KeyEvent(new javax.swing.JPanel(), java.awt.event.KeyEvent.KEY_PRESSED, 0, 0, java.awt.event.KeyEvent.VK_LEFT, '\0'));
        Sound.clearLog();
        for (int i = 0; i < 40; i++) s.update(0.016, in);
        check(Collections.frequency(Sound.recent(), "step_present") >= 2, "walking in the Present: a heavy footstep every few ticks");

        Inventory bag = new Inventory();
        Interactions r = new Interactions(bag, new WaterPuzzle());
        Door locked = new Door(0, 0, 8, 32, game.world.Direction.WEST, "x", 0, 0).lockedWith("officekey", "Locked.");
        check("door_locked".equals(r.door(locked, null).sound) && "door_open".equals(r.door(locked, Items.OFFICE_KEY).sound), "a locked door rattles; the key opens it with a creak");
        Door shadowed = new game.world.ShadowDoor(0, 0, 8, 32, game.world.Direction.WEST, "x", 0, 0, radioPiece.id, "A shadow.");
        check("shadow_lifted".equals(r.door(shadowed, radioPiece).sound), "a shadowed door crumbles away with its own sound (Door.unlockSound is overridden)");
        check("item_pickup".equals(r.use("dishes", null).sound), "taking the glass from the drawer makes a pickup sound");

        game.story.BossFight boss = new game.story.BossFight();
        World ew = endgameWorld();
        ew.enterAt(TangledRoom.ID, s.player(), game.story.BossFight.START_X, game.story.BossFight.START_Y);
        Set<String> fight = new HashSet<>();
        boss.start(s.player());
        for (int i = 0; i < 1500; i++) { Sound.clearLog(); boss.update(0.016, s.player(), ew.getCurrent()); fight.addAll(Sound.recent()); }
        check(fight.containsAll(List.of("shadow_appear", "boss_flash_charge", "boss_flash", "player_hurt")),
                "the boss (he stands still): it appears with a growl, the camera charges and flashes, and he is hurt " + fight);
    }

    // ------------------------------------------------------------------ helpers for the endgame checks
    /** Every position a 10x10 box can walk to from (x, y), in 2 px steps (key x*1000+y). */
    static Set<Integer> flood(Room room, int x, int y) {
        Set<Integer> seen = new HashSet<>(); Deque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{x, y}); seen.add(x * 1000 + y);
        while (!q.isEmpty()) {
            int[] p = q.poll();
            for (int[] d : new int[][]{{2,0},{-2,0},{0,2},{0,-2}}) {
                int nx = p[0] + d[0], ny = p[1] + d[1];
                if (seen.contains(nx * 1000 + ny) || room.isBlocked(new Rectangle(nx, ny, 10, 10))) continue;
                seen.add(nx * 1000 + ny); q.add(new int[]{nx, ny});
            }
        }
        return seen;
    }
    /** Can the box walk from (x, y) until it touches `target`? */
    static boolean reaches(Room room, int x, int y, Rectangle target) {
        for (int k : flood(room, x, y)) if (new Rectangle(k / 1000, k % 1000, 10, 10).intersects(target)) return true;
        return false;
    }
    /** Can the box walk from (x, y) to where its centre is within r of (cx, cy)? */
    static boolean reachesNear(Room room, int x, int y, int cx, int cy, int r) {
        for (int k : flood(room, x, y)) if (Math.hypot(k / 1000 + 5 - cx, k % 1000 + 5 - cy) <= r) return true;
        return false;
    }
    static World endgameWorld() {
        World w = new World();
        w.addRoom(new LivingRoom()); w.addRoom(new Bathroom()); w.addRoom(new Kitchen()); w.addRoom(new FathersOffice());
        w.addRoom(new MCBedroom()); w.addRoom(new MemoryRoom()); w.addRoom(new TangledRoom());
        w.start(LivingRoom.ID);
        for (Door d : w.getRoom(LivingRoom.ID).getDoors()) d.unlock();      // the office and the two shadowed doors: the chase comes after all three puzzles
        return w;
    }

    /** The shadow chase, the hidden room with the photo frame, and the boss. */
    /** The room as GamePanel draws it (no player): room, the remnants behind him, the furniture in front, the remnants in front. */
    static java.awt.image.BufferedImage frame(Room rm, int feetY) {
        java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(320, 192, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = im.createGraphics();
        rm.draw(g); rm.drawRemnants(g, feetY, false); rm.drawFront(g, feetY); rm.drawRemnants(g, feetY, true);
        g.dispose();
        return im;
    }

    /** The chase's pairing of its doors, as an array (door i leads to door a[i]). */
    static int[] pairs(Chase c) {
        int[] a = new int[c.doors().size()];
        for (int i = 0; i < a.length; i++) a[i] = c.pairOf(i);
        return a;
    }

    /** A fair scramble: a perfect matching, west doors to east doors, never into its own room, and every room reachable (BFS over the rooms). */
    static boolean scrambled(Chase c) {
        int n = c.doors().size();
        for (int i = 0; i < n; i++) if (c.pairOf(c.pairOf(i)) != i || c.pairOf(i) == i || c.roomOfDoor(i).equals(c.roomOfDoor(c.pairOf(i)))
                || c.doors().get(i).getSide() == c.doors().get(c.pairOf(i)).getSide()) return false;
        Set<String> seen = new HashSet<>(List.of(LivingRoom.ID));
        Deque<String> q = new ArrayDeque<>(seen);
        while (!q.isEmpty()) {
            String r = q.poll();
            for (int i = 0; i < n; i++) if (c.roomOfDoor(i).equals(r) && seen.add(c.roomOfDoor(c.pairOf(i)))) q.add(c.roomOfDoor(c.pairOf(i)));
        }
        return seen.size() == Chase.ROOMS.length;
    }

    /** Plays `secs` of the chase; each time the shadow comes into his room he goes through a door at once, so it never reaches him. */
    static void keepAway(Chase c, Player p, World w, double secs) { keepAway(c, p, w, secs, false, () -> false); }

    /** The same, with Shift held or not (he is always trying to move then), stopping early once `stop` is true. */
    static void keepAway(Chase c, Player p, World w, double secs, boolean sprint, BooleanSupplier stop) {
        for (int tick = 0; tick * 0.016 < secs && !stop.getAsBoolean(); tick++) {
            c.steer(sprint, sprint);
            c.update(0.016, p, w);
            if (w.getCurrent().getId().equals(c.shadowRoom())) hop(c, p, w);   // the moment it is in his room, he goes through a door
        }
    }

    /** He goes through a door of the room he is in (not the way on). */
    static void hop(Chase c, Player p, World w) {
        List<Door> doors = c.doors();
        for (int i = 0; i < doors.size(); i++) {
            if (!c.roomOfDoor(i).equals(w.getCurrent().getId()) || doors.get(i) == c.wayOn()) continue;
            c.travel(doors.get(i), p, w);
            return;
        }
    }

    /** He walks onto shard k of this round (and stays a tick). */
    static void pickShard(Chase c, Player p, World w, int k) {
        Object[] s = Chase.SHARDS[c.round() - 1][k];
        w.enterAt((String) s[0], p, (int) s[1], (int) s[2]);
        c.update(0.016, p, w);
    }

    static void endgameChecks() {
        System.out.println("6) the shadow chase");
        World w = endgameWorld();
        Room hub = w.getRoom(LivingRoom.ID);
        check(!hub.isBlocked(new Rectangle(Chase.START_X, Chase.START_Y, 10, 10)) && !hub.isBlocked(new Rectangle(Chase.SHADOW_X, Chase.SHADOW_Y, 10, 10)),
              "the chase start and the shadow's place are free floor");

        // the shadow: faster than walking, slower than a sprint
        Shadow sh = new Shadow(); sh.place(30, 64);
        Player far = new Player(296, 64);
        for (int i = 0; i < 120; i++) sh.chase(far, hub);
        int moved = Math.abs(sh.getX() - 30) + Math.abs(sh.getY() - 64);
        check(moved > 150 && moved < 240, "a shadow at the old speed does about 1.5 px a tick (" + moved + " px in 120 ticks)");
        Shadow fast = new Shadow(); fast.place(30, 64); fast.setSpeed(2.2);
        for (int i = 0; i < 100; i++) fast.chase(far, hub);
        moved = Math.abs(fast.getX() - 30);
        check(moved > 100 * Player.SPEED && moved < 100 * Player.SPRINT, "round 1's shadow (2.2 px a tick) outruns a walk and loses to a sprint (" + moved + " px in 100 ticks)");
        Player walker = new Player(100, 64);
        Shadow chaser = new Shadow(); chaser.place(60, 64); chaser.setSpeed(2.4);
        for (int i = 0; i < 80; i++) { walker.step(1, 0, hub); chaser.chase(walker, hub); }
        check(walker.getX() - chaser.getX() < 25, "... and it closes in on him while he walks away (" + (walker.getX() - chaser.getX()) + " px behind after 80 ticks, from 40)");

        // play it: the intro, then the run
        Chase c = new Chase();
        Player p = new Player(60, 60);
        w.enterAt(MCBedroom.ID, p, 60, 100);
        c.start();
        for (int i = 0; i < 600 && !c.running(); i++) c.update(0.016, p, w);
        check(c.running() && w.getCurrent() == hub && p.getX() == Chase.START_X && c.round() == 1 && c.hearts() == 3,
              "after the intro he is in the Living Room, running, with 3 hearts");

        // the scrambled house
        List<Door> doors = c.doors();
        check(doors.size() == 12, "12 doors: the Living Room's 4, and 2 in each side room (one extra)");
        int[] round1 = pairs(c);
        check(scrambled(c), "round 1: every door leads to a door of another room and back, a west door to an east door, and every room can be reached");
        for (Object[] d : Chase.DROPS) w.getRoom((String) d[0]).addTempSolid(Chase.foot(d));
        for (String id : Chase.ROOMS) {
            Room r = w.getRoom(id);
            List<Rectangle> targets = new ArrayList<>();
            for (int i = 0; i < doors.size(); i++) if (c.roomOfDoor(i).equals(id)) targets.add(doors.get(i).getBounds());
            for (Object[][] round : Chase.SHARDS) for (Object[] s : round) if (s[0].equals(id)) targets.add(new Rectangle((int) s[1], (int) s[2], 8, 8));
            if (id.equals(MCBedroom.ID)) targets.add(new Rectangle(Chase.ESCAPE_X, Chase.ESCAPE_Y, 8, 32));
            boolean ok = true;
            for (int i = 0; i < doors.size(); i++) {
                if (!c.roomOfDoor(i).equals(id)) continue;
                Door d = doors.get(i);
                ok &= !r.isBlocked(new Rectangle(d.getSpawnX(), d.getSpawnY(), 10, 10));
                for (Rectangle tg : targets) ok &= reaches(r, d.getSpawnX(), d.getSpawnY(), tg);
            }
            check(ok, id + ": with every piece of furniture fallen, each door lands him on free floor, and from it every door and shard can be reached");
        }
        for (String id : Chase.ROOMS) w.getRoom(id).clearTempSolids();
        int i0 = 0, back;
        Door d0 = doors.get(i0), to = doors.get(c.pairOf(i0));
        c.travel(d0, p, w);
        check(w.getCurrent().getId().equals(c.roomOfDoor(c.pairOf(i0))) && p.getX() == to.getSpawnX() && p.getY() == to.getSpawnY(),
              "a door leads where the scramble says, and he comes out in front of the other door");
        check(to.getSide() != d0.getSide() && p.facing() == d0.getSide(), "out through a " + d0.getSide() + " door, in through a " + to.getSide() + " door, still facing " + d0.getSide());
        back = c.pairOf(i0);
        c.travel(doors.get(back), p, w);
        check(w.getCurrent() == hub && p.getX() == d0.getSpawnX(), "and that door leads back");

        // shards, and the light
        int light0 = c.lightRadius();
        keepAway(c, p, w, 3);
        check(c.running() && c.lightRadius() < light0, "his light shrinks as the round goes on (" + light0 + " -> " + c.lightRadius() + " px)");
        int lightBefore = c.lightRadius();
        pickShard(c, p, w, 0);
        check(c.shardsFound() == 1 && c.lightRadius() > lightBefore && !c.wayOpen(), "a shard makes his light bigger again; one is not enough");

        // the sprint
        keepAway(c, p, w, 0.5, true, () -> false);
        check(c.sprinting() && c.playerSpeed() == Player.SPRINT && c.stamina() < 1, "Shift: he sprints, and it costs stamina");
        keepAway(c, p, w, 5, true, c::winded);
        check(c.winded() && !c.sprinting() && c.playerSpeed() == Player.SPEED, "out of stamina: he is winded and can only walk, even with Shift held");
        keepAway(c, p, w, 0.5, true, () -> false);
        check(c.winded() && !c.sprinting(), "... until enough of it is back");
        keepAway(c, p, w, 5, false, () -> !c.winded());
        check(!c.winded() && c.stamina() >= 0.4 && c.stamina() < 0.45, "it comes back while he walks; he can sprint again once it is partly back");
        c.steer(false, false);

        // the lunge: in line with him it flickers, then dashes; out of its line he is safe, in it he is hit
        check(!hub.isBlocked(new Rectangle(100, 176, 10, 10)) && !hub.isBlocked(new Rectangle(60, 176, 10, 10)) && !hub.isBlocked(new Rectangle(100, 150, 10, 10)), "(the lunge test stands on free floor)");
        w.enterAt(LivingRoom.ID, p, 100, 176);
        c.putShadow(60, 176, w);
        c.update(0.016, p, w);
        check(c.shadowLunging(), "close and in line: the shadow gets ready to lunge");
        p.moveTo(100, 150);
        boolean dazed = false;
        for (int i = 0; i < 80 && !dazed; i++) { c.update(0.016, p, w); dazed = c.shadowDazed(); }
        check(dazed && c.hearts() == 3, "he steps out of its line: it lunges past, misses, and is dazed");
        p.moveTo(100, 176);
        c.putShadow(60, 176, w);
        for (int i = 0; i < 80 && c.hearts() == 3; i++) c.update(0.016, p, w);
        check(c.hearts() == 2 && c.shadowDazed(), "he stays in its line: the lunge costs a heart, and the shadow backs off dazed");

        // falling furniture: it falls when he comes near; it stuns the shadow, hurts him, or stays and blocks
        Object[] dropA = Chase.DROPS[0], dropB = Chase.DROPS[1], dropC = Chase.DROPS[2];
        p.moveTo(150, 64);
        c.putShadow(24, 166, w);
        for (int i = 0; i < 70; i++) c.update(0.016, p, w);
        check(hub.isBlocked(Chase.foot(dropA)), "near a drop spot it falls, and on bare floor it stays and blocks the way");
        p.moveTo(200, 80);
        c.putShadow(24, 166, w);
        for (int i = 0; i < 58; i++) c.update(0.016, p, w);
        Rectangle fb = Chase.foot(dropB);
        c.putShadow(fb.x + 2, fb.y, w);
        for (int i = 0; i < 12 && !c.shadowDazed(); i++) c.update(0.016, p, w);
        check(c.shadowDazed() && !hub.isBlocked(fb), "on the shadow: it is stunned, and the furniture breaks");
        Rectangle fc = Chase.foot(dropC);
        w.enterAt(LivingRoom.ID, p, fc.x + 2, fc.y);
        int heartsBefore = c.hearts();
        c.putShadow(24, 166, w);
        for (int i = 0; i < 70 && c.hearts() == heartsBefore; i++) c.update(0.016, p, w);
        check(c.hearts() == heartsBefore - 1 && !hub.isBlocked(fc), "on him: a heart, and it breaks");

        // no hearts left: the round starts over (its shards back, the same doors, all the hearts)
        boolean caught = false;
        for (int i = 0; i < 60 * 30 && !caught; i++) { c.update(0.016, p, w); caught = !c.running(); }
        check(caught, "standing still, he is hit until no hearts are left");
        for (int i = 0; i < 300 && !c.running(); i++) c.update(0.016, p, w);
        check(c.running() && c.round() == 1 && c.hearts() == 3 && c.shardsFound() == 0 && Arrays.equals(pairs(c), round1)
              && w.getCurrent() == hub && p.getX() == Chase.START_X && !hub.isBlocked(Chase.foot(dropA)),
              "caught: round 1 again, the shards back, the same doors, all the hearts, nothing fallen");
        c.travel(doors.get(i0), p, w);
        for (int i = 0; i < 150 && c.shadowRoom() == null; i++) c.update(0.016, p, w);
        check(w.getCurrent().getId().equals(c.shadowRoom()), "the shadow comes through the door after him");
        boolean cameOut = false;
        for (int tick = 0; tick < 200 && !cameOut; tick++) {
            c.update(0.016, p, w);
            cameOut = w.getCurrent().getId().equals(c.shadowRoom());
            if (tick % 10 == 9 && !cameOut) hop(c, p, w);
        }
        check(cameOut, "hopping through doors every few steps does not hold it off: it still comes out where he is");
        hop(c, p, w);

        // the three rounds
        boolean goalsOk = true;
        for (int k = 0; k < 3; k++) { goalsOk &= ("Gather the light shards " + c.shardsFound() + "/3").equals(c.goal()); pickShard(c, p, w, k); }
        check(goalsOk && c.goal().equals("Find the open door: " + w.getRoom(Bathroom.ID).getName()),
              "the goal line counts the shards (0/3, 1/3, 2/3), then names the room of the open door");
        Door way = c.wayOn();
        check(c.wayOpen() && way == doors.get(doors.indexOf(way)) && w.getRoom(Bathroom.ID).getDoors().contains(way), "3 shards: the way on opens (round 1: a door in the bathroom glows)");
        c.travel(way, p, w);
        for (int i = 0; i < 300 && !c.running(); i++) c.update(0.016, p, w);
        check(c.running() && c.round() == 2 && w.getCurrent() == hub && !Arrays.equals(pairs(c), round1) && scrambled(c),
              "through it: round 2, in the Living Room, and the house is scrambled another way");
        for (int k = 0; k < 3; k++) pickShard(c, p, w, k);
        way = c.wayOn();
        check(c.wayOpen() && w.getRoom(Kitchen.ID).getDoors().contains(way), "round 2's way on is in the kitchen");
        c.travel(way, p, w);
        for (int i = 0; i < 300 && !c.running(); i++) c.update(0.016, p, w);
        check(c.running() && c.round() == 3 && scrambled(c), "through it: round 3");
        java.awt.image.BufferedImage lit = new java.awt.image.BufferedImage(320, 192, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D lg = lit.createGraphics();
        c.drawLantern(lg, hub, p); lg.dispose();
        int farX = p.getX() < 160 ? 280 : 40;
        check((lit.getRGB(p.getX() + 5, p.getY() + 5) >>> 24) == 0 && (lit.getRGB(farX, 180) >>> 24) > 150, "the chase: it is light around him and dark far away");
        Room bedroom = w.getRoom(MCBedroom.ID);
        for (int k = 0; k < 3; k++) pickShard(c, p, w, k);
        Door escape = null;
        for (Door d : bedroom.getDoors()) if (d.isOneWay()) escape = d;
        check(c.wayOpen() && escape != null && c.wayOn() == escape, "round 3's shards: the door that was never there appears in his bedroom");
        c.travel(escape, p, w);
        check(c.finished() && c.takeEnteredHidden() && w.getCurrent().getId().equals(MemoryRoom.ID), "through it: the hidden room, and the chase is over");
        boolean extrasGone = true;
        for (String id : Chase.ROOMS) extrasGone &= w.getRoom(id).getDoors().size() == (id.equals(LivingRoom.ID) ? 4 : 1);
        check(extrasGone, "the extra doors are gone again");

        System.out.println("7) the hidden room, the 4th fragment and the photo frame");
        MemoryRoom hidden = (MemoryRoom) w.getRoom(MemoryRoom.ID);
        check(hidden.getDoors().isEmpty(), "there is no way back");
        Set<Integer> inside = flood(hidden, MemoryRoom.ARRIVE_X, MemoryRoom.ARRIVE_Y);
        check(!inside.isEmpty(), "he lands on free floor");
        for (Hotspot h : hidden.getHotspots()) {
            boolean found = false;
            for (int k : inside) if (h.near(new Rectangle(k / 1000, k % 1000, 10, 10))) found = true;
            check(found, "reachable: " + h.getLabel());
        }
        Fragments fr = new Fragments();
        fr.nextNumber(); fr.nextNumber(); fr.nextNumber();
        check(Fragments.label(fr.nextNumber()).equals("Memory fragment 4 of 4"), "the piece on the floor is fragment 4 of 4");
        check(fr.newlyEarned(new MirrorPuzzle(), new Radio(), new PegPuzzle(), true).equals(java.util.List.of(3)), "picking it up earns the 4th piece");
        Inventory inv = new Inventory();
        for (int i = 0; i < 4; i++) inv.add(Fragments.item(i, i + 1));
        inv.add(Items.CUP);
        PicturePuzzle pic = new PicturePuzzle();
        pic.place(Fragments.item(0, 1), 1, inv);
        check(pic.count() == 0 && inv.has("frag1"), "a piece in the wrong place stays in the bag");
        check(pic.place(Items.CUP, 0, inv) != null && inv.has("cup") && pic.count() == 0, "something that is not glass is refused");
        for (int i = 0; i < 4; i++) pic.place(Fragments.item(i, i + 1), i, inv);
        check(pic.solved() && !inv.has("frag1") && !inv.has("frag4"), "every piece in its own place: the glass is whole, the pieces are used up");
        hidden.openBossDoor(game.story.BossFight.START_X, game.story.BossFight.START_Y);
        check(hidden.bossDoorOpen() && hidden.getDoors().size() == 1 && reaches(hidden, MemoryRoom.ARRIVE_X, MemoryRoom.ARRIVE_Y, hidden.getDoors().get(0).getBounds()),
              "then a door appears, and he can walk to it");
        w.travel(hidden.getDoors().get(0), p);
        check(w.getCurrent().getId().equals(TangledRoom.ID) && p.getX() == game.story.BossFight.START_X, "it is a one-way door into the boss room");

        System.out.println("8) the boss: three phases, each its own");
        Room tangled = w.getRoom(TangledRoom.ID);
        int sx = game.story.BossFight.START_X, sy = game.story.BossFight.START_Y;
        check(!tangled.isBlocked(new Rectangle(sx, sy, 10, 10)), "he lands on free floor");
        for (int k = 0; k < game.story.BossFight.SPOTS.length; k++) {
            int[] s = game.story.BossFight.SPOTS[k];
            check(reachesNear(tangled, sx, sy, s[0] + 6, s[1] + 6, 16), "memory " + (k + 1) + " can be reached");
        }
        boolean giveOk = true;
        for (int bx = 90; bx <= 230; bx += 20) giveOk &= reachesNear(tangled, sx, sy, bx, 114, 18);
        check(giveOk, "the spot in front of the boss can be reached wherever it drifts");
        boolean patchesOk = true;
        for (int[] d : game.story.BossFight.darkPatches()) patchesOk &= reachesNear(tangled, sx, sy, d[0] + d[2] / 2, d[1] + d[3] / 2, 3);
        check(patchesOk, "phase 1: every dark patch can be reached");
        int ts = game.story.BossFight.tileSize();
        int[][] path = game.story.BossFight.safePath();
        boolean pathOk = path[0][0] == (sx + 5) / ts && path[0][1] == (sy + 5) / ts, slippersOn = false, giveRow = true;
        for (int i = 0; i < path.length; i++) {
            pathOk &= reachesNear(tangled, sx, sy, path[i][0] * ts + ts / 2, path[i][1] * ts + ts / 2, 3);
            if (i > 0) pathOk &= Math.abs(path[i][0] - path[i - 1][0]) + Math.abs(path[i][1] - path[i - 1][1]) == 1;
            int[] s1 = game.story.BossFight.SPOTS[1];
            slippersOn |= path[i][0] == (s1[0] + 6) / ts && path[i][1] == (s1[1] + 6) / ts;
        }
        for (int bx = 90; bx <= 230; bx += 10) {
            boolean any = false;
            for (int[] s : path) any |= Math.hypot(s[0] * ts + ts / 2 - bx, s[1] * ts + ts / 2 - 114) <= 18;
            giveRow &= any;
        }
        check(pathOk && slippersOn && giveRow, "phase 2: the slipper path starts where he lands, is one walk of free tiles, passes the slippers, and reaches the boss wherever it drifts");
        boolean piecesOk = true;
        for (int[] h : game.story.BossFight.pieceHomes()) piecesOk &= !tangled.isBlocked(new Rectangle(h[0], h[1], 10, 10)) && reachesNear(tangled, sx, sy, h[0] + 5, h[1] + 5, 3);
        check(piecesOk, "phase 3: every piece of the clipping starts on free floor he can reach");

        // phase 1: the camera
        game.story.BossFight cam = bossAt(0, tangled);
        Player seen = new Player(sx, sy);
        cam.update(0.016, seen, tangled);
        boolean charged = false;
        for (int i = 0; i < 60 * 6 && cam.hearts() == 3; i++) { cam.update(0.016, seen, tangled); charged |= cam.cameraCharge() > 0; }
        check(charged && cam.hearts() == 2, "phase 1: standing in the open, the viewfinder finds him, charges and flashes: a heart is gone");
        game.story.BossFight cam2 = bossAt(0, tangled);
        int[] dp = game.story.BossFight.darkPatches()[0];
        Player hid = new Player(dp[0] + dp[2] / 2 - 5, dp[1] + dp[3] / 2 - 5);
        double most = 0;
        for (int i = 0; i < 60 * 20; i++) { cam2.update(0.016, hid, tangled); most = Math.max(most, cam2.cameraCharge()); }
        check(game.story.BossFight.hidden(hid) && cam2.hearts() == 3 && most == 0, "phase 1: in a dark patch the camera never charges, however long he stays");

        // phase 2: the floor
        game.story.BossFight fl = bossAt(1, tangled);
        int oc = 6, or = 9;
        check(!game.story.BossFight.onSafePath(oc, or), "phase 2: tile " + oc + "," + or + " is off the path");
        Player off = new Player(oc * ts + ts / 2 - 5, or * ts + ts / 2 - 5);
        boolean fell = false;
        for (int i = 0; i < 60 * 5 && fl.hearts() == 3; i++) { fl.update(0.016, off, tangled); fell |= fl.tileFallen(oc, or); }
        Rectangle ob = off.getBounds();
        int nc = (int) (ob.getCenterX() / ts), nr = (int) (ob.getCenterY() / ts);
        check(fell && fl.hearts() == 2 && !fl.tileFallen(nc, nr) && !tangled.isBlocked(ob), "phase 2: standing still off the path, the floor falls under him: a heart, and he is put back on solid floor");
        off.moveTo(sx, sy);
        boolean closed = false;
        for (int i = 0; i < 60 * 8; i++) { fl.update(0.016, off, tangled); closed |= !fl.tileFallen(oc, or); }
        check(closed && fl.hearts() == 2, "phase 2: on the slipper path nothing falls under him, and the hole closes again");

        // phase 3: the clipping in the wind
        game.story.BossFight wd = bossAt(2, tangled);
        Player blown = new Player(sx, sy);
        int bx0 = -1, by0 = -1; boolean pushed = false;
        for (int i = 0; i < 60 * 5 && !pushed; i++) {
            wd.update(0.016, blown, tangled);
            if (wd.windX() != 0 || wd.windY() != 0) { if (bx0 < 0) { bx0 = blown.getX(); by0 = blown.getY(); } else pushed = blown.getX() != bx0 || blown.getY() != by0; }
        }
        check(pushed, "phase 3: a gust pushes him while he stands still");
        game.story.BossFight pc = bossAt(2, tangled);
        Player taker = new Player(sx, sy);
        double p1x = pc.pieceX(1), p1y = pc.pieceY(1);
        taker.moveTo((int) p1x, (int) p1y); pc.update(0.016, taker, tangled);
        check(pc.piecesHeld() == 0 && Math.hypot(pc.pieceX(1) - p1x, pc.pieceY(1) - p1y) > 4, "phase 3: piece 2 cannot be taken before piece 1: it flutters away");
        for (int i = 0; i < 4; i++) { taker.moveTo((int) pc.pieceX(i), (int) pc.pieceY(i)); pc.update(0.016, taker, tangled); }
        check(pc.piecesHeld() == 4 && pc.carrying(), "phase 3: all 4 pieces in order, and he carries the clipping");

        // the whole fight
        game.story.BossFight b = bossAt(0, tangled);
        Player hero = new Player(sx, sy);
        for (int k = 0; k < 3; k++) {
            String line = giveBack(b, hero, k, tangled);
            check(line != null && b.phase() == k + 1, "memory " + (k + 1) + " won and given back");
            for (int i = 0; i < 200 && k < 2; i++) b.update(0.016, hero, tangled);   // it reels for a moment
        }
        for (int i = 0; i < 200; i++) b.update(0.016, hero, tangled);
        check(b.won() && !b.ended(), "after the third memory it is beaten, and is still shrinking into his shadow a few seconds later");
        for (int i = 0; i < 600; i++) b.update(0.016, hero, tangled);
        check(b.won() && b.ended(), "then it rests as his shadow, and the end follows");

        game.story.BossFight lose = bossAt(0, tangled);
        Player still = new Player(sx, sy);
        int lowest = 3; boolean reset = false;
        for (int i = 0; i < 60 * 90 && !reset; i++) {
            lose.update(0.016, still, tangled);
            lowest = Math.min(lowest, lose.hearts());
            if (lowest == 0 && lose.hearts() == 3 && lose.phase() == 0) reset = true;
        }
        check(reset, "standing still he is hit until no hearts are left, then the fight starts over");
        bossFeelChecks(tangled, sx, sy);
    }

    /** A fight that has reached phase ph (0 - 2), the boss done appearing, and nothing else has happened in that phase. */
    static game.story.BossFight bossAt(int ph, Room tangled) {
        game.story.BossFight b = new game.story.BossFight();
        Player h = new Player(game.story.BossFight.START_X, game.story.BossFight.START_Y);
        b.start(h);
        for (int i = 0; i < 400 && b.playing(); i++) b.update(0.016, h, tangled);
        for (int k = 0; k < ph; k++) {
            giveBack(b, h, k, tangled);
            for (int i = 0; i < 130; i++) b.update(0.016, h, tangled);         // it reels (2 s), and the next phase begins
        }
        return b;
    }

    /** Wins memory k of the fight straight away (the photo or slippers with E, the clipping piece by piece) and gives it back. */
    static String giveBack(game.story.BossFight b, Player h, int k, Room tangled) {
        if (k < game.story.BossFight.SPOTS.length) {
            int[] s = game.story.BossFight.SPOTS[k];
            h.moveTo(s[0] + 1, s[1] + 1);
            b.use(h);
        } else {
            for (int i = 0; i < 4; i++) { h.moveTo((int) b.pieceX(i), (int) b.pieceY(i)); b.update(0.016, h, tangled); }
        }
        if (!b.carrying()) return null;
        h.moveTo(b.giveX() - 5, b.giveY() - 5);
        return b.use(h);
    }

    /** The boss: a lost phase starts again with the memories kept, carrying slows him, and every phase runs and draws without trouble. */
    static void bossFeelChecks(Room tangled, int sx, int sy) {
        java.awt.image.BufferedImage pic = new java.awt.image.BufferedImage(320, 192, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = pic.createGraphics();
        game.story.BossFight c = bossAt(0, tangled);
        Player ch = new Player(sx, sy);
        int[] s0 = game.story.BossFight.SPOTS[0];
        ch.moveTo(s0[0] + 1, s0[1] + 1); c.use(ch);
        int steps = 0; for (int i = 0; i < 100; i++) if (c.mayStep()) steps++;
        check(c.carrying() && steps == 75, "carrying a memory: he rests one tick in four (" + steps + " steps of 100)");
        game.story.BossFight fresh = bossAt(0, tangled), torn = bossAt(2, tangled);
        String torn0 = torn.goal();
        Player tp = new Player(sx, sy);
        tp.moveTo((int) torn.pieceX(0), (int) torn.pieceY(0)); torn.update(0.016, tp, tangled);
        check("Bring back the photo".equals(fresh.goal()) && "Give it back to the shadow".equals(c.goal())
              && "Gather the torn clipping 0/4".equals(torn0) && "Gather the torn clipping 1/4".equals(torn.goal()),
              "the boss's goal line: the memory to bring back, then give it back; the clipping counts its pieces");
        java.awt.image.BufferedImage hud = new java.awt.image.BufferedImage(320, 192, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D hg = hud.createGraphics();
        new game.ui.GoalLine().draw(hg, torn.goal(), null, false, null, false);
        hg.dispose();
        int inCorner = 0, elsewhere = 0;
        for (int y = 0; y < 192; y++) for (int x = 0; x < 320; x++) if ((hud.getRGB(x, y) >>> 24) != 0) { if (y < 24 && x > 160) inCorner++; else elsewhere++; }
        check(inCorner > 0 && elsewhere == 0, "the goal line is drawn only in the top right corner, over the wall, out of the way of the floor (the fights show a title only)");

        game.story.BossFight b = bossAt(2, tangled);
        Player h = new Player(sx, sy);
        check(b.phase() == 2 && !b.carrying(), "two memories are back (phase 3 of 3)");
        int low = 3; boolean shook = false, flashed = false, blinked = false, back = false;
        for (int i = 0; i < 60 * 150 && !back; i++) {
            b.update(0.016, h, tangled);
            if (i % 3 == 0) { b.draw(g, h.getBounds().y + 10, false, h); b.draw(g, h.getBounds().y + 10, true, h); b.drawHud(g); }
            shook |= b.shakeX() != 0 || b.shakeY() != 0; flashed |= b.flash() > 0; blinked |= b.blinkedOut();
            low = Math.min(low, b.hearts());
            if (low == 0 && b.hearts() == 3) back = true;
        }
        check(back && b.phase() == 2, "no hearts left in phase 3: that phase starts again, and the two memories stay given back");
        check(shook && flashed && blinked, "a hit shakes the screen, flashes white, and he blinks while he is safe");
        // every phase runs and draws for 40 s; he stands in the open (off the slipper path in phase 2)
        int[][] stand = {{sx, sy}, {6 * 16 + 3, 9 * 16 + 3}, {sx, sy}};
        for (int ph = 0; ph < 3; ph++) {
            game.story.BossFight q = bossAt(ph, tangled);
            Player hq = new Player(stand[ph][0], stand[ph][1]);
            int lowest = 3;
            for (int i = 0; i < 60 * 40; i++) {
                q.update(0.016, hq, tangled);
                q.draw(g, hq.getBounds().y + 10, false, hq); q.draw(g, hq.getBounds().y + 10, true, hq);
                lowest = Math.min(lowest, q.hearts());
            }
            check(q.phase() == ph && lowest < 3, "phase " + (ph + 1) + ": it runs and draws for 40 s, hits him, and the phase is kept");
        }
        g.dispose();
    }

    /** The Present living room and the prologue that leads into the Past. */
    /** Objectives: every room has one, it is given once only (first visit); the notebook shows it only after that, as a bookmark per room in the Past, and plainly in the Present and the endgame. */
    static void objectiveChecks(World past) {
        System.out.println("9) objectives: once per room; the notebook shows them only after the notification; bookmarks only in the Past house");
        game.story.Objectives obj = new game.story.Objectives();
        game.story.Objectives.Phase P = game.story.Objectives.Phase.PRESENT;
        // the Present: no bookmarks, just the current objective, and only after it was announced
        obj.phase(P);
        check(!obj.tabbed() && obj.pages().isEmpty(), "the Present: no bookmarks, and nothing in the notebook before the notification");
        check(obj.firstVisit(game.rooms.PresentLivingRoom.ID) != null && obj.pages().size() == 1 && !obj.tabbed(), "the Present: after the notification the notebook shows the one current objective, no bookmarks");
        obj.phase(game.story.Objectives.Phase.PAST);
        check(obj.tabbed() && obj.pages().isEmpty(), "waking up in the Past: the Present's objective is gone and no room bookmark exists yet");
        // the Past: one bookmark per room, each only after its notification
        int n = 0;
        for (String id : past.roomIds()) {
            check(game.story.Objectives.has(id), id + " has an objective");
            game.story.Objectives.Objective first = obj.firstVisit(id);
            check(first != null && obj.firstVisit(id) == null, id + ": announced the first time only");
            check(first != null && !first.title().isBlank() && !first.questions().isEmpty() && first.questions().stream().noneMatch(String::isBlank), id + ": it has a title and at least one hint (statement or question)");
            check(obj.pages().size() == ++n && obj.pages().contains(first), id + ": its bookmark appears only after its notification");
        }
        check(obj.pages().size() == past.roomIds().size() && obj.pages().stream().allMatch(o -> o.tab.length() <= 8), "every room of the Past has its own bookmark with a short label");
        // the chase begins: the bookmarks go, the new objectives are shown like in the Present (the newest one only)
        obj.phase(game.story.Objectives.Phase.ENDGAME);
        check(!obj.tabbed() && obj.pages().isEmpty(), "the chase begins: the room bookmarks are gone");
        check(obj.firstVisit(game.rooms.MemoryRoom.ID) != null && obj.pages().size() == 1 && obj.pages().get(0).room.contains("Hidden"), "hidden room: shown plainly after its notification");
        check(obj.firstVisit(game.rooms.TangledRoom.ID) != null && obj.pages().size() == 1 && obj.pages().get(0).room.contains("Tangled"), "tangled house: the new objective replaces the old one");
        check(obj.firstVisit("No_Such_Room") == null, "a room without an objective says nothing");
    }


    /** Objectives that move on with progress, the goal line (always on, out of the way) and the hint when he is stuck. */
    /** Every item of the game: the ones in Items and the four memory fragments. */
    static List<Item> allItems() throws Exception {
        List<Item> out = new ArrayList<>();
        for (java.lang.reflect.Field f : Items.class.getFields()) if (f.getType() == Item.class) out.add((Item) f.get(null));
        out.addAll(Arrays.asList(Fragments.ITEMS));
        return out;
    }

    static void helpChecks() throws Exception {
        System.out.println("13) help for the player: item descriptions, clues, the notebook's done marks, the parents' whispers");
        java.awt.image.BufferedImage pic = new java.awt.image.BufferedImage(game.ui.Screen.VIEW_W, game.ui.Screen.VIEW_H, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D gg = pic.createGraphics();
        boolean described = true; int tallest = 0;
        for (Item it : allItems()) { described &= it.desc != null && !it.desc.isBlank(); tallest = Math.max(tallest, game.ui.InventoryPanel.infoLines(gg, it).size()); }
        check(described && allItems().size() == 11 && tallest <= 5, "every item (" + allItems().size() + ") has a description, and its card is at most 5 lines (" + tallest + ")");
        Item radioPiece = Fragments.item(Fragments.RADIO, 1), mirrorPiece = Fragments.item(Fragments.MIRROR, 2);
        check(radioPiece.desc.contains("doors") && mirrorPiece.desc.contains("kitchen table") && radioPiece.clue != null && mirrorPiece.clue != null
              && radioPiece.name.equals(Fragments.label(1)) && Fragments.ITEMS[Fragments.VAULT].clue == null,
              "each fragment says which shadow fears it (the radio's: the doors; the mirror's: the kitchen table), keeps it under its number, and the vault's has no clue (the chase starts)");

        // a real game: the clue waits for the line on screen, shows in gold for longer, and stays in the room's notebook page
        World present = new World(); present.addRoom(new PresentLivingRoom()); present.start(PresentLivingRoom.ID);
        World past = new World();
        past.addRoom(new LivingRoom()); past.addRoom(new Bathroom()); past.addRoom(new Kitchen()); past.addRoom(new FathersOffice()); past.addRoom(new MCBedroom());
        past.start(LivingRoom.ID);
        game.engine.Session s = new game.engine.Session(present, past);
        java.lang.reflect.Field wf = game.engine.Session.class.getDeclaredField("world"); wf.setAccessible(true);
        java.lang.reflect.Field pf = game.engine.Session.class.getDeclaredField("prologue"); pf.setAccessible(true);
        java.lang.reflect.Field invF = game.engine.Session.class.getDeclaredField("inv"); invF.setAccessible(true);
        java.lang.reflect.Field toastF = game.engine.Session.class.getDeclaredField("toast"); toastF.setAccessible(true);
        java.lang.reflect.Field objF = game.engine.Session.class.getDeclaredField("objectives"); objF.setAccessible(true);
        java.lang.reflect.Method sayM = game.engine.Session.class.getDeclaredMethod("say", String.class); sayM.setAccessible(true);
        ((game.story.Prologue) pf.get(s)).skip(s.player());
        wf.set(s, past);
        game.ui.Input in = new game.ui.Input();
        for (int i = 0; i < 60 * 8; i++) s.update(0.016, in);                       // the banner has come and gone
        for (Door d : past.getRoom(LivingRoom.ID).getDoors()) d.unlock();            // the living room is done
        Inventory bag = (Inventory) invF.get(s);
        bag.add(Items.ID_CARD);                                                       // its clue points to the mirror, not solved yet
        sayM.invoke(s, Fragments.landed(2));
        s.update(0.016, in);
        boolean waited = Fragments.landed(2).equals(toastF.get(s));
        String clueLine = null;
        for (int i = 0; i < 60 * 4 && clueLine == null; i++) { s.update(0.016, in); String t = (String) toastF.get(s); if (t != null && t.startsWith("Clue: ")) clueLine = t; }
        String[] g = s.goal();
        check(waited && ("Clue: " + Items.ID_CARD.clue).equals(clueLine), "a new item's clue waits until the line on screen has been read, then shows (\"Memory fragment 2 of 4 is in your bag.\" is not wiped out)");
        check(g != null && ("Clue: " + Items.ID_CARD.clue).equals(g[1]), "the room keeps its clue: once it is done, the goal line points on with it instead of \"all done here\"");
        bag.add(Items.HAIR_TIE);                                                      // the same words as the ID's
        int again = 0; for (int i = 0; i < 60 * 9; i++) { s.update(0.016, in); String t = (String) toastF.get(s); if (t != null && t.startsWith("Clue: ") && t != clueLine) again++; }
        check(again == 0, "each clue is given once, and the same words are not repeated for another item (the hair tie's)");
        bag.add(Items.OFFICE_KEY);                                                    // the office is already open: its clue is old news
        for (int i = 0; i < 60 * 8; i++) s.update(0.016, in);
        String[] g3 = s.goal();
        Objectives book = (Objectives) objF.get(s);
        check(g3 != null && ("Living Room: " + game.engine.Session.DONE_HERE).equals(g3[1]) && book.clue(LivingRoom.ID) == null && Items.OFFICE_KEY.clue.equals(book.oldClue(LivingRoom.ID)),
              "a clue whose door is already open is never shown: the finished room says \"" + game.engine.Session.DONE_HERE + "\" and the notebook crosses it out");
        Objectives k2 = new Objectives();
        k2.clue(Kitchen.ID, "where we ate", Objectives.Fact.TABLE_FREE);
        String live = k2.clue(Kitchen.ID);
        k2.learn(java.util.EnumSet.of(Objectives.Fact.TABLE_FREE));
        check("where we ate".equals(live) && k2.clue(Kitchen.ID) == null && "where we ate".equals(k2.oldClue(Kitchen.ID)),
              "a clue counts until what it points to is done (the mirror's fragment: until the table is free), then it is crossed out");

        // the notebook draws a finished room with its clue and a half-done one, and the goal line wraps a clue to 2 lines at most
        game.ui.InventoryPanel panel = new game.ui.InventoryPanel((Objectives) objF.get(s));
        panel.setHere(LivingRoom.ID); panel.toggleNotes(); panel.renderNotes(gg);
        Rectangle a = game.ui.GoalLine.area(gg, "Memory fragments 1/4", "Clue: " + Fragments.ITEMS[0].clue + " " + Fragments.ITEMS[1].clue, true);
        check(a.height <= 48 && a.width <= 140, "the notebook draws a finished room; a long objective is cut to four lines of the side column (" + a.width + "x" + a.height + " px)");

        // the item card shows only while the mouse is over a slot (selecting an item alone shows none)
        Inventory cardBag = new Inventory();
        cardBag.add(Items.OFFICE_KEY);
        cardBag.select(0);
        game.ui.InventoryPanel cardPanel = new game.ui.InventoryPanel(new Objectives());
        game.ui.Input mouse = new game.ui.Input();
        java.awt.Point slot = game.ui.InventoryPanel.slotCenter(0);
        java.util.function.IntSupplier cardPixels = () -> {
            java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(game.ui.Screen.TOTAL_W, game.ui.Screen.VIEW_H, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D cg = im.createGraphics();
            cardPanel.render(cg, cardBag, mouse, true);
            cg.dispose();
            int n = 0;                                                        // painted pixels in the band left of the slot, below the name and the tags
            for (int y = slot.y - 6; y < slot.y + 30; y++) for (int x = game.ui.Screen.VIEW_W - 150; x < game.ui.Screen.VIEW_W - 50; x++) if ((im.getRGB(x, y) >>> 24) != 0) n++;
            return n;
        };
        mouse.mouse.mouseMoved(new java.awt.event.MouseEvent(new javax.swing.JPanel(), java.awt.event.MouseEvent.MOUSE_MOVED, 0, 0, 5, 5, 0, false));
        int away = cardPixels.getAsInt();
        mouse.mouse.mouseMoved(new java.awt.event.MouseEvent(new javax.swing.JPanel(), java.awt.event.MouseEvent.MOUSE_MOVED, 0, 0, slot.x, slot.y, 0, false));
        int over = cardPixels.getAsInt();
        check(away == 0 && over > 500, "an item's card shows only while the mouse is over its slot (selected, mouse away: " + away + " px; over it: " + over + " px)");

        // the boss: a parent whispers a hint when a phase starts, not again right after a hit, but after a hit once a while has passed
        World w = new World(); w.addRoom(new TangledRoom()); Room tangled = w.getRoom(TangledRoom.ID);
        String[] firstOf = new String[3];
        for (int ph = 0; ph < 3; ph++) {
            game.story.BossFight b = bossAt(ph, tangled);
            Player h = hideIn(b);
            for (int i = 0; i < 110; i++) b.update(0.016, h, tangled);
            firstOf[ph] = b.whisper();
        }
        check(firstOf[0] != null && firstOf[0].contains("dark") && firstOf[1] != null && firstOf[1].contains("footprints") && firstOf[2] != null && firstOf[2].contains("One piece"),
              "each phase starts with a parent's whisper about that phase (" + firstOf[0] + ")");
        game.story.BossFight b = bossAt(0, tangled);
        Player h = hideIn(b);
        for (int i = 0; i < 60 * 7; i++) b.update(0.016, h, tangled);                 // the first whisper (1.5 s) has come and gone
        boolean quiet = b.whisper() == null;
        int hearts = b.hearts();
        touchBoss(b, h, tangled);
        for (int i = 0; i < 60; i++) b.update(0.016, h, tangled);
        boolean cool = b.hearts() == hearts - 1 && b.whisper() == null;
        for (int i = 0; i < 60 * 3; i++) b.update(0.016, h, tangled);
        touchBoss(b, h, tangled);
        String second = null;
        for (int i = 0; i < 60 && second == null; i++) { b.update(0.016, h, tangled); second = b.whisper(); }
        check(quiet && cool && second != null && !second.equals(firstOf[0]),
              "a hit right after a whisper brings none (it cools down 8 s); a later hit brings the next line (" + second + ")");
        gg.dispose();
    }

    /** Puts him in the middle of the first dark patch (phase 1 cannot see him there; the other phases leave him alone a moment). */
    static Player hideIn(game.story.BossFight b) {
        int[] r = game.story.BossFight.darkPatches()[0];
        Player h = new Player(r[0] + r[2] / 2 - 4, r[1] + r[3] / 2 - 4);
        return h;
    }
    /** One tick standing on the boss's feet (a hit), then back where he was. */
    static void touchBoss(game.story.BossFight b, Player h, Room tangled) {
        int x = h.getX(), y = h.getY();
        h.moveTo(b.bossX() - 4, b.giveY() - 22);
        b.update(0.016, h, tangled);
        h.moveTo(x, y);
    }

    static void goalChecks() throws Exception {
        System.out.println("12) objectives move on, the goal line, and a hint when stuck");
        java.util.EnumSet<Objectives.Fact> used = java.util.EnumSet.noneOf(Objectives.Fact.class);
        boolean texts = true;
        for (Objectives.Objective o : Objectives.all()) {
            texts &= !o.steps().isEmpty();
            for (Objectives.Step s : o.steps()) texts &= s.text != null && !s.text.isBlank();
        }
        for (Objectives.Fact f : Objectives.Fact.values()) {
            Objectives one = new Objectives();
            one.learn(java.util.EnumSet.of(f));
            for (Objectives.Objective o : Objectives.all()) if (!one.done(o.id).isEmpty()) used.add(f);
        }
        check(texts && used.size() == Objectives.Fact.values().length, "every objective has steps with words, and every fact finishes at least one step");

        Objectives k = new Objectives();
        String kitchen = Kitchen.ID;
        String first = k.current(kitchen).text;
        boolean grew = k.learn(java.util.EnumSet.of(Objectives.Fact.HAS_GLASS));
        boolean again = k.learn(java.util.EnumSet.of(Objectives.Fact.HAS_GLASS));
        check(grew && !again && k.current(kitchen).text.equals(first) && k.done(kitchen).size() == 1,
              "a step done out of order is ticked, but the first step not done stays the current one (and learning it twice is no progress)");
        k.learn(java.util.EnumSet.of(Objectives.Fact.TABLE_FREE));
        String afterTable = k.current(kitchen).text;
        k.learn(java.util.EnumSet.noneOf(Objectives.Fact.class));                          // the glass was poured out: nothing is forgotten
        check("Fill it.".equals(afterTable) && "Fill it.".equals(k.current(kitchen).text) && k.done(kitchen).size() == 2,
              "the kitchen moves on: table, glass, then \"Fill it.\"; a fact that is no longer true keeps its step done");
        check(!k.hints(kitchen).isEmpty() && k.hints(kitchen).get(0).equals(Objectives.of(kitchen).steps().get(2).hints().get(0)),
              "the hints start with the current step's own, then the room's");
        k.learn(java.util.EnumSet.of(Objectives.Fact.GLASS_FULL, Objectives.Fact.WATER_SOLVED, Objectives.Fact.KEY_TAKEN));
        check(k.finished(kitchen) && k.current(kitchen) == null, "every kitchen step done: the room is finished");
        k.learn(java.util.EnumSet.allOf(Objectives.Fact.class));
        boolean allDone = true;
        for (String id : new String[]{LivingRoom.ID, Kitchen.ID, Bathroom.ID, MCBedroom.ID, FathersOffice.ID, MemoryRoom.ID}) allDone &= k.finished(id);
        check(allDone && !k.finished(PresentLivingRoom.ID), "every fact reached: every room of the Past and the hidden room are done (the Present's goal is its scene's)");

        // the goal line in a real game: the Past, the living room
        World present = new World(); present.addRoom(new PresentLivingRoom()); present.start(PresentLivingRoom.ID);
        World past = new World();
        past.addRoom(new LivingRoom()); past.addRoom(new Bathroom()); past.addRoom(new Kitchen()); past.addRoom(new FathersOffice()); past.addRoom(new MCBedroom());
        past.start(LivingRoom.ID);
        game.engine.Session s = new game.engine.Session(present, past);
        java.lang.reflect.Field wf = game.engine.Session.class.getDeclaredField("world"); wf.setAccessible(true);
        java.lang.reflect.Field pf = game.engine.Session.class.getDeclaredField("prologue"); pf.setAccessible(true);
        ((game.story.Prologue) pf.get(s)).skip(s.player());
        wf.set(s, past);
        game.ui.Input in = new game.ui.Input();
        s.update(0.016, in);
        boolean quietWhileBanner = s.goal() == null;
        for (int i = 0; i < 60 * 8; i++) s.update(0.016, in);
        String[] g0 = s.goal();
        check(quietWhileBanner && g0 != null && "Memory fragments 0/4".equals(g0[0])
              && ("Living Room: " + Objectives.of(LivingRoom.ID).steps().get(0).text).equals(g0[1]),
              "the Past: the goal line waits for the NEW OBJECTIVE banner, then shows the fragments (0/4) and the room's current step");
        for (Door d : past.getRoom(LivingRoom.ID).getDoors()) if (!d.getTargetRoomId().equals(FathersOffice.ID)) d.unlock();
        s.update(0.016, in);
        String[] g1 = s.goal();
        check(g1 != null && ("Living Room: " + Objectives.of(LivingRoom.ID).steps().get(1).text).equals(g1[1]), "the shadowed doors are free: the living room's step moves on to the locked door");
        boolean hintSeen = false; double t = 0;
        for (int i = 0; i < 60 * 95 && !hintSeen; i++) { s.update(0.016, in); t += 0.016; String[] g = s.goal(); hintSeen = s.hinting() && g != null && g[1].endsWith("(Q: notebook)"); }
        check(hintSeen && t >= game.engine.Session.STUCK_AFTER - 0.1, "no progress for " + (int) game.engine.Session.STUCK_AFTER + " s: the sub line shows a hint (after " + Math.round(t) + " s)");
        past.getRoom(LivingRoom.ID).doorTo(FathersOffice.ID).unlock();
        s.update(0.016, in);
        String[] g2 = s.goal();
        check(!s.hinting() && g2 != null && ("Living Room: " + game.engine.Session.DONE_HERE).equals(g2[1]), "progress ends the hint at once, and a finished room says so");

        // out of the way: the goal line never covers floor he can walk on; where his head can reach it, it steps aside
        java.awt.image.BufferedImage pic = new java.awt.image.BufferedImage(game.ui.Screen.VIEW_W, game.ui.Screen.VIEW_H, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D gg = pic.createGraphics();
        String longest = "Memory fragments 4/4", longSub = "";
        for (Objectives.Objective o : Objectives.all()) {
            for (Objectives.Step st : o.steps()) if ((o.room + ": " + st.text).length() > longSub.length()) longSub = o.room + ": " + st.text;
            for (String h : new Objectives().hints(o.id)) if ((h + "  (Q: notebook)").length() > longSub.length()) longSub = h + "  (Q: notebook)";
        }
        for (Item it : allItems()) if (it.clue != null && ("Clue: " + it.clue).length() > longSub.length()) longSub = "Clue: " + it.clue;   // a finished room shows its clue
        // the Past: a side column on the left (title + objective); the chase and the boss: only a title, on the right
        String fightTitle = "Give it back to the shadow";
        for (String ft : new String[]{"Find the new door in your room", "Gather the light shards 3/3", "Gather the torn clipping 4/4", "Give it back to the shadow", "Follow the slippers' prints"})
            if (game.ui.GoalLine.area(gg, ft, null, false).height >= game.ui.GoalLine.area(gg, fightTitle, null, false).height) fightTitle = ft;
        Rectangle band = game.ui.GoalLine.area(gg, longest, longSub, true), bandR = game.ui.GoalLine.area(gg, fightTitle, null, false);
        boolean fits = band.width <= 140 && band.height <= 48 && bandR.x >= game.ui.Screen.VIEW_W / 2, clearFloor = true;
        Room[] rooms = {new LivingRoom(), new Bathroom(), new Kitchen(), new FathersOffice(), new MCBedroom(), new MemoryRoom(), new TangledRoom()};
        for (Room r : rooms) {
            r.setup();
            int ox = (game.ui.Screen.VIEW_W - r.getWidth()) / 2, oy = (game.ui.Screen.VIEW_H - r.getHeight()) / 2;
            Door d0 = r.getDoors().isEmpty() ? null : r.getDoors().get(0);
            int fx = d0 == null ? game.story.BossFight.START_X : d0.getSpawnX(), fy = d0 == null ? game.story.BossFight.START_Y : d0.getSpawnY();
            for (int key : flood(r, fx, fy)) {
                Rectangle box = new Rectangle(key / 1000 + ox, key % 1000 + oy, 10, 10);
                boolean full = r.getWidth() >= game.ui.Screen.VIEW_W;   // a room the size of the view: the column reaches its floor, and steps aside (below)
                if ((!full && box.intersects(band)) || box.intersects(bandR)) { clearFloor = false; System.out.println("    covers floor in " + r.getId() + " at " + box); break; }
            }
        }
        check(fits && clearFloor, "the goal line is a narrow side column (" + band.width + "x" + band.height + " px at most) that covers no floor in the smaller rooms; the fights' title (right) covers none anywhere");
        game.ui.GoalLine line = new game.ui.GoalLine();
        Rectangle him = new Rectangle(band.x + 20, 0, 16, 32);
        for (int i = 0; i < 60; i++) { line.draw(gg, longest, longSub, false, null, true); line.tick(0.016); }
        double clear = line.shown();
        for (int i = 0; i < 60; i++) { line.draw(gg, longest, longSub, false, him, true); line.tick(0.016); }
        double over = line.shown();
        check(over < clear * 0.3, "standing under it, the goal line fades almost away (" + Math.round(clear * 100) + "% -> " + Math.round(over * 100) + "%)");
        gg.dispose();
    }
    /** The tags beside the tab: "In use" follows the selected item (and hides when it is scrolled out of view); "Notes updated" stays until the book is opened. */
    static void tagChecks() {
        System.out.println("10) tags beside the tab: In use, Notes updated");
        Inventory bag = new Inventory();
        game.ui.InUseTag inUse = new game.ui.InUseTag();
        check(inUse.text(bag) == null, "In use: nothing selected, no tag");
        for (int i = 0; i < 7; i++) bag.add(new Item("it" + i, "Thing " + i, "i_key"));
        bag.scrollBy(-Inventory.CAPACITY);                                                  // adding scrolled to the newest item: back to the top
        bag.select(2);
        check("In use".equals(inUse.text(bag)) && inUse.centerY(bag) == game.ui.InventoryPanel.slotCenter(2).y, "In use: sits level with the selected slot");
        bag.select(2);
        check(inUse.text(bag) == null, "In use: gone when the item is put away");
        bag.select(1); bag.scrollBy(2);
        check(inUse.text(bag) == null, "In use: hidden while the selected item is scrolled out of view");
        bag.scrollBy(-2);
        check(inUse.text(bag) != null, "In use: back when it scrolls into view");
        game.ui.NotesTag notes = new game.ui.NotesTag();
        check(notes.text(bag) == null, "Notes updated: not showing at first");
        notes.mark();
        check("Notes updated".equals(notes.text(bag)) && notes.centerY(bag) == game.ui.InventoryPanel.BOOK_CENTER_Y, "Notes updated: shows beside the notebook after an update");
        notes.clear();
        check(notes.text(bag) == null, "Notes updated: gone once the notebook has been opened");
        game.ui.Tag any = inUse;
        any = notes;                                                                        // polymorphism: both are drawn through the one Tag type
        check(any.text(bag) == null, "both kinds are used through Tag");
    }

    static void prologueChecks(World past) {
        System.out.println("5) the Present: the three childhood things, the collapse and the switch to the Past");
        Room room = new PresentLivingRoom(); room.setup();
        Rectangle start = new Rectangle(game.story.Prologue.START_X, game.story.Prologue.START_Y, 10, 10);
        check(!room.isBlocked(start), "the MC appears on free floor, inside the front door");
        check(room.getDoors().isEmpty(), "the Present living room has no doors that open");

        // flood fill from the start, like the player walks; remember where each spot is first offered
        Map<Hotspot, int[]> reachedAt = new HashMap<>();
        Deque<int[]> q = new ArrayDeque<>(); Set<Integer> seen = new HashSet<>();
        q.add(new int[]{start.x, start.y}); seen.add(start.x * 1000 + start.y);
        boolean leaves = false;
        while (!q.isEmpty()) {
            int[] p = q.poll(); Rectangle pb = new Rectangle(p[0], p[1], 10, 10);
            Hotspot h = room.hotspotNear(pb);
            if (h != null && !reachedAt.containsKey(h)) reachedAt.put(h, p);
            if (pb.x < 0 || pb.x > 310 || pb.y > 182) leaves = true;
            for (int[] d : new int[][]{{2,0},{-2,0},{0,2},{0,-2}}) {
                int nx = p[0] + d[0], ny = p[1] + d[1];
                if (seen.contains(nx * 1000 + ny) || room.isBlocked(new Rectangle(nx, ny, 10, 10))) continue;
                seen.add(nx * 1000 + ny); q.add(new int[]{nx, ny});
            }
        }
        check(!leaves, "the player cannot leave the room");
        for (Hotspot h : room.getHotspots()) check(reachedAt.containsKey(h), "spot reachable: " + h.getId() + " (" + h.getLabel() + ")");
        for (Hotspot h : room.getHotspots()) {
            int[] at = reachedAt.get(h);
            if (at == null || !h.getId().startsWith("memory_")) continue;
            check(!room.findPath(at[0], at[1], game.story.Prologue.FALL_X, game.story.Prologue.FALL_Y).isEmpty(),
                  "from " + h.getLabel() + " there is a way to the clock");
        }
        check(!past.getRoom(LivingRoom.ID).isBlocked(new Rectangle(game.story.Prologue.FALL_X, game.story.Prologue.FALL_Y, 10, 10)),
              "the spot where he collapses is free floor in the Past living room too");

        // play it: look at the three things, then let the scene run
        game.story.Prologue pr = new game.story.Prologue();
        Inventory inv = new Inventory();
        Player pl = new Player(start.x, start.y);
        check(pr.use("locked_door", inv) != null && pr.use("entrance", inv) != null && pr.remembered() == 0, "locked doors and the front door only say something");
        double maxDark = 0; int switches = 0;
        for (int k = 0; k < game.story.Prologue.THINGS.length; k++) {
            check(pr.use(game.story.Prologue.THINGS[k].id, inv) != null && pr.remembered() == k + 1, "looking at " + game.story.Prologue.THINGS[k].label);
            check(!pr.available(game.story.Prologue.THINGS[k].id) && pr.use(game.story.Prologue.THINGS[k].id, inv) == null, "it is not offered again");
            if (k < 2) {
                double before = pr.darkness();
                for (int i = 0; i < 400; i++) pr.update(0.016, pl, room);
                check(pr.darkness() > before && !pr.playing(), "the screen is darker after it (" + pr.darkness() + "/255), still free to walk");
            }
        }
        check(inv.notes().size() == 3, "three notes in the notebook");
        boolean sawPlaying = false, blackAtSwitch = false;
        Room now = room;
        for (int i = 0; i < 60 * 60 && !pr.finished(); i++) {
            pr.update(0.016, pl, now);
            if (pr.playing()) sawPlaying = true;
            maxDark = Math.max(maxDark, pr.darkness());
            if (pr.takeGoToPast()) { switches++; blackAtSwitch = pr.darkness() == 255; now = past.getRoom(LivingRoom.ID); }
        }
        check(sawPlaying, "after the third thing the scene takes the controls");
        check(maxDark == 255 && switches == 1 && blackAtSwitch, "the screen goes fully black and the world switches once, while black");
        check(pr.finished() && pr.darkness() == 0 && !pr.inPresent(), "the Past lights up again and the scene ends");
        check(Math.abs(pl.getX() - game.story.Prologue.FALL_X) <= 1 && Math.abs(pl.getY() - game.story.Prologue.FALL_Y) <= 1,
              "he stands up where he fell (" + pl.getX() + "," + pl.getY() + ")");
    }
}
