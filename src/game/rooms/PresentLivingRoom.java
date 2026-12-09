package game.rooms;

import game.story.Keepsake;
import game.story.scenes.Prologue;
import game.world.Direction;
import game.world.Door;
import game.world.Hotspot;
import java.awt.Rectangle;

/**
 * INHERITANCE: the PRESENT living room is the same room as the Past one (same walls and furniture),
 * with the Present art (res/images/present/living_room.png).
 * POLYMORPHISM: its own setup() and describe().
 *
 * Every door is locked (there are no Door objects: the doorways are walls with a "Locked door" spot). The three childhood things
 * lie around it (see story/scenes/Prologue). After the MC wakes from that night, a key falls and the office doorway becomes a real door
 * that the key opens (openOfficeDoor, story/scenes/Aftermath); the other three stay locked for good.
 */
public class PresentLivingRoom extends LivingRoom {
    public static final String ID = "Present_Living_Room";
    private static final Rectangle OFFICE_WALL = new Rectangle(316, 48, 4, 32);   // the east doorway to the office, shut until the key falls
    public static final int KEY_X = 118, KEY_Y = 170;                              // where the key lies (open floor left of the sofa, a few steps from where the MC wakes)
    private Door officeDoor;                                                       // null until the key has fallen

    public PresentLivingRoom() {
        super(ID, "Living Room", "present/living_room.png");
    }

    @Override
    public void setup() {
        addWallsAndFurniture();

        // the four doorways are shut: walls, plus a spot that says they are locked
        addSolid(0, 48, 4, 32);   addSolid(0, 112, 4, 32);
        addTempSolid(OFFICE_WALL); addSolid(316, 112, 4, 32);       // (the office doorway's wall is temporary: the key's door replaces it)
        addHotspot(new Hotspot("locked_door", "Locked door", 0, 48, 8, 32));
        addHotspot(new Hotspot("locked_door", "Locked door", 0, 112, 8, 32));
        addHotspot(new Hotspot("locked_door", "Locked door", 312, 48, 8, 32));
        addHotspot(new Hotspot("locked_door", "Locked door", 312, 112, 8, 32));
        // the front door the MC just came in through
        addHotspot(new Hotspot("entrance", "Front door", 144, 178, 32, 14));
        // the key that falls after the MC wakes (a pickup, offered only once it has landed: story/scenes/Aftermath)
        addHotspot(Hotspot.pickup("presentkey_spot", "Key", KEY_X - 4, KEY_Y - 4, 24, 20, "i_key", KEY_X, KEY_Y));

        // the three childhood things: a spot on each, and the standing ones are solid (a few px at their foot)
        for (Keepsake k : Prologue.THINGS) {
            addHotspot(new Hotspot(k.id, k.label, k.x, k.y, k.width(), k.height()));
            if (k.standing) addSolid(k.x + 1, k.y + k.height() - 5, k.width() - 2, 5);
        }
    }

    /** The key has fallen: the office doorway is now a real door that the key opens. */
    public void openOfficeDoor() {
        if (officeDoor != null) return;
        clearTempSolids();
        removeHotspotAt("locked_door", 312, 48);
        officeDoor = new Door(312, 48, 8, 32, Direction.EAST, PresentFathersOffice.ID, 295, 59).lockedWith("presentkey", "Locked. It needs a key.");
        addDoorNow(officeDoor);
    }

    @Override
    public String describe() {
        return "Dust everywhere. Nobody has lived here for years.";
    }
}
