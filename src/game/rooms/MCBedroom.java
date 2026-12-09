package game.rooms;

import game.entity.Remnant;
import game.world.Direction;
import game.world.Door;
import game.world.Hotspot;
import game.world.Room;

/**
 * INHERITANCE: MCBedroom is a Room (192x158, one east door).
 * Furniture collision is the lower part of each sprite in MC_Bedroom_layout.json.
 */
public class MCBedroom extends Room {
    public static final String ID = "MC_Bedroom";

    public MCBedroom() {
        super(ID, "MC's Bedroom", "present/mc_bedroom.png");
    }

    @Override
    public void setup() {
        // walls (gap left where the door is)
        addSolids(new int[][]{
            {0, 0, 192, 32},
            {0, 32, 4, 126},
            {188, 32, 4, 64},
            {188, 128, 4, 30},
            {0, 154, 192, 4},
        });
        // furniture
        addSolids(new int[][]{
            {0, 32, 32, 16},
            {32, 40, 32, 40},
            {16, 64, 16, 16},
            {96, 32, 48, 16},
            {112, 66, 16, 16},
            {160, 32, 32, 16},
            {160, 66, 32, 24},
            {6, 130, 32, 10},
            {104, 128, 16, 16},
        });

        // east door -> Living Room. Arrive here at (170,107).
        addDoor(new Door(184, 96, 8, 32, Direction.EAST, LivingRoom.ID, 170, 107));
        // PUZZLE SPOTS (on objects already in the art)
        addHotspot(new Hotspot("painting", "Painting", 34, 2, 30, 40));
        addHotspot(new Hotspot("radio", "Radio", 89, 68, 20, 14));
        // appears once the bathroom mirror has been used: the blue hair tie, left on the blanket
        addHotspot(Hotspot.pickup("hairtie_spot", "Hair tie", 32, 40, 32, 40, "w_hairtie", 48, 62));

        // REMNANTS: the parents asleep together in the bed (heads on the pillow; the bed is in front of the player, so they sort just below it)
        addRemnant(new Remnant("mother_sleep", 34, 41, 81));
        addRemnant(new Remnant("father_sleep", 47, 41, 81));
    }

    @Override
    public String describe() {
        return "Bed made, bag by the desk, toys where they were left.";
    }
}
