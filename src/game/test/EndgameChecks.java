package game.test;

import game.story.boss.BossFight;
import game.story.scenes.ThatNight;
import game.ui.hud.GoalLine;
import game.story.Script;
import game.Sound;
import game.entity.Player;
import game.entity.Shadow;
import game.puzzle.*;
import game.puzzle.dots.*;
import game.puzzle.radio.Radio;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.rooms.EmptyLivingRoom;
import game.rooms.TangledRoom;
import game.story.Chase;
import game.world.Door;
import game.world.Hotspot;
import game.world.Room;
import game.world.World;
import java.awt.Rectangle;
import java.util.*;
import static game.test.PuzzleTest.*;

/** The chase, the emptied living room and the boss fight. Run through game.test.PuzzleTest. */
@SuppressWarnings("unchecked")
final class EndgameChecks {
    private EndgameChecks() { }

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
        w.addRoom(new MCBedroom()); w.addRoom(new EmptyLivingRoom()); w.addRoom(new TangledRoom());
        w.start(LivingRoom.ID);
        for (Door d : w.getRoom(LivingRoom.ID).getDoors()) d.unlock();      // the office and the two shadowed doors: the chase comes after all three puzzles
        return w;
    }

    /* The shadow chase, that night's knock, the emptied living room with the photo frame, and the boss. */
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
    static void keepAway(Chase c, Player p, World w, double secs) { keepAway(c, p, w, secs, false, NEVER); }
    /** When keepAway stops early. */
    static final int NEVER = 0, WHEN_WINDED = 1, WHEN_RESTED = 2;

    static boolean stopped(Chase c, int stop) {
        if (stop == WHEN_WINDED) return c.winded();
        if (stop == WHEN_RESTED) return !c.winded();
        return false;
    }


    /** The same, with Shift held or not (he is always trying to move then), stopping early (NEVER, WHEN_WINDED or WHEN_RESTED). */
    static void keepAway(Chase c, Player p, World w, double secs, boolean sprint, int stop) {
        for (int tick = 0; tick * 0.016 < secs && !stopped(c, stop); tick++) {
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
        Shadow fast = new Shadow(); fast.place(30, 64); fast.setSpeed(1.925);
        for (int i = 0; i < 100; i++) fast.chase(far, hub);
        moved = Math.abs(fast.getX() - 30);
        check(moved > 100 * Player.SPEED && moved < 100 * Player.SPRINT, "round 1's shadow (1.925 px a tick) outruns a walk and loses to a sprint (" + moved + " px in 100 ticks)");
        Player walker = new Player(100, 64);
        Shadow chaser = new Shadow(); chaser.place(60, 64); chaser.setSpeed(2.1);
        for (int i = 0; i < 80; i++) { walker.step(1, 0, hub); chaser.chase(walker, hub); }
        check(walker.getX() - chaser.getX() < 25, "... and it closes in on him while he walks away (" + (walker.getX() - chaser.getX()) + " px behind after 80 ticks, from 40)");
        Player straight = new Player(100, 64), slant = new Player(100, 64);
        Room bare = new LivingRoom();                                     // a fresh room: no chase doors or fallen furniture in the way
        for (int i = 0; i < 40; i++) { straight.step(1, 0, bare); slant.step(1, 1, bare); }
        double run = straight.getX() - 100, slantRun = Math.hypot(slant.getX() - 100, slant.getY() - 64);
        check(run < 40 * 2 && Math.abs(run - slantRun) <= 2, "he walks a little slower than 2 px a tick (1.75), and as fast along a diagonal as straight on (" + run + " vs " + Math.round(slantRun) + " px in 40 ticks)");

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
        keepAway(c, p, w, 0.5, true, NEVER);
        check(c.sprinting() && c.playerSpeed() == Player.SPRINT && c.stamina() < 1, "Shift: he sprints, and it costs stamina");
        keepAway(c, p, w, 5, true, WHEN_WINDED);
        check(c.winded() && !c.sprinting() && c.playerSpeed() == Player.SPEED, "out of stamina: he is winded and can only walk, even with Shift held");
        keepAway(c, p, w, 0.5, true, NEVER);
        check(c.winded() && !c.sprinting(), "... until enough of it is back");
        keepAway(c, p, w, 5, false, WHEN_RESTED);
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
        check(c.finished() && c.takeEscaped() && !c.active(), "through it: the chase is over");
        boolean extrasGone = true;
        for (String id : Chase.ROOMS) extrasGone &= w.getRoom(id).getDoors().size() == (id.equals(LivingRoom.ID) ? 4 : 1);
        check(extrasGone, "the extra doors are gone again");

        System.out.println("7) that night: the knock; the emptied living room, the 4th fragment and the photo frame");
        game.story.scenes.ThatNight night = new game.story.scenes.ThatNight();
        Sound.clearLog();
        night.playKnock(w, p);
        boolean watching = w.getCurrent() == hub && p.getX() == game.story.scenes.ThatNight.AWAY_X, frozen = true, toEmpty = false;
        java.util.List<String> said = new ArrayList<>();
        for (int i = 0; i < 60 * 40 && !toEmpty; i++) {
            night.update(1 / 60.0, p, w.getCurrent(), true);
            java.util.List<game.story.Script.Line> l = night.takeLines();
            if (l != null) for (game.story.Script.Line x : l) said.add(x.id());
            toEmpty = night.takeGoToEmpty();
            frozen &= p.getX() == game.story.scenes.ThatNight.AWAY_X && night.playing() && (night.hidesPlayer() || toEmpty);   // (black by then)
        }
        java.util.List<String> heard = Sound.recent();
        int knock = heard.indexOf("front_knock"), open = heard.indexOf("door_open"), shot = heard.indexOf("gunshot");
        check(watching && frozen && toEmpty && knock >= 0 && knock < open && open < shot && said.equals(java.util.List.of("KNOCK_1", "KNOCK_PAPA")),
              "after the chase, that night (the MC unseen): a knock, Papa opens the door, a shot (" + said + ")");
        w.enterAt(EmptyLivingRoom.ID, p, EmptyLivingRoom.ARRIVE_X, EmptyLivingRoom.ARRIVE_Y);
        for (int i = 0; i < 60 * 5 && night.active(); i++) { night.update(1 / 60.0, p, w.getCurrent(), true); java.util.List<game.story.Script.Line> l = night.takeLines(); if (l != null) said.add(l.get(0).id()); }
        check(!night.active() && !night.hidesPlayer() && said.contains("ROOM_EMPTY") && night.darkness() == 0, "then the MC comes to in the emptied living room, seen again");
        EmptyLivingRoom hidden = (EmptyLivingRoom) w.getRoom(EmptyLivingRoom.ID);
        check(hidden.getDoors().isEmpty(), "every door is shut: there is no way out yet");
        boolean shut = true;
        for (int[] d : new int[][]{{0, 48}, {0, 112}, {312, 48}, {312, 112}}) shut &= hidden.isBlocked(new Rectangle(d[0], d[1] + 11, 10, 10));
        check(shut && hidden.isBlocked(new Rectangle(155, 183, 10, 10)), "the four doorways and the front door are walls");
        Set<Integer> inside = flood(hidden, EmptyLivingRoom.ARRIVE_X, EmptyLivingRoom.ARRIVE_Y);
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
        hidden.openFrontDoor(game.story.boss.BossFight.START_X, game.story.boss.BossFight.START_Y);
        check(hidden.frontDoorOpen() && hidden.getDoors().size() == 1 && reaches(hidden, EmptyLivingRoom.ARRIVE_X, EmptyLivingRoom.ARRIVE_Y, hidden.getDoors().get(0).getBounds()),
              "then the front door opens, and the MC can walk to it");
        w.travel(hidden.getDoors().get(0), p);
        check(w.getCurrent().getId().equals(TangledRoom.ID) && p.getX() == game.story.boss.BossFight.START_X, "it is a one-way door into the boss room");

        System.out.println("8) the boss: three phases, each its own");
        Room tangled = w.getRoom(TangledRoom.ID);
        int sx = game.story.boss.BossFight.START_X, sy = game.story.boss.BossFight.START_Y;
        check(!tangled.isBlocked(new Rectangle(sx, sy, 10, 10)), "he lands on free floor");
        for (int k = 0; k < game.story.boss.BossFight.SPOTS.length; k++) {
            int[] s = game.story.boss.BossFight.SPOTS[k];
            check(reachesNear(tangled, sx, sy, s[0] + 6, s[1] + 6, 16), "memory " + (k + 1) + " can be reached");
        }
        boolean giveOk = true;
        for (int bx = 90; bx <= 230; bx += 20) giveOk &= reachesNear(tangled, sx, sy, bx, 114, 18);
        check(giveOk, "the spot in front of the boss can be reached wherever it drifts");
        boolean patchesOk = true;
        for (int[] d : game.story.boss.BossFight.darkPatches()) patchesOk &= reachesNear(tangled, sx, sy, d[0] + d[2] / 2, d[1] + d[3] / 2, 3);
        check(patchesOk, "phase 1: every dark patch can be reached");
        int ts = game.story.boss.BossFight.tileSize();
        int[][] path = game.story.boss.BossFight.safePath();
        boolean pathOk = path[0][0] == (sx + 5) / ts && path[0][1] == (sy + 5) / ts, slippersOn = false, giveRow = true;
        for (int i = 0; i < path.length; i++) {
            pathOk &= reachesNear(tangled, sx, sy, path[i][0] * ts + ts / 2, path[i][1] * ts + ts / 2, 3);
            if (i > 0) pathOk &= Math.abs(path[i][0] - path[i - 1][0]) + Math.abs(path[i][1] - path[i - 1][1]) == 1;
            int[] s1 = game.story.boss.BossFight.SPOTS[1];
            slippersOn |= path[i][0] == (s1[0] + 6) / ts && path[i][1] == (s1[1] + 6) / ts;
        }
        for (int bx = 90; bx <= 230; bx += 10) {
            boolean any = false;
            for (int[] s : path) any |= Math.hypot(s[0] * ts + ts / 2 - bx, s[1] * ts + ts / 2 - 114) <= 18;
            giveRow &= any;
        }
        check(pathOk && slippersOn && giveRow, "phase 2: the slipper path starts where he lands, is one walk of free tiles, passes the slippers, and reaches the boss wherever it drifts");
        boolean piecesOk = true;
        for (int[] h : game.story.boss.BossFight.pieceHomes()) piecesOk &= !tangled.isBlocked(new Rectangle(h[0], h[1], 10, 10)) && reachesNear(tangled, sx, sy, h[0] + 5, h[1] + 5, 3);
        check(piecesOk, "phase 3: every piece of the clipping starts on free floor he can reach");

        // phase 1: the camera
        game.story.boss.BossFight cam = bossAt(0, tangled);
        Player seen = new Player(sx, sy);
        cam.update(0.016, seen, tangled);
        boolean charged = false;
        for (int i = 0; i < 60 * 6 && cam.hearts() == 3; i++) { cam.update(0.016, seen, tangled); charged |= cam.cameraCharge() > 0; }
        check(charged && cam.hearts() == 2, "phase 1: standing in the open, the viewfinder finds him, charges and flashes: a heart is gone");
        game.story.boss.BossFight cam2 = bossAt(0, tangled);
        int[] dp = game.story.boss.BossFight.darkPatches()[0];
        Player hid = new Player(dp[0] + dp[2] / 2 - 5, dp[1] + dp[3] / 2 - 5);
        double most = 0;
        for (int i = 0; i < 60 * 20; i++) { cam2.update(0.016, hid, tangled); most = Math.max(most, cam2.cameraCharge()); }
        check(game.story.boss.BossFight.hidden(hid) && cam2.hearts() == 3 && most == 0, "phase 1: in a dark patch the camera never charges, however long he stays");

        // phase 2: the floor
        game.story.boss.BossFight fl = bossAt(1, tangled);
        int oc = 6, or = 9;
        check(!game.story.boss.BossFight.onSafePath(oc, or), "phase 2: tile " + oc + "," + or + " is off the path");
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
        game.story.boss.BossFight wd = bossAt(2, tangled);
        Player blown = new Player(sx, sy);
        int bx0 = -1, by0 = -1; boolean pushed = false;
        for (int i = 0; i < 60 * 5 && !pushed; i++) {
            wd.update(0.016, blown, tangled);
            if (wd.windX() != 0 || wd.windY() != 0) { if (bx0 < 0) { bx0 = blown.getX(); by0 = blown.getY(); } else pushed = blown.getX() != bx0 || blown.getY() != by0; }
        }
        check(pushed, "phase 3: a gust pushes him while he stands still");
        game.story.boss.BossFight pc = bossAt(2, tangled);
        Player taker = new Player(sx, sy);
        double p1x = pc.pieceX(1), p1y = pc.pieceY(1);
        taker.moveTo((int) p1x, (int) p1y); pc.update(0.016, taker, tangled);
        check(pc.piecesHeld() == 0 && Math.hypot(pc.pieceX(1) - p1x, pc.pieceY(1) - p1y) > 4, "phase 3: piece 2 cannot be taken before piece 1: it flutters away");
        for (int i = 0; i < 4; i++) { taker.moveTo((int) pc.pieceX(i), (int) pc.pieceY(i)); pc.update(0.016, taker, tangled); }
        check(pc.piecesHeld() == 4 && pc.carrying(), "phase 3: all 4 pieces in order, and he carries the clipping");

        // the whole fight
        game.story.boss.BossFight b = bossAt(0, tangled);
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

        game.story.boss.BossFight lose = bossAt(0, tangled);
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
    static game.story.boss.BossFight bossAt(int ph, Room tangled) {
        game.story.boss.BossFight b = new game.story.boss.BossFight();
        Player h = new Player(game.story.boss.BossFight.START_X, game.story.boss.BossFight.START_Y);
        b.start(h);
        for (int i = 0; i < 400 && b.playing(); i++) b.update(0.016, h, tangled);
        for (int k = 0; k < ph; k++) {
            giveBack(b, h, k, tangled);
            for (int i = 0; i < 130; i++) b.update(0.016, h, tangled);         // it reels (2 s), and the next phase begins
        }
        return b;
    }

    /** Wins memory k of the fight straight away (the photo or slippers with E, the clipping piece by piece) and gives it back. */
    static String giveBack(game.story.boss.BossFight b, Player h, int k, Room tangled) {
        if (k < game.story.boss.BossFight.SPOTS.length) {
            int[] s = game.story.boss.BossFight.SPOTS[k];
            h.moveTo(s[0] + 1, s[1] + 1);
            b.use(h);
        } else {
            for (int i = 0; i < 4; i++) { h.moveTo((int) b.pieceX(i), (int) b.pieceY(i)); b.update(0.016, h, tangled); }
        }
        if (!b.carrying()) return null;
        h.moveTo(b.giveX() - 5, b.giveY() - 5);
        game.story.Script.Line said = b.use(h);
        return said == null ? null : said.text();
    }

    /** The boss: a lost phase starts again with the memories kept, carrying slows him, and every phase runs and draws without trouble. */
    static void bossFeelChecks(Room tangled, int sx, int sy) {
        java.awt.image.BufferedImage pic = new java.awt.image.BufferedImage(320, 192, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = pic.createGraphics();
        game.story.boss.BossFight c = bossAt(0, tangled);
        Player ch = new Player(sx, sy);
        int[] s0 = game.story.boss.BossFight.SPOTS[0];
        ch.moveTo(s0[0] + 1, s0[1] + 1); c.use(ch);
        int steps = 0; for (int i = 0; i < 100; i++) if (c.mayStep()) steps++;
        check(c.carrying() && steps == 75, "carrying a memory: he rests one tick in four (" + steps + " steps of 100)");
        game.story.boss.BossFight fresh = bossAt(0, tangled), torn = bossAt(2, tangled);
        String torn0 = torn.goal();
        Player tp = new Player(sx, sy);
        tp.moveTo((int) torn.pieceX(0), (int) torn.pieceY(0)); torn.update(0.016, tp, tangled);
        check("Bring back the photo".equals(fresh.goal()) && "Give it back to the shadow".equals(c.goal())
              && "Gather the torn clipping 0/4".equals(torn0) && "Gather the torn clipping 1/4".equals(torn.goal()),
              "the boss's goal line: the memory to bring back, then give it back; the clipping counts its pieces");
        java.awt.image.BufferedImage hud = new java.awt.image.BufferedImage(320, 192, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D hg = hud.createGraphics();
        new game.ui.hud.GoalLine().draw(hg, torn.goal(), null, false, null, false);
        hg.dispose();
        int inCorner = 0, elsewhere = 0;
        for (int y = 0; y < 192; y++) for (int x = 0; x < 320; x++) if ((hud.getRGB(x, y) >>> 24) != 0) { if (y < 24 && x > 160) inCorner++; else elsewhere++; }
        check(inCorner > 0 && elsewhere == 0, "the goal line is drawn only in the top right corner, over the wall, out of the way of the floor (the fights show a title only)");

        game.story.boss.BossFight b = bossAt(2, tangled);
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
            game.story.boss.BossFight q = bossAt(ph, tangled);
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

}
