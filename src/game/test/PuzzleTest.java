package game.test;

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
import game.world.Door;
import game.world.Hotspot;
import game.world.Room;
import game.world.World;
import java.awt.Rectangle;
import java.util.*;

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

    static void endgameChecks() {
        System.out.println("6) the shadow chase");
        World w = endgameWorld();
        Room hub = w.getRoom(LivingRoom.ID);
        check(!hub.isBlocked(new Rectangle(game.story.Chase.START_X, game.story.Chase.START_Y, 10, 10))
              && !hub.isBlocked(new Rectangle(game.story.Chase.SHADOW_X, game.story.Chase.SHADOW_Y, 10, 10)), "the chase start and the shadow's place are free floor");
        int[][] arrive = {
            {game.story.Chase.START_X, game.story.Chase.START_Y},
            {hub.doorTo(game.story.Chase.COME_OUT[0]).getSpawnX(), hub.doorTo(game.story.Chase.COME_OUT[0]).getSpawnY()},
            {hub.doorTo(game.story.Chase.COME_OUT[1]).getSpawnX(), hub.doorTo(game.story.Chase.COME_OUT[1]).getSpawnY()},
        };
        for (int r = 0; r < 3; r++) {
            hub.clearTempSolids();
            for (int[] d : game.story.Chase.DROPS[r]) hub.addTempSolid(game.story.Chase.foot(d));
            Rectangle glow = hub.doorTo(game.story.Chase.GLOW[r]).getBounds();
            check(reaches(hub, arrive[r][0], arrive[r][1], glow), "round " + (r + 1) + ": with the furniture fallen, the glowing door can be reached from where he comes in");
            boolean all = true;
            for (Door d : hub.getDoors()) all &= reaches(hub, d.getSpawnX(), d.getSpawnY(), glow);
            check(all, "round " + (r + 1) + ": ... and from every door he can be shuffled out of");
        }
        hub.clearTempSolids();
        Room bedroom = w.getRoom(MCBedroom.ID);
        Door bedIn = bedroom.doorTo(LivingRoom.ID);
        check(reaches(bedroom, bedIn.getSpawnX(), bedIn.getSpawnY(), new Rectangle(game.story.Chase.ESCAPE_X, game.story.Chase.ESCAPE_Y, 8, 32)),
              "in the bedroom, the door that was never there can be reached");

        // the shadow is slower than the player
        Shadow sh = new Shadow(); sh.place(30, 64);
        Player far = new Player(290, 64);
        for (int i = 0; i < 120; i++) sh.chase(far, hub);
        int moved = Math.abs(sh.getX() - 30) + Math.abs(sh.getY() - 64);
        check(moved > 100 && moved < 240, "the shadow moves about 1.5 px a tick (" + moved + " px in 120 ticks; the player does 240)");

        // play it: intro, then caught, then the three rounds
        game.story.Chase c = new game.story.Chase();
        Player p = new Player(60, 60);
        w.enterAt(MCBedroom.ID, p, 60, 100);
        c.start();
        boolean ran = false;
        for (int i = 0; i < 600 && !ran; i++) { c.update(0.016, p, w); ran = c.running(); }
        check(ran && w.getCurrent() == hub && p.getX() == game.story.Chase.START_X, "after the intro he is in the Living Room, running");
        p.moveTo(200, 70);                                      // go on in the round a bit, then stand still and get caught
        c.travel(hub.doorTo(game.story.Chase.GLOW[0]), p, w);
        check(c.round() == 2 && w.getCurrent() == hub, "the glowing door of round 1 brings him back into the Living Room (round 2)");
        boolean caught = false;
        for (int i = 0; i < 60 * 30 && !caught; i++) { c.update(0.016, p, w); caught = !c.running(); }
        check(caught, "standing still, the shadow catches him");
        for (int i = 0; i < 300 && !c.running(); i++) c.update(0.016, p, w);
        Door in2 = hub.doorTo(game.story.Chase.COME_OUT[0]);
        check(c.running() && c.round() == 2 && w.getCurrent() == hub && p.getX() == in2.getSpawnX() && p.getY() == in2.getSpawnY(),
              "caught in round 2: only that round starts over, where he came in (not the whole chase)");
        Room kitchenRoom = w.getRoom(Kitchen.ID), officeRoom = w.getRoom(FathersOffice.ID);
        Door toBed = kitchenRoom.doorTo(MCBedroom.ID), toKitchen = officeRoom.doorTo(Kitchen.ID);
        check(toBed != null && toKitchen != null, "from round 2 the kitchen and the office have an extra door each");
        Door kIn = kitchenRoom.doorTo(LivingRoom.ID), oIn = officeRoom.doorTo(LivingRoom.ID);
        check(reaches(kitchenRoom, kIn.getSpawnX(), kIn.getSpawnY(), toBed.getBounds()) && reaches(officeRoom, oIn.getSpawnX(), oIn.getSpawnY(), toKitchen.getBounds()),
              "both extra doors can be reached from where he comes in");
        check(!bedroom.isBlocked(new Rectangle(toBed.getSpawnX(), toBed.getSpawnY(), 10, 10)) && !kitchenRoom.isBlocked(new Rectangle(toKitchen.getSpawnX(), toKitchen.getSpawnY(), 10, 10)),
              "and they land him on free floor");
        c.travel(hub.doorTo(Kitchen.ID), p, w);
        check(w.getCurrent().getId().equals(Kitchen.ID) && c.round() == 2, "a wrong door leads into its room");
        c.travel(toBed, p, w);
        check(w.getCurrent() == bedroom && c.round() == 2, "the extra door of the kitchen leads to the bedroom");
        c.travel(w.getCurrent().doorTo(LivingRoom.ID), p, w);
        check(w.getCurrent() == hub, "leaving it, he comes out of a Living Room door");
        c.travel(hub.doorTo(game.story.Chase.GLOW[1]), p, w);
        check(c.round() == 3 && w.getCurrent() == hub, "the glowing door of round 2 brings him back (round 3)");
        java.awt.image.BufferedImage lit = new java.awt.image.BufferedImage(320, 192, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D lg = lit.createGraphics();
        for (int i = 0; i < 300 && !c.running(); i++) c.update(0.016, p, w);
        c.drawLantern(lg, hub, p); lg.dispose();
        int farX = p.getX() < 160 ? 280 : 40;
        check((lit.getRGB(p.getX() + 5, p.getY() + 5) >>> 24) == 0 && (lit.getRGB(farX, 180) >>> 24) > 150, "the chase: it is light around him and dark far away");
        for (int i = 0; i < 60 * 30 && c.running(); i++) c.update(0.016, p, w);
        for (int i = 0; i < 300 && !c.running(); i++) c.update(0.016, p, w);
        check(c.running() && c.round() == 3, "caught in round 3: round 3 again");
        Shadow slow = new Shadow(), quick = new Shadow(); slow.place(30, 64); quick.place(30, 64); quick.setPace(7);
        for (int i = 0; i < 120; i++) { slow.chase(far, hub); quick.chase(far, hub); }
        check(Math.abs(quick.getX() - 30) + Math.abs(quick.getY() - 64) > Math.abs(slow.getX() - 30) + Math.abs(slow.getY() - 64), "a higher pace makes the shadow faster");
        c.travel(hub.doorTo(game.story.Chase.GLOW[2]), p, w);
        Door escape = null;
        for (Door d : bedroom.getDoors()) if (d.isOneWay()) escape = d;
        check(c.round() == 4 && w.getCurrent() == bedroom && escape != null, "round 3's door leads to the bedroom, where a new door has appeared");
        c.travel(escape, p, w);
        check(c.finished() && c.takeEnteredHidden() && w.getCurrent().getId().equals(MemoryRoom.ID), "through it: the hidden room, and the chase is over");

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

        System.out.println("8) the boss");
        Room tangled = w.getRoom(TangledRoom.ID);
        int sx = game.story.BossFight.START_X, sy = game.story.BossFight.START_Y;
        check(!tangled.isBlocked(new Rectangle(sx, sy, 10, 10)), "he lands on free floor");
        for (int k = 0; k < 3; k++) {
            int[] s = game.story.BossFight.SPOTS[k];
            check(reachesNear(tangled, sx, sy, s[0] + 6, s[1] + 6, 16), "memory " + (k + 1) + " can be reached");
        }
        boolean giveOk = true;
        for (int bx = 90; bx <= 230; bx += 20) giveOk &= reachesNear(tangled, sx, sy, bx, 114, 18);
        check(giveOk, "the spot in front of the boss can be reached wherever it drifts");

        game.story.BossFight b = new game.story.BossFight();
        Player hero = new Player(sx, sy);
        b.start(hero);
        for (int i = 0; i < 400 && b.playing(); i++) b.update(0.016, hero, tangled);
        for (int k = 0; k < 3; k++) {
            int[] s = game.story.BossFight.SPOTS[k];
            hero.moveTo(s[0] + 1, s[1] + 1);
            b.use(hero);
            boolean got = b.carrying();
            hero.moveTo(b.giveX() - 5, b.giveY() - 5);
            String line = b.use(hero);
            check(got && line != null && b.phase() == k + 1, "memory " + (k + 1) + " picked up and given back");
            for (int i = 0; i < 200 && k < 2; i++) b.update(0.016, hero, tangled);   // it reels for a moment
        }
        for (int i = 0; i < 200; i++) b.update(0.016, hero, tangled);
        check(b.won() && !b.ended(), "after the third memory it is beaten, and is still shrinking into his shadow a few seconds later");
        for (int i = 0; i < 600; i++) b.update(0.016, hero, tangled);
        check(b.won() && b.ended(), "then it rests as his shadow, and the end follows");

        game.story.BossFight lose = new game.story.BossFight();
        Player still = new Player(sx, sy);
        lose.start(still);
        int lowest = 3; boolean reset = false;
        for (int i = 0; i < 60 * 90 && !reset; i++) {
            lose.update(0.016, still, tangled);
            lowest = Math.min(lowest, lose.hearts());
            if (lowest == 0 && lose.hearts() == 3 && lose.phase() == 0) reset = true;
        }
        check(reset, "standing still he is hit until no hearts are left, then the fight starts over");
        bossFeelChecks(tangled, sx, sy);
    }

    /** The boss: a lost phase starts again with the memories kept, carrying slows him, and every attack draws and runs without trouble. */
    static void bossFeelChecks(Room tangled, int sx, int sy) {
        game.story.BossFight b = new game.story.BossFight();
        Player h = new Player(sx, sy);
        java.awt.image.BufferedImage pic = new java.awt.image.BufferedImage(320, 192, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = pic.createGraphics();
        b.start(h);
        for (int i = 0; i < 400 && b.playing(); i++) b.update(0.016, h, tangled);
        int[] s0 = game.story.BossFight.SPOTS[0];
        h.moveTo(s0[0] + 1, s0[1] + 1); b.use(h);
        int steps = 0; for (int i = 0; i < 100; i++) if (b.mayStep()) steps++;
        check(b.carrying() && steps == 75, "carrying a memory: he rests one tick in four (" + steps + " steps of 100)");
        h.moveTo(b.giveX() - 5, b.giveY() - 5); b.use(h);
        for (int i = 0; i < 200; i++) b.update(0.016, h, tangled);
        int[] s1 = game.story.BossFight.SPOTS[1];
        h.moveTo(s1[0] + 1, s1[1] + 1); b.use(h);
        h.moveTo(b.giveX() - 5, b.giveY() - 5); b.use(h);
        for (int i = 0; i < 200; i++) b.update(0.016, h, tangled);
        check(b.phase() == 2 && !b.carrying(), "two memories are back (phase 3 of 3)");
        h.moveTo(sx, sy);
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
        // phase 1 (the camera flash) and phase 2 (the knocks) run and draw for 40 s each
        for (int ph = 0; ph < 2; ph++) {
            game.story.BossFight q = new game.story.BossFight();
            Player hq = new Player(sx, sy);
            q.start(hq);
            for (int i = 0; i < 400 && q.playing(); i++) q.update(0.016, hq, tangled);
            for (int k = 0; k < ph; k++) {
                int[] sp = game.story.BossFight.SPOTS[k];
                hq.moveTo(sp[0] + 1, sp[1] + 1); q.use(hq);
                hq.moveTo(q.giveX() - 5, q.giveY() - 5); q.use(hq);
                for (int i = 0; i < 200; i++) q.update(0.016, hq, tangled);
            }
            hq.moveTo(sx, sy);
            int maxFlash = 0, lowest = 3;
            for (int i = 0; i < 60 * 40; i++) {
                q.update(0.016, hq, tangled);
                q.draw(g, hq.getBounds().y + 10, false, hq); q.draw(g, hq.getBounds().y + 10, true, hq);
                maxFlash = Math.max(maxFlash, q.flash()); lowest = Math.min(lowest, q.hearts());
            }
            check(q.phase() == ph && lowest < 3 && maxFlash > 0, "phase " + (ph + 1) + ": its attacks run for 40 s, hit him, and the phase is kept");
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
            check(first != null && !first.title.isBlank() && !first.questions().isEmpty() && first.questions().stream().noneMatch(String::isBlank), id + ": it has a title and at least one hint (statement or question)");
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
