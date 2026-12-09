package game.puzzle;

import game.puzzle.dots.PegPuzzle;
import game.puzzle.radio.Radio;
import game.world.ShadowDoor;

/**
 * The rules for using things. THE RULE: an item is only ever used when the player has selected it in the inventory
 * and then presses E on the thing it is for. Nothing here ever uses an item that is not the selected one, and
 * pressing E with nothing selected only does the thing's own plain action (open, look, pick up).
 * The one exception is the bathroom mirror: its three things are dragged onto the glass from inside its screen (placeOnMirror).
 */
public final class Interactions {
    /** What happened: a line to show, whether to open the water puzzle, whether a door may be walked through, and the sound to play (or null). */
    public static final class Result {
        /** Screens the rules can ask the scene to open. */
        public static final String WATER = "water", SAFE = "safe", PEGS = "pegs", RADIO = "radio", PAINTING = "painting", PAPER = "paper", MIRROR = "mirror";
        public final String message, view, sound; public final boolean openPuzzle, passDoor;
        Result(String message, boolean openPuzzle, boolean passDoor) { this(message, openPuzzle ? WATER : null, passDoor); }
        Result(String message, String view, boolean passDoor) { this(message, view, passDoor, null); }
        private Result(String message, String view, boolean passDoor, String sound) { this.message = message; this.view = view; this.openPuzzle = WATER.equals(view); this.passDoor = passDoor; this.sound = sound; }
        /** The same result, with a sound (a name in res/sound/, played by the scene: the rules only choose it). */
        Result withSound(String s) { return new Result(message, view, passDoor, s); }
    }
    private final Inventory inv;
    private final WaterPuzzle puzzle;
    private final SafePuzzle safe;
    private final PegPuzzle pegs;
    private final Radio radio;
    private final MirrorPuzzle mirror;
    /** The memory fragment that drives the shadow off the kitchen table: the mirror's, from the bathroom. */
    public static final String TABLE_KEY = Fragments.ITEMS[Fragments.MIRROR].id;
    public static final String TABLE = "vessels";                  // the spot the shadow lies on
    private long tableFreedAt = -1;                               // when the shadow was driven off the table (ms), or -1
    private boolean cupTaken, paperTaken, pegsSeen, shoesTaken, idTaken, tieTaken, mirrorSeen;   // mirrorSeen: the mirror has been used, so its three items now lie around the house

    public Interactions(Inventory inv, WaterPuzzle puzzle) { this(inv, puzzle, new SafePuzzle(), new PegPuzzle(), new Radio()); }
    public Interactions(Inventory inv, WaterPuzzle puzzle, SafePuzzle safe, PegPuzzle pegs, Radio radio) { this(inv, puzzle, safe, pegs, radio, new MirrorPuzzle()); }
    public Interactions(Inventory inv, WaterPuzzle puzzle, SafePuzzle safe, PegPuzzle pegs, Radio radio, MirrorPuzzle mirror) {
        this.inv = inv; this.puzzle = puzzle; this.safe = safe; this.pegs = pegs; this.radio = radio; this.mirror = mirror;
    }
    private static Result show(String m, String view) { return new Result(m, view, false); }

    private static Result say(String m) { return new Result(m, false, false); }

    /** Prompt text for a thing, e.g. "Sink" or "Use Glass of water on Sink". */
    public static String prompt(String label, Item selected) { return selected == null || "Mirror".equals(label) ? label : "Use " + selected.name + " on " + label; }

    private static Result noUse() { return say("That has no use here."); }

    /** The player pressed E on the usable thing `id` while `selected` (possibly null) was the selected item. */
    public Result use(String id, Item selected) {
        switch (id) {
            case "dishes":  return useDishes();
            case "sink":    return useSink(selected);
            case TABLE:     return useTable(selected);
            case "hairtie_spot": case "id_spot": case "shoes_spot":
                return pickup(id, selected);
            case "mirror":  return useMirror();
            case "frontdoor":
                return say("The front door. You don't need to go out right now.");
            case "locked_door":                                     // the living room after that night (rooms/EmptyLivingRoom)
                return say("Locked. Every door is shut.").withSound("door_locked");
            case "front_shut":
                return say("The front door. It won't open... not yet.").withSound("door_locked");
            case "cabinet": return useCabinet(selected);
            case "safe":    return useSafe(selected);
            case "pegs":    return usePegs(selected);
            case "radio":
                return selected != null ? noUse() : show(null, Result.RADIO);
            case "painting":
                return selected != null ? noUse() : show(null, Result.PAINTING);
            default:
                return say(null);
        }
    }

    private Result useDishes() {
        if (cupTaken) return say("Only plates and bowls are left.");
        cupTaken = true;
        inv.add(Items.CUP);
        return say("In the dish drawer, behind the plates, is a drinking glass. You take it.").withSound("item_pickup");
    }

    private Result useSink(Item selected) {
        if (selected == null) return say("The tap runs clear. You need something to hold the water.");
        if (selected == Items.CUP) { inv.replace(Items.CUP.id, Items.CUP_WATER); return say("You fill the glass with water.").withSound("water_pour"); }
        if (selected == Items.CUP_WATER) return say("The glass is already full.");
        return say("That doesn't belong under the tap.");
    }

