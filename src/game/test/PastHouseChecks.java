package game.test;

import game.ui.Input;
import game.entity.Remnant;
import game.puzzle.*;
import game.puzzle.dots.*;
import game.puzzle.radio.Radio;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.rooms.PresentLivingRoom;
import game.world.Door;
import game.world.Hotspot;
import game.world.Room;
import game.world.World;
import game.engine.Session;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import static game.test.PuzzleTest.*;
import static game.test.EndgameChecks.*;
import static game.test.NightChecks.*;

/** The Past house: reachable spots, doors, shadows, remnants, the puzzle chain, the fragments. Run through game.test.PuzzleTest. */
@SuppressWarnings("unchecked")
final class PastHouseChecks {
    private PastHouseChecks() { }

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
        List<int[]> pours = WaterPuzzle.solution();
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

    /* The shortest list of pours (from, to) that leaves 8 in the pitcher, found by BFS over the states. */
    /** The bathroom mirror: its items only exist after the mirror has been used, and each one lies in a different room. */
    static void mirrorChecks(World world, Interactions r, Inventory inv, MirrorPuzzle mirror) {
        check(!r.available("hairtie_spot") && !r.available("id_spot") && !r.available("shoes_spot"), "before the mirror is used, none of the three items is out in the house");
        r.use("hairtie_spot", null); r.use("id_spot", null); r.use("shoes_spot", null);
        check(!inv.has("hairtie") && !inv.has("idcard") && !inv.has("shoes"), "E on an item's spot before the mirror gives nothing");
        for (String id : world.roomIds()) for (Hotspot h : world.getRoom(id).getHotspots()) check(!h.isPickup() || !r.available(h.getId()), id + ": pickup " + h.getId() + " is not offered yet");
        check(!anyPickup(world.getRoom(Bathroom.ID)), "the bathroom itself holds none of the items");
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
        Session s = new Session(present, past);
        game.ui.Input in = new game.ui.Input();
        skipOpening(s, in);                                                            // the opening lines are a scene: E through them
        Method way = mth(Session.class, "fragmentOnTheWay");
        fragQueue(s).add(Fragments.RADIO);                         // a puzzle has just been solved
        in.keyPressed(key(true, KeyEvent.VK_LEFT));   // the left key is held
        Field f = fld(Session.class, "inv"); Inventory bag = (Inventory) f.get(s);
        int x = s.player().getX(), y = s.player().getY(), ticks = 0;
        boolean still = true, was = (boolean) way.invoke(s);
        while ((boolean) way.invoke(s) && ticks++ < 2000) { s.update(0.016, in); if (!(boolean) way.invoke(s)) break; still &= s.player().getX() == x && s.player().getY() == y; }   // (the tick the flash ends is already free)
        check(was && ticks > 10 && still, "he stays put while the fragment waits and flies (" + ticks + " ticks)");
        check(!(boolean) way.invoke(s) && bag.has(Fragments.ITEMS[Fragments.RADIO].id), "the lock ends once the animation is over, and the fragment is in the bag");
        for (int i = 0; i < 10; i++) s.update(0.016, in);
        check(s.player().getX() != x || s.player().getY() != y, "after that he can walk again");
    }

}
