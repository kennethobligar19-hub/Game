package game.puzzle;

import game.puzzle.dots.PegPuzzle;
import game.puzzle.radio.Radio;

/**
 * The rules for using things. THE RULE: an item is only ever used when the player has selected it in the inventory
 * and then presses E on the thing it is for. Nothing here ever uses an item that is not the selected one, and
 * pressing E with nothing selected only does the thing's own plain action (open, look, pick up).
 * The one exception is the bathroom mirror: its three things are dragged onto the glass from inside its screen (placeOnMirror).
 */
public final class Interactions {
    /** What happened: a line to show, whether to open the water puzzle, whether a door may be walked through. */
    public static final class Result {
        /** Screens the rules can ask the scene to open. */
        public static final String WATER = "water", SAFE = "safe", PEGS = "pegs", RADIO = "radio", PAINTING = "painting", PAPER = "paper", MIRROR = "mirror";
        public final String message, view; public final boolean openPuzzle, passDoor;
        Result(String message, boolean openPuzzle, boolean passDoor) { this(message, openPuzzle ? WATER : null, passDoor); }
        Result(String message, String view, boolean passDoor) { this.message = message; this.view = view; this.openPuzzle = WATER.equals(view); this.passDoor = passDoor; }
    }
    private final Inventory inv;
    private final WaterPuzzle puzzle;
    private final SafePuzzle safe;
    private final PegPuzzle pegs;
    private final Radio radio;
    private final MirrorPuzzle mirror;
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

    /** The player pressed E on the usable thing `id` while `selected` (possibly null) was the selected item. */
    public Result use(String id, Item selected) {
        switch (id) {
            case "dishes":
                if (!cupTaken) { cupTaken = true; inv.add(Items.CUP); return say("In the dish drawer, behind the plates, is a drinking glass. You take it."); }
                return say("Only plates and bowls are left.");
            case "sink":
                if (selected == null) return say("The tap runs clear. You need something to hold the water.");
                if (selected == Items.CUP) { inv.replace(Items.CUP.id, Items.CUP_WATER); return say("You fill the glass with water."); }
                if (selected == Items.CUP_WATER) return say("The glass is already full.");
                return say("That doesn't belong under the tap.");
            case "vessels":
                if (selected == Items.CUP_WATER) {
                    if (puzzle.started()) return say("The vessels already have water to work with.");
                    puzzle.start();
                    inv.remove(Items.CUP_WATER.id);                       // the glass has done its job
                    inv.deselect();
                    inv.addNote("Kitchen table: fill the pitcher with exactly 8.");
                    return new Result("You pour the water in. The vessels fill up and the puzzle begins.", true, false);
                }
                if (selected == Items.CUP) return say("The glass is empty.");
                if (selected != null) return say("That has no use here.");
                if (puzzle.started() && !(puzzle.solved() && puzzle.keyTaken())) return new Result(null, true, false);
                if (puzzle.solved()) return say("The pitcher holds exactly 8.");
                return say("A pitcher, a mug and a pot, all empty. They need water to get started.");
            case "hairtie_spot": case "id_spot": case "shoes_spot":
                return pickup(id, selected);
            case "mirror":
                // the mirror is the one thing that needs no selected item: its three things are dragged from the bag onto the glass
                if (mirror.solved()) return show(null, Result.MIRROR);
                if (!mirrorSeen) {                                    // the first look: the three things appear around the house
                    mirrorSeen = true;
                    inv.addNote("Bathroom mirror: the steam hides a shadow with red eyes where you should be. Three things of yours are missing from it: your hair tie, your ID and your shoes. They are somewhere in the house. Open your bag and drag each one onto the glass.");
                    return show("The mirror is thick with steam. Behind it stands a shadow with red eyes. Three things of yours are missing from the reflection.", Result.MIRROR);
                }
                return show(null, Result.MIRROR);
            case "frontdoor":
                return say("The front door. You don't need to go out right now.");
            case "cabinet":
                if (selected != null) return say("That has no use here.");
                if (!paperTaken) {
                    paperTaken = true; inv.add(Items.CODE_PAPER);
                    inv.addNote("Crumpled paper from the grey cabinet: the safe code is written on it. Click it in the bag to read it.");
                    return show("Behind the folders is a crumpled paper. You take it and smooth it out.", Result.PAPER);
                }
                return say("Only old folders are left.");
            case "safe":
                if (safe.isOpen()) return selected != null ? say("That has no use here.") : show(null, Result.SAFE);
                if (selected != null) return say("That has no use here.");
                return show("A steel safe with a keypad. It needs a four-digit code.", Result.SAFE);
            case "pegs":
                if (selected != null) return say("That has no use here.");
                if (pegs.solved()) return say("A small vault is hidden behind the frame. It is empty now.");
                inv.addNote("A picture in the office is really a board of pegs: turn the hubs to match the clue case.");
                Result r = show(pegsSeen ? null : "Under the frame the picture is a board of pegs and hubs.", Result.PEGS); pegsSeen = true; return r;
            case "radio":
                if (selected != null) return say("That has no use here.");
                inv.addNote("Bedroom radio: slide the tuner to a stop, then press the right knob to lock it in.");
                return show(null, Result.RADIO);
            case "painting":
                if (selected != null) return say("That has no use here.");
                inv.addNote("Bedroom painting: eight lines, each with four ticks and one tick crossed out.");
                return show(null, Result.PAINTING);
            default:
                return say(null);
        }
    }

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
        inv.addNote(mirror.fragment(patch));
        if (mirror.solved()) inv.addNote("Bathroom mirror: the shadow is gone and the reflection is you again.");
        String[] msg = {"The hair tie clears the glass over the head: hair tied up, the face is yours.", "The ID clears the glass over the body: the shirt, the strap, your hands.", "The shoes clear the glass over the legs: you are standing on your own two feet."};
        return mirror.solved() ? "The shadow is gone. The reflection is you again." : msg[patch];
    }

    /** True once the mirror has been used (the items are then lying around the house). */
    public boolean mirrorUsed() { return mirrorSeen; }

    private Result pickup(String id, Item selected) {
        if (!available(id)) return say(null);
        if (selected != null) return say("That has no use here.");
        switch (id) {
            case "hairtie_spot": tieTaken = true;   inv.add(Items.HAIR_TIE); inv.addNote("Hair tie: from the blanket on the bed. It belongs in the bathroom mirror."); return say("A blue hair tie lies on the blanket, as if you had just put it down. You take it.");
            case "id_spot":      idTaken = true;    inv.add(Items.ID_CARD);  inv.addNote("ID: from the sofa. It belongs in the bathroom mirror."); return say("Your ID lies on the sofa cushion, its strap curled beside it. You take it.");
            default:             shoesTaken = true; inv.add(Items.SHOES);    inv.addNote("Shoes: from beside the kitchen chair. They belong in the bathroom mirror."); return say("A pair of black shoes lies beside the chair, one on its side. You take them.");
        }
    }

    /** The player pressed E on a door while `selected` was the selected item. */
    public Result door(game.Door d, Item selected) {
        if (!d.isLocked()) return new Result(null, false, true);
        if (selected != null && selected.id.equals(d.getLockItem())) {
            d.unlock(); inv.remove(selected.id);
            return say("The key turns. The door is unlocked.");
        }
        if (selected == null) return say(d.getLockMessage());
        return say("That doesn't fit the lock.");
    }
}
