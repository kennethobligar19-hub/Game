package game.test;

import game.entity.Player;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.world.Direction;
import game.world.Door;
import game.world.Room;
import game.world.World;
import java.awt.Rectangle;

/** No window needed: checks every door link, and shows the stack and BFS working.
 *  Run: java -Djava.awt.headless=true -cp out game.test.ConsoleDemo */
public class ConsoleDemo {
    public static void main(String[] args) {
        World world = new World();
        world.addRoom(new LivingRoom());
        world.addRoom(new Bathroom());
        world.addRoom(new Kitchen());
        world.addRoom(new FathersOffice());
        world.addRoom(new MCBedroom());
        world.start(LivingRoom.ID);

        for (String id : world.roomIds()) for (Door d : world.getRoom(id).getDoors()) d.unlock();   // the link checks assume every door is open

        // 1) every door must have a door back, and its arrival spot must be free and not on a door
        int problems = 0;
        for (String id : world.roomIds()) {
            for (Door d : world.getRoom(id).getDoors()) {
                Room target = world.getRoom(d.getTargetRoomId());
                Door back = target.doorTo(id);
                if (back == null) { System.out.println("NO DOOR BACK: " + id + " -> " + target.getId()); problems++; continue; }
                Rectangle spawn = new Rectangle(back.getSpawnX(), back.getSpawnY(), 10, 10);
                boolean blocked = target.isBlocked(spawn);
                boolean onDoor = target.doorTouching(spawn) != null;
                System.out.println(id + " -> " + target.getId() + "  arrive (" + back.getSpawnX() + "," + back.getSpawnY()
                        + ") blocked=" + blocked + " onDoor=" + onDoor + "  doors face " + d.getSide() + " / " + back.getSide());
                if (blocked || onDoor || d.getSide() != back.getSide().opposite()) problems++;
            }
        }
        System.out.println("Link problems: " + problems);

        // 1b) from each arrival spot, walking straight at the door must actually reach it
        int stuck = 0;
        for (String id : world.roomIds()) {
            Room room = world.getRoom(id);
            for (Door d : room.getDoors()) {
                Player walker = new Player(d.getSpawnX(), d.getSpawnY());
                int dx = d.getSide() == Direction.EAST ? 1 : -1;
                for (int i = 0; i < 200 && room.doorTouching(walker.getBounds()) == null; i++) walker.step(dx, 0, room);
                boolean reached = room.doorTouching(walker.getBounds()) == d;
                if (!reached) { System.out.println("CANNOT REACH door to " + d.getTargetRoomId() + " in " + id); stuck++; }
            }
        }
        System.out.println("Unreachable doors: " + stuck);

        // 2) graph + BFS: the hub is the only way between rooms
        System.out.println("Neighbors of Living_Room: " + world.neighbors(LivingRoom.ID));
        System.out.println("Route Bathroom -> Kitchen: " + world.findRoute(Bathroom.ID, Kitchen.ID));
        System.out.println("Route MC_Bedroom -> Fathers_Office: " + world.findRoute(MCBedroom.ID, FathersOffice.ID));

        // 3) stack: walk Living -> Kitchen, then back
        Player p = new Player(6, 123);
        Door d = world.getCurrent().doorTouching(p.getBounds());
        world.travel(d, p);
        System.out.println("Now in " + world.getCurrent().getId() + ", stack " + world.getHistory());
        world.goBack(p);
        System.out.println("Back in " + world.getCurrent().getId() + ", stack " + world.getHistory());
    }
}
