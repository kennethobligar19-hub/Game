package game.world;

import game.entity.Entity;
import java.awt.Graphics2D;

/**
 * INHERITANCE: Door is an Entity (a trigger zone on a wall); ShadowDoor extends it.
 * POLYMORPHISM: its draw() does nothing, because the door sprite is already part of the room art (ShadowDoor paints a shadow over it).
 */
public class Door extends Entity {
    private final Direction side;        // wall the door is on
    private final String targetRoomId;   // graph edge: where this door leads
    private final int spawnX, spawnY;    // where the player appears when ARRIVING through this door
    private String lockItem, lockMessage;   // PUZZLES: a locked door needs this item selected, then E
    private boolean oneWay;                 // a door with no door back (spawnX/Y is then where you land in the target room)

    public Door(int x, int y, int w, int h, Direction side, String targetRoomId, int spawnX, int spawnY) {
        super(x, y, w, h);
        this.side = side;
        this.targetRoomId = targetRoomId;
        this.spawnX = spawnX;
        this.spawnY = spawnY;
    }

    /** Locks this door: it opens only when the player uses the item with this id on it. Returns the door for chaining. */
    public Door lockedWith(String itemId, String message) { this.lockItem = itemId; this.lockMessage = message; return this; }
    public boolean isLocked() { return lockItem != null; }

    /** Makes this a ONE-WAY door: there is no door back, and spawnX/spawnY is where the player lands in the target room. */
    public Door oneWay() { oneWay = true; return this; }
    public boolean isOneWay() { return oneWay; }
    public void unlock() { lockItem = null; }
    public String getLockItem() { return lockItem; }
    public String getLockMessage() { return lockMessage; }

    // POLYMORPHISM: the words, the sound and the rule of a lock. A plain locked door takes a key and uses it up; ShadowDoor overrides all six.
    /** The sound when it is unlocked. */
    public String unlockSound() { return "door_open"; }
    /** Does a shadow whisper over it? (only a shadowed door, while it is shut) */
    public boolean whispers() { return false; }
    /** What the prompt calls the door while it is locked. */
    public String label() { return "Locked door"; }
    /** Is the item used up when it unlocks the door? (a key is; a memory fragment is not) */
    public boolean usesUpItem() { return true; }
    public String unlockedMessage() { return "The key turns. The door is unlocked."; }
    public String wrongItemMessage() { return "That doesn't fit the lock."; }

    public Direction getSide() { return side; }
    public String getTargetRoomId() { return targetRoomId; }
    public int getSpawnX() { return spawnX; }
    public int getSpawnY() { return spawnY; }

    @Override
    public void draw(Graphics2D g) {
        // nothing to draw: the sprite is baked into the room image
    }
}
