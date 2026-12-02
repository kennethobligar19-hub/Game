package game;

/**
 * INHERITANCE: FathersOffice is a Room (256x144, one west door).
 * Furniture collision is the lower part of each sprite in Fathers_Office_layout.json.
 */
public class FathersOffice extends Room {
    public static final String ID = "Fathers_Office";

    public FathersOffice() {
        super(ID, "Father's Office", "past/fathers_office.png");
    }

    @Override
    public void setup() {
        // walls (gap left where the door is)
        addSolid(0, 0, 256, 32);
        addSolid(0, 32, 4, 64);
        addSolid(0, 128, 4, 16);
        addSolid(252, 32, 4, 112);
        addSolid(0, 140, 256, 4);
        // furniture
        addSolid(16, 32, 32, 16);
        addSolid(48, 32, 16, 16);
        addSolid(64, 32, 16, 16);
        addSolid(96, 32, 64, 16);
        addSolid(118, 66, 16, 16);
        addSolid(208, 32, 32, 16);
        addSolid(240, 32, 16, 16);
        addSolid(198, 86, 16, 16);
        addSolid(236, 78, 16, 16);
        addSolid(170, 58, 16, 10);
        addSolid(228, 124, 16, 16);
        addSolid(52, 134, 16, 10);

        // west door -> Living Room. Arrive here at (12,107).
        addDoor(new Door(0, 96, 8, 32, Direction.WEST, LivingRoom.ID, 12, 107));
        // PUZZLE SPOTS (on objects already in the art)
        addHotspot(new Hotspot("cabinet", "Grey filing cabinet", 64, 18, 16, 30));
        addHotspot(new Hotspot("safe", "Safe", 241, 22, 15, 26));
        addHotspot(new Hotspot("pegs", "Picture on the wall", 158, 8, 36, 32));
    }

    @Override
    public String describe() {
        return "A tidy desk, a camera ready, a chair pulled out. Someone is coming back.";
    }
}
