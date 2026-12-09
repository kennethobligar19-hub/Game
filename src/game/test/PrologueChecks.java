package game.test;

import game.story.scenes.Prologue;
import game.entity.Player;
import game.puzzle.*;
import game.puzzle.dots.*;
import game.rooms.LivingRoom;
import game.rooms.PresentLivingRoom;
import game.world.Hotspot;
import game.world.Room;
import game.world.World;
import java.awt.Rectangle;
import java.util.*;
import static game.test.PuzzleTest.*;
import static game.test.EndgameChecks.*;

/** The Present's prologue and the switch to the Past. Run through game.test.PuzzleTest. */
@SuppressWarnings("unchecked")
final class PrologueChecks {
    private PrologueChecks() { }

    static void prologueChecks(World past) {
        System.out.println("5) the Present: the three childhood things, the collapse and the switch to the Past");
        Room room = new PresentLivingRoom(); room.setup();
        Rectangle start = new Rectangle(game.story.scenes.Prologue.START_X, game.story.scenes.Prologue.START_Y, 10, 10);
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
            check(!room.findPath(at[0], at[1], game.story.scenes.Prologue.FALL_X, game.story.scenes.Prologue.FALL_Y).isEmpty(),
                  "from " + h.getLabel() + " there is a way to the clock");
        }
        check(!past.getRoom(LivingRoom.ID).isBlocked(new Rectangle(game.story.scenes.Prologue.FALL_X, game.story.scenes.Prologue.FALL_Y, 10, 10)),
              "the spot where he collapses is free floor in the Past living room too");

        // play it: look at the three things, then let the scene run
        game.story.scenes.Prologue pr = new game.story.scenes.Prologue();
        Inventory inv = new Inventory();
        Player pl = new Player(start.x, start.y);
        check(pr.use("locked_door", inv) != null && pr.use("entrance", inv) != null && pr.remembered() == 0, "locked doors and the front door only say something");
        double maxDark = 0; int switches = 0;
        for (int k = 0; k < game.story.scenes.Prologue.THINGS.length; k++) {
            check(pr.use(game.story.scenes.Prologue.THINGS[k].id, inv) != null && pr.remembered() == k + 1, "looking at " + game.story.scenes.Prologue.THINGS[k].label);
            check(!pr.available(game.story.scenes.Prologue.THINGS[k].id) && pr.use(game.story.scenes.Prologue.THINGS[k].id, inv) == null, "it is not offered again");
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
        check(Math.abs(pl.getX() - game.story.scenes.Prologue.FALL_X) <= 1 && Math.abs(pl.getY() - game.story.scenes.Prologue.FALL_Y) <= 1,
              "he stands up where he fell (" + pl.getX() + "," + pl.getY() + ")");
    }
}
