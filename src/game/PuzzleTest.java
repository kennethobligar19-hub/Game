package game;

import game.puzzle.*;
import game.puzzle.dots.*;
import game.puzzle.radio.Radio;

import java.awt.Rectangle;
import java.util.*;

/**
 * No window needed. Checks that every puzzle spot can be reached, and plays the whole chain through the rules.
 * Run: java -Djava.awt.headless=true -cp out game.PuzzleTest
 */
public class PuzzleTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "  ok   " : "  FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] args) {
        World world = new World();
        world.addRoom(new LivingRoom()); world.addRoom(new Bathroom()); world.addRoom(new Kitchen());
        world.addRoom(new FathersOffice()); world.addRoom(new MCBedroom());
        world.start(LivingRoom.ID);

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

        System.out.println("1b) with a fresh game, every normal spot is offered by the same filter Session uses; the mirror's items are not");
        Interactions fresh = new Interactions(new Inventory(), new WaterPuzzle());
        for (String id : world.roomIds()) for (Hotspot h : world.getRoom(id).getHotspots())
            check(fresh.available(h.getId()) == !h.isPickup(), id + ": " + h.getId() + (h.isPickup() ? " hidden until the mirror" : " usable from the start"));

        System.out.println("2) the locked office door is a wall until the key is used");
        Room living = world.getRoom(LivingRoom.ID);
        Door office = living.doorTo(FathersOffice.ID);
        check(office.isLocked(), "office door starts locked");
        check(living.isBlocked(office.getBounds()), "locked door blocks walking");

        System.out.println("3) the whole chain through the rules (select first, then E; nothing automatic)");
        Inventory inv = new Inventory();
        WaterPuzzle water = new WaterPuzzle(); SafePuzzle safe = new SafePuzzle(); PegPuzzle pegs = new PegPuzzle(); Radio radio = new Radio(); MirrorPuzzle mirror = new MirrorPuzzle();
        Interactions r = new Interactions(inv, water, safe, pegs, radio, mirror);

        r.use("dishes", null);                         check(inv.has("cup") && inv.selected() == null, "drawer gives the glass, not selected");
        r.use("sink", null);                           check(inv.has("cup") && !inv.has("cup_water"), "sink with nothing selected does not fill it");
        r.use("sink", Items.CUP);                      check(inv.has("cup_water"), "selected glass at the sink becomes a glass of water");
        r.use("vessels", null);                        check(!water.started(), "vessels with nothing selected do not start it");
        Interactions.Result res = r.use("vessels", Items.CUP_WATER);
        check(water.started() && res.openPuzzle && !inv.has("cup_water"), "glass of water poured in: puzzle starts, glass used up");
        // solve by BFS over pours
        check(WaterPuzzle.solvable() && WaterPuzzle.deadEnds() == 0, "water puzzle solvable, no dead ends");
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

        // the bathroom mirror: its items only exist after the mirror has been used, and each one lies in a different room
        check(!r.available("hairtie_spot") && !r.available("id_spot") && !r.available("shoes_spot"), "before the mirror is used, none of the three items is out in the house");
        r.use("hairtie_spot", null); r.use("id_spot", null); r.use("shoes_spot", null);
        check(!inv.has("hairtie") && !inv.has("idcard") && !inv.has("shoes"), "E on an item's spot before the mirror gives nothing");
        for (String id : world.roomIds()) for (Hotspot h : world.getRoom(id).getHotspots()) check(!h.isPickup() || !r.available(h.getId()), id + ": pickup " + h.getId() + " is not offered yet");
        check(!world.getRoom(Bathroom.ID).getHotspots().stream().anyMatch(Hotspot::isPickup), "the bathroom itself holds none of the items");
        Set<String> rooms = new HashSet<>(); int pickups = 0;
        for (String id : world.roomIds()) for (Hotspot h : world.getRoom(id).getHotspots()) if (h.isPickup()) { pickups++; rooms.add(id); }
        check(pickups == 3 && rooms.size() == 3, "three items, in three different rooms " + rooms);
        res = r.use("mirror", null);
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
        check(inv.notes().stream().filter(n -> n.startsWith("Memory")).count() == 3, "three memory fragments in the notes");

        System.out.println("4) memory fragments are numbered by how many the player already has, not by the puzzle");
        Fragments fr = new Fragments();
        check(fr.nextNumber() == 1 && fr.nextNumber() == 2 && fr.nextNumber() == 3 && fr.delivered() == 3, "numbers go 1, 2, 3 in the order they are given");
        check(Fragments.label(2).equals("Memory fragment 2 of 4") && Fragments.item(2, 1).name.equals("Memory fragment 1 of 4") && Fragments.item(2, 1).id.equals("frag3"),
              "the radio-or-vault piece received first is called fragment 1 of 4, and keeps its own piece of glass");
        check(Fragments.note(1, 1).startsWith("Memory fragment 1 of 4") && Fragments.landed(1).contains("3 more to find"), "the note and the notification use that number");

        prologueChecks(world);
        endgameChecks();

        System.out.println(fails == 0 ? "ALL OK" : fails + " PROBLEM(S)");
        if (fails > 0) System.exit(1);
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
        w.getRoom(LivingRoom.ID).doorTo(FathersOffice.ID).unlock();
        return w;
    }

    /** The shadow chase, the hidden room with the photo frame, and the boss. */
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
        check(c.running() && c.round() == 1 && w.getCurrent() == hub && p.getX() == game.story.Chase.START_X, "caught: the whole chase starts over (round 1, Living Room)");
        c.travel(hub.doorTo(Kitchen.ID), p, w);
        check(w.getCurrent().getId().equals(Kitchen.ID) && c.round() == 1, "a wrong door leads into its room");
        c.travel(w.getCurrent().doorTo(LivingRoom.ID), p, w);
        check(w.getCurrent() == hub, "leaving it, he comes out of a Living Room door");
        c.travel(hub.doorTo(game.story.Chase.GLOW[0]), p, w);
        c.travel(hub.doorTo(game.story.Chase.GLOW[1]), p, w);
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
        for (int i = 0; i < 400; i++) b.update(0.016, hero, tangled);
        check(b.won() && b.ended(), "after the third memory it dissolves, and the end follows");

        game.story.BossFight lose = new game.story.BossFight();
        Player still = new Player(sx, sy);
        lose.start(still);
        int lowest = 3; boolean reset = false;
        for (int i = 0; i < 60 * 90 && !reset; i++) {
            lose.update(0.016, still, tangled);
            lowest = Math.min(lowest, lose.hearts());
            if (lowest == 0 && lose.hearts() == 3 && lose.phase() == 0) reset = true;
        }
        check(reset, "standing still he is hit until no hearts are left, then the whole fight starts over");
    }

    /** The Present living room and the prologue that leads into the Past. */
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
