package game.world;

import game.entity.Player;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;

/**
 * COMPOSITION: the World HAS rooms. Rooms are only ever shown one at a time.
 * DSA:
 *  - Graph: rooms are nodes, doors are edges (each room keeps its doors; the HashMap finds a room by id).
 *  - Stack (Deque): history of rooms visited, used for goBack().
 *  - Queue + HashMap: breadth-first search for the shortest route between two rooms.
 */
public class World {
    private final Map<String, Room> rooms = new LinkedHashMap<>();
    private final Deque<String> history = new ArrayDeque<>();
    private Room current;

    public void addRoom(Room room) {
        room.setup();
        rooms.put(room.getId(), room);
    }

    public void start(String roomId) { current = rooms.get(roomId); }

    /** Room ids in the order they were added. */
    public List<String> roomIds() { return new ArrayList<>(rooms.keySet()); }

    public Room getRoom(String id) { return rooms.get(id); }

    /** The whole house goes back to the Past, or comes forward to the Present again. */
    public void setPast(boolean on) { for (Room r : rooms.values()) r.setPast(on); }

    /** Every room's remnants begin to vanish (they never come back). */
    public void dismissRemnants() { for (Room r : rooms.values()) r.dismissRemnants(); }

    public Room getCurrent() { return current; }

    public Deque<String> getHistory() { return new ArrayDeque<>(history); }

    /** Go through a door: push where we were, then appear at the matching door of the next room. */
    public void travel(Door door, Player player) {
        if (door.isOneWay()) { enterAt(door.getTargetRoomId(), player, door.getSpawnX(), door.getSpawnY()); return; }
        history.push(current.getId());
        enter(door.getTargetRoomId(), player);
    }

    /** Puts the player in a room at (x, y) without going through a door (the story moves the MC). The way back is forgotten. */
    public void enterAt(String roomId, Player player, int x, int y) {
        current = rooms.get(roomId);
        history.clear();
        player.moveTo(x, y);
    }

    /** Pop the stack to return to the previous room. */
    public boolean goBack(Player player) {
        if (history.isEmpty()) return false;
        enter(history.pop(), player);
        return true;
    }

    private void enter(String nextId, Player player) {
        Room next = rooms.get(nextId);
        Door arrival = next.doorTo(current.getId());
        current = next;
        if (arrival != null) player.moveTo(arrival.getSpawnX(), arrival.getSpawnY());
    }

    /** Rooms directly reachable from a room (its graph neighbours). */
    public List<String> neighbors(String roomId) {
        List<String> result = new LinkedList<>();
        for (Door d : rooms.get(roomId).getDoors()) result.add(d.getTargetRoomId());
        return result;
    }

    /** Breadth-first search: shortest list of rooms from -> to (empty if unreachable). */
    public List<String> findRoute(String from, String to) {
        Queue<String> queue = new LinkedList<>();
        Map<String, String> parent = new HashMap<>();
        queue.add(from);
        parent.put(from, null);
        while (!queue.isEmpty()) {
            String cur = queue.poll();
            if (cur.equals(to)) break;
            for (String n : neighbors(cur)) {
                if (!parent.containsKey(n)) {
                    parent.put(n, cur);
                    queue.add(n);
                }
            }
        }
        LinkedList<String> path = new LinkedList<>();
        if (!parent.containsKey(to)) return path;
        for (String at = to; at != null; at = parent.get(at)) path.addFirst(at);
        return path;
    }
}
