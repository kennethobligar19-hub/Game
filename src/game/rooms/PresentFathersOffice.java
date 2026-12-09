package game.rooms;

import game.world.Direction;
import game.world.Door;
import game.world.Hotspot;

/**
 * INHERITANCE: the PRESENT office is the same room as the Past one (same walls and furniture), with the Present art
 * (res/images/present/fathers_office.png).
 * POLYMORPHISM: its own setup() and describe().
 *
 * The MC comes here with the key that fell in the living room. The only thing to do is the safe: no puzzle, the MC remembers
 * Papa's code (the Past's SafePuzzle.CODE), so E opens it and takes the document (story/scenes/Aftermath).
 */
public class PresentFathersOffice extends FathersOffice {
    public static final String ID = "Present_Fathers_Office";

    public PresentFathersOffice() {
        super(ID, "Father's Office", "present/fathers_office.png");
    }

    @Override
    public void setup() {
        addWallsAndFurniture();
        // west door -> the Present living room. Arrive here at (12,107), as in the Past office.
        addDoor(new Door(0, 96, 8, 32, Direction.WEST, PresentLivingRoom.ID, 12, 107));
        addHotspot(new Hotspot("papa_safe", "Safe", 241, 22, 15, 26));
    }

    /** The safe has been emptied: it is no longer offered. */
    public void safeEmptied() { removeHotspot("papa_safe"); }

    @Override
    public String describe() {
        return "Dust on the desk. The chair is pulled out, as if he only stepped away.";
    }
}