    /** The kitchen table: first a shadow to drive off, then the water puzzle. */
    private Result useTable(Item selected) {
        if (!tableFree()) {                                   // the shadow is a wall between the player and the puzzle
            if (selected == null) return say("A shadow lies over the table. Something from the bathroom might drive it back.");
            if (!selected.id.equals(TABLE_KEY)) return say(ShadowDoor.UNMOVED);
            tableFreedAt = System.currentTimeMillis();         // the fragment is NOT used up (the photo frame needs it)
            return say(ShadowDoor.FREED).withSound("shadow_lifted");
        }
        if (selected == Items.CUP_WATER) {
            if (puzzle.started()) return say("The vessels already have water to work with.");
            puzzle.start();
            inv.remove(Items.CUP_WATER.id);                       // the glass has done its job
            inv.deselect();
            return new Result("You pour the water in. The vessels fill up and the puzzle begins.", true, false).withSound("water_pour");
        }
        if (selected == Items.CUP) return say("The glass is empty.");
        if (selected != null) return noUse();
        if (puzzle.started() && !(puzzle.solved() && puzzle.keyTaken())) return new Result(null, true, false);
        if (puzzle.solved()) return say("The pitcher holds exactly 8.");
        return say("A pitcher, a mug and a pot, all empty. They need water to get started.");
    }

    /** The mirror needs no selected item: its three things are dragged from the bag onto the glass. */
    private Result useMirror() {
        if (mirror.solved() || mirrorSeen) return show(null, Result.MIRROR);
        mirrorSeen = true;                                        // the first look: the three things appear around the house
        return show("The mirror is thick with steam. Behind it stands a shadow with red eyes. Three things of yours are missing from the reflection.", Result.MIRROR);
    }

    private Result useCabinet(Item selected) {
        if (selected != null) return noUse();
        if (paperTaken) return say("Only old folders are left.");
        paperTaken = true;
        inv.add(Items.CODE_PAPER);
        return show("Behind the folders is a crumpled paper. You take it and smooth it out.", Result.PAPER).withSound("item_pickup");
    }

    private Result useSafe(Item selected) {
        if (selected != null) return noUse();
        if (safe.isOpen()) return show(null, Result.SAFE);
        return show("A steel safe with a keypad. It needs a four-digit code.", Result.SAFE);
    }

    private Result usePegs(Item selected) {
        if (selected != null) return noUse();
        if (pegs.solved()) return say("A small vault is hidden behind the frame. It is empty now.");
        Result r = show(pegsSeen ? null : "Under the frame the picture is a board of pegs and hubs.", Result.PEGS);
        pegsSeen = true;
        return r;
    }

    /** Does the shadow lie on this spot at all? (the kitchen table) */
    public boolean hasShadow(String id) { return id.equals(TABLE); }
    /** Is the shadow still holding this spot? */
    public boolean shadowed(String id) { return hasShadow(id) && !tableFree(); }
    /** When the shadow was driven off this spot (ms), or -1 while it holds. */
    public long shadowLiftedAt(String id) { return tableFreedAt; }
    /** The shadow has been driven off the kitchen table. */
    public boolean tableFree() { return tableFreedAt >= 0; }

    /** True when this pickup spot currently holds its item: the mirror has been used, and the item has not been taken yet. */
    public boolean available(String id) {
        switch (id) {
            case "hairtie_spot": return mirrorSeen && !tieTaken;
            case "id_spot":      return mirrorSeen && !idTaken;
            case "shoes_spot":   return mirrorSeen && !shoesTaken;
            default:             return true;                        // everything that is not one of the mirror's items is always usable
        }
    }
    /**
     * The player dropped `it` on part `band` of the mirror (0 head, 1 body, 2 legs), by dragging it from the bag onto the glass.
     * The right item on the right part reveals the real sprite of that part for good, uses the item up and writes the memory into the notes;
     * anything else changes nothing and the item stays in the bag. Returns the line to show, or null when nothing applies.
     */
    public String placeOnMirror(Item it, int band) {
        if (!mirrorSeen || it == null || !inv.has(it.id)) return null;
        int patch = mirror.patchFor(it);
        if (patch < 0) return "That doesn't belong in the reflection.";
        if (mirror.isCleared(patch)) return "That part of the glass is already clear.";
        if (patch != band) return "That doesn't go on this part of the glass.";
        mirror.clear(patch);
        inv.remove(it.id);                                           // it has done its job
        String[] msg = {"The hair tie clears the glass over the head: hair tied up, the face is yours.", "The ID clears the glass over the body: the shirt, the strap, your hands.", "The shoes clear the glass over the legs: you are standing on your own two feet."};
        return mirror.solved() ? "The shadow is gone. The reflection is you again." : msg[patch];
    }

    /** True once the mirror has been used (the items are then lying around the house). */
    public boolean mirrorUsed() { return mirrorSeen; }

    private Result pickup(String id, Item selected) {
        if (!available(id)) return say(null);
        if (selected != null) return noUse();
        switch (id) {
            case "hairtie_spot": tieTaken = true;   inv.add(Items.HAIR_TIE); return say("A blue hair tie lies on the blanket, as if you had just put it down. You take it.").withSound("item_pickup");
            case "id_spot":      idTaken = true;    inv.add(Items.ID_CARD);  return say("Your ID lies on the sofa cushion, its strap curled beside it. You take it.").withSound("item_pickup");
            default:             shoesTaken = true; inv.add(Items.SHOES);    return say("A pair of black shoes lies beside the chair, one on its side. You take them.").withSound("item_pickup");
        }
    }

    /** The player pressed E on a door while `selected` was the selected item. */
    public Result door(game.world.Door d, Item selected) {
        if (!d.isLocked()) return new Result(null, false, true);
        if (selected != null && selected.id.equals(d.getLockItem())) {
            d.unlock();
            if (d.usesUpItem()) inv.remove(selected.id);          // a key is used up; a memory fragment stays (the photo frame needs it)
            return say(d.unlockedMessage()).withSound(d.unlockSound());
        }
        if (selected == null) return say(d.getLockMessage()).withSound("door_locked");
        return say(d.wrongItemMessage()).withSound("door_locked");
    }
}
