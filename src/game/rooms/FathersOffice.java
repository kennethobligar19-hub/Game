package game.rooms;

import game.entity.Remnant;
import game.world.Direction;
import game.world.Door;
import game.world.Hotspot;
import game.world.Room;

/**
 * INHERITANCE: FathersOffice is a Room (256x144, one west door).
 * Furniture collision is the lower part of each sprite in Fathers_Office_layout.json.
 */
public class FathersOffice extends Room {
    public static final String ID = "Fathers_Office";

    public FathersOffice() {
        super(ID, "Father's Office", "past/fathers_office.png");
    }

    /** For PresentFathersOffice: the same room with another id and picture. */
    protected FathersOffice(String id, String name, String imageFile) {
        super(id, name, imageFile);
    }

    /** The walls (a gap left where the door is) and the furniture. The same in the Present and the Past. */
    protected void addWallsAndFurniture() {
        // walls (gap left where the door is)
        addSolids(new int[][]{
            {0, 0, 256, 32},
            {0, 32, 4, 64},
            {0, 128, 4, 16},
            {252, 32, 4, 112},
            {0, 140, 256, 4},
        });
        // furniture
        addSolids(new int[][]{
            {16, 32, 32, 16},
            {48, 32, 16, 16},
            {64, 32, 16, 16},
            {96, 32, 64, 16},
            {118, 66, 16, 16},
            {208, 32, 32, 16},
            {240, 32, 16, 16},
            {198, 86, 16, 16},
            {236, 78, 16, 16},
            {170, 58, 16, 10},
            {228, 124, 16, 16},
            {52, 134, 16, 10},
        });
    }

    @Override
    public void setup() {
        addWallsAndFurniture();

        // west door -> Living Room. Arrive here at (12,107).
        addDoor(new Door(0, 96, 8, 32, Direction.WEST, LivingRoom.ID, 12, 107));
        // PUZZLE SPOTS (on objects already in the art)
        addHotspot(new Hotspot("cabinet", "Grey filing cabinet", 64, 18, 16, 30));
        addHotspot(new Hotspot("safe", "Safe", 241, 22, 15, 26));
        addHotspot(new Hotspot("pegs", "Picture on the wall", 158, 8, 36, 32));

        // REMNANT: the father at his desk, in the chair, his back to us. The sort line is above the chair's base (82), so the chair is drawn over his lower half: head and shoulders show over the backrest, he sits IN it.
        addRemnant(new Remnant("father_desk", 118, 40, 66));
    }

    @Override
    public String describe() {
        return "A tidy desk, a camera ready, a chair pulled out. Someone is coming back.";
    }
}
