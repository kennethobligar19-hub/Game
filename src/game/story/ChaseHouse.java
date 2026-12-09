package game.story;

import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.world.Direction;
import game.world.Door;
import game.world.World;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The scrambled house of the chase: the extra doors added while it is on, the list of every door, and which door leads to which.
 * Like a real house, a door on a west wall leads to a door on an east wall, and the other way round: out through a west door, the MC
 * comes in through an east door, still walking west. So the west doors are paired with the east doors in a shuffled order
 * (pair[i] = j, pair[j] = i). A pair in one room, or a house where some room cannot be reached, is drawn again. The seed is the round,
 * so each round is always the same house (a round that starts over keeps what the MC learned).
 * ENCAPSULATION: the door lists and the pairing are private; Chase asks size(), door(i), pairOf(i), roomOf(i), indexOf(door).
 * DSA: a random matching (a shuffled list, an int array pair[i] = j), redrawn until a breadth-first search over the rooms reaches all of them.
 */
final class ChaseHouse {
    /** The rooms of the chase. */
    static final String[] ROOMS = {LivingRoom.ID, Bathroom.ID, Kitchen.ID, FathersOffice.ID, MCBedroom.ID};
    /**
     * One extra door in each side room while the chase is on (room, x, y, wall), so no room is a dead end. Each is on the wall
     * opposite the room's own door, which also makes 6 west doors and 6 east doors in the house (see scramble).
     */
    static final Object[][] EXTRA_DOORS = {
        {Bathroom.ID, 136, 64, Direction.EAST},
        {Kitchen.ID, 0, 96, Direction.WEST},
        {FathersOffice.ID, 248, 96, Direction.EAST},
        {MCBedroom.ID, 0, 96, Direction.WEST},
    };

    private final List<Door> extras = new ArrayList<>();       // the extra doors (EXTRA_DOORS)
    private final List<Door> doors = new ArrayList<>();        // every door of the chase, in a fixed order
    private final List<String> doorRooms = new ArrayList<>();  // the room each one is in
    private int[] pair = new int[0];                           // door i leads to door pair[i]

    /** The extra doors go in once, when the chase begins; the list of every door is made from the rooms then. */
    void build(World w) {
        clear(w);
        for (Object[] e : EXTRA_DOORS) {
            int x = (int) e[1], y = (int) e[2];
            boolean west = e[3] == Direction.WEST;
            Door d = new Door(x, y, 8, 32, (Direction) e[3], LivingRoom.ID, west ? x + 12 : x - 16, y + 11);   // spawn: in front of it
            w.getRoom((String) e[0]).addDoorNow(d);
            extras.add(d);
        }
        doors.clear(); doorRooms.clear();
        for (String id : ROOMS) for (Door d : w.getRoom(id).getDoors()) { doors.add(d); doorRooms.add(id); }
    }

    /** Takes the extra doors out of the house again. */
    void clear(World w) {
        for (Door d : extras) for (String id : w.roomIds()) w.getRoom(id).removeDoor(d);
        extras.clear();
    }

    List<Door> extras() { return extras; }
    int size() { return doors.size(); }
    Door door(int i) { return doors.get(i); }
    List<Door> doors() { return new ArrayList<>(doors); }
    int indexOf(Door d) { return doors.indexOf(d); }
    int pairOf(int i) { return pair[i]; }
    String roomOf(int i) { return doorRooms.get(i); }

    /** A new scrambled house for this round (the same one every time for the same round). */
    void scramble(int forRound) {
        Random rnd = new Random(1000 + forRound);
        List<Integer> west = new ArrayList<>(), east = new ArrayList<>();
        for (int i = 0; i < doors.size(); i++) (doors.get(i).getSide() == Direction.WEST ? west : east).add(i);
        do {
            Collections.shuffle(east, rnd);
            pair = new int[doors.size()];
            for (int k = 0; k < west.size(); k++) { pair[west.get(k)] = east.get(k); pair[east.get(k)] = west.get(k); }
        } while (!fair());
    }

    /** No door leads into its own room, and from the Living Room every room can be reached (breadth-first search over the rooms). */
    private boolean fair() {
        for (int i = 0; i < pair.length; i++) if (doorRooms.get(i).equals(doorRooms.get(pair[i]))) return false;
        Set<String> seen = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        queue.add(LivingRoom.ID);
        seen.add(LivingRoom.ID);
        while (!queue.isEmpty()) {
            String r = queue.poll();
            for (int i = 0; i < pair.length; i++) {
                String next = doorRooms.get(pair[i]);
                if (doorRooms.get(i).equals(r) && seen.add(next)) queue.add(next);
            }
        }
        return seen.size() == ROOMS.length;
    }
}
