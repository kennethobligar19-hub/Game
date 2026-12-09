package game.world;

import game.ui.fx.ShadowVeil;
import java.awt.Graphics2D;

/**
 * INHERITANCE: a ShadowDoor is a Door (a trigger zone on a wall) that is smothered by a shadow instead of locked with a key.
 * Only a memory fragment can drive the shadow off: the player selects the right piece of glass in the bag and presses E on the door.
 * POLYMORPHISM: it overrides the lock's words and rule (the fragment is NOT used up: it is needed again in the photo frame) and its
 * draw() paints the shadow over the doorway while the door is locked, then lets it dissolve once it is free.
 * It asks ui/fx/ShadowVeil (a pure drawing helper) to paint the mass.
 * ENCAPSULATION: when it was freed is private; the room only calls draw().
 */
public class ShadowDoor extends Door {
    /** What is said when a fragment drives a shadow off, and when something else is tried (the kitchen table's shadow says the same). */
    public static final String FREED = "The glass flares. The shadow shrinks away and is gone.", UNMOVED = "The shadow doesn't flinch. It isn't afraid of this.";
    private long freedAt = -1;                    // when the shadow was driven off (ms), or -1

    /** A door on `side` leading to `targetRoomId`, covered by a shadow that only the item `fragmentId` drives away. `hint` is said when E is pressed with nothing selected. */
    @SuppressWarnings("this-escape")
    public ShadowDoor(int x, int y, int w, int h, Direction side, String targetRoomId, int spawnX, int spawnY, String fragmentId, String hint) {
        super(x, y, w, h, side, targetRoomId, spawnX, spawnY);
        lockedWith(fragmentId, hint);
    }

    @Override public void unlock() {
        if (isLocked()) freedAt = System.currentTimeMillis();
        super.unlock();
    }
    @Override public String label() { return "Shadowed door"; }
    @Override public String unlockSound() { return "shadow_lifted"; }
    @Override public boolean whispers() { return isLocked(); }
    @Override public boolean usesUpItem() { return false; }
    @Override public String unlockedMessage() { return FREED; }
    @Override public String wrongItemMessage() { return UNMOVED; }

    @Override
    public void draw(Graphics2D g) {
        long now = System.currentTimeMillis();
        double fade = isLocked() ? 1 : freedAt < 0 ? 0 : ShadowVeil.fade(freedAt, now);     // a door that was never covered stays bare
        if (fade > 0) ShadowVeil.door(g, getBounds(), getSide(), now / 1000.0, fade);
    }
}
