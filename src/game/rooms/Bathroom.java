package game.rooms;

import game.entity.Remnant;
import game.world.Direction;
import game.world.Door;
import game.world.Hotspot;
import game.world.Room;

/**
 * INHERITANCE: Bathroom is a Room (144x112, one west door).
 * Collision rectangles come from Bathroom_layout_144x112.json.
 */
public class Bathroom extends Room {
    public static final String ID = "Bathroom";

    public Bathroom() {
        super(ID, "Bathroom", "present/bathroom.png");
    }

    @Override
    public void setup() {
        addSolid(0, 0, 144, 32);
        addSolid(0, 32, 4, 32);  addSolid(0, 96, 4, 16);
        addSolid(140, 32, 4, 80);
        addSolid(0, 108, 144, 4);
        // fixtures
        addSolid(88, 24, 48, 24);  addSolid(8, 34, 16, 16);  addSolid(60, 38, 16, 16);
        addSolid(38, 50, 12, 8);   addSolid(104, 96, 16, 10); addSolid(124, 98, 16, 10);

        // west door -> Living Room. Arrive here at (12,79). It swings INTO the bathroom.
        addDoor(new Door(0, 64, 8, 32, Direction.WEST, LivingRoom.ID, 12, 79));
        // PUZZLE SPOTS (on objects already in the art)
        // The mirror is the only puzzle spot here. Its three items are NOT in this room: they appear around the house once the mirror has been used.
        addHotspot(new Hotspot("mirror", "Mirror", 60, 2, 17, 52));

        // REMNANT: the mother in the bathtub (head and shoulders above the water). Sorted over the tub so the tub does not hide her.
        addRemnant(new Remnant("mother_bath", 98, 17, 49));
    }

    @Override
    public String describe() {
        return "Steam clings to the glass. Something moves in the mirror.";
    }
}
