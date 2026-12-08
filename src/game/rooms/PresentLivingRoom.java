package game.rooms;

import game.story.Keepsake;
import game.story.Prologue;
import game.world.Hotspot;

/**
 * INHERITANCE: the PRESENT living room is the same room as the Past one (same walls and furniture),
 * with the Present art (res/present/living_room.png).
 * POLYMORPHISM: its own setup() and describe().
 *
 * Every door is locked for good (there are no Door objects: the doorways are walls with a "Locked door" spot),
 * so this is the only room of the Present. The three childhood things lie around it (see story/Prologue).
 */
public class PresentLivingRoom extends LivingRoom {
    public static final String ID = "Present_Living_Room";

    public PresentLivingRoom() {
        super(ID, "Living Room", "present/living_room.png");
    }

    @Override
    public void setup() {
        addWallsAndFurniture();

        // the four doorways are shut: walls, plus a spot that says they are locked
        addSolid(0, 48, 4, 32);   addSolid(0, 112, 4, 32);
        addSolid(316, 48, 4, 32); addSolid(316, 112, 4, 32);
        addHotspot(new Hotspot("locked_door", "Locked door", 0, 48, 8, 32));
        addHotspot(new Hotspot("locked_door", "Locked door", 0, 112, 8, 32));
        addHotspot(new Hotspot("locked_door", "Locked door", 312, 48, 8, 32));
        addHotspot(new Hotspot("locked_door", "Locked door", 312, 112, 8, 32));
        // the front door the MC just came in through
        addHotspot(new Hotspot("entrance", "Front door", 144, 178, 32, 14));

        // the three childhood things: a spot on each, and the standing ones are solid (a few px at their foot)
        for (Keepsake k : Prologue.THINGS) {
            addHotspot(new Hotspot(k.id, k.label, k.x, k.y, k.width(), k.height()));
            if (k.standing) addSolid(k.x + 1, k.y + k.height() - 5, k.width() - 2, 5);
        }
    }

    @Override
    public String describe() {
        return "Dust everywhere. Nobody has lived here for years.";
    }
}
