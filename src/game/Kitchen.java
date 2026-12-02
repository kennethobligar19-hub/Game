package game;

/**
 * INHERITANCE: Kitchen is a Room (244x144, one east door).
 * Furniture collision is the lower part of each sprite in Kitchen_layout.json.
 */
public class Kitchen extends Room {
    public static final String ID = "Kitchen";

    public Kitchen() {
        super(ID, "Kitchen", "past/kitchen.png");
    }

    @Override
    public void setup() {
        // walls (gap left where the door is)
        addSolid(0, 0, 244, 32);
        addSolid(0, 32, 4, 112);
        addSolid(240, 32, 4, 64);
        addSolid(240, 128, 4, 16);
        addSolid(0, 140, 244, 4);
        // furniture
        addSolid(16, 32, 16, 16);
        addSolid(32, 32, 32, 16);
        addSolid(64, 32, 16, 16);
        addSolid(80, 32, 32, 16);
        addSolid(112, 32, 16, 16);
        addSolid(128, 32, 16, 16);
        addSolid(144, 32, 16, 16);
        addSolid(208, 32, 16, 16);
        addSolid(224, 32, 16, 16);
        addSolid(96, 88, 48, 24);
        addSolid(112, 78, 16, 16);
        addSolid(112, 120, 16, 16);
        addSolid(82, 102, 16, 16);
        addSolid(144, 102, 16, 16);
        addSolid(190, 58, 16, 10);
        addSolid(176, 76, 16, 10);

        // east door -> Living Room. Arrive here at (220,107).
        addDoor(new Door(236, 96, 8, 32, Direction.EAST, LivingRoom.ID, 220, 107));
        // PUZZLE SPOTS (on objects already in the art): x, y, w, h of the object
        addHotspot(new Hotspot("dishes", "Dish drawer", 128, 34, 16, 14));
        addHotspot(new Hotspot("sink", "Sink", 32, 24, 32, 24));
        addHotspot(new Hotspot("vessels", "Kitchen table", 106, 80, 38, 14, 6, true));
        // the three vessels of the water puzzle, standing on the table
        addProp("w_pitcher", 103, 81); addProp("w_mug", 121, 86); addProp("w_pot", 128, 84);
        // appears once the bathroom mirror has been used: the shoes, kicked off by the chair
        addHotspot(Hotspot.pickup("shoes_spot", "Shoes", 144, 100, 16, 18, "w_shoes", 146, 106));
    }

    @Override
    public String describe() {
        return "Dishes by the sink, a kettle still warm. The house is lived in.";
    }
}
