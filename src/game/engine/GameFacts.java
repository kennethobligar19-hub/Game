package game.engine;

import game.puzzle.Interactions;
import game.puzzle.Inventory;
import game.puzzle.Item;
import game.puzzle.Items;
import game.puzzle.MirrorPuzzle;
import game.puzzle.PicturePuzzle;
import game.puzzle.SafePuzzle;
import game.puzzle.WaterPuzzle;
import game.puzzle.dots.PegPuzzle;
import game.puzzle.radio.Radio;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.story.Objectives;
import game.world.Door;
import game.world.World;
import java.util.EnumSet;

/**
 * What is true in the Past now, for the objectives' steps (Objectives.learn keeps them once reached): each puzzle is asked its own question.
 * ABSTRACTION: Session gets a plain set of facts and never looks into the puzzles itself.
 * DSA: an EnumSet filled from the puzzles' own questions; the doors are a linear scan of the living room's doors.
 */
final class GameFacts {
    private GameFacts() { }

    static EnumSet<Objectives.Fact> of(World past, Inventory inv, Interactions rules, WaterPuzzle water, SafePuzzle safe, PegPuzzle pegs,
                                       Radio radio, MirrorPuzzle mirror, PicturePuzzle picture) {
        EnumSet<Objectives.Fact> f = EnumSet.noneOf(Objectives.Fact.class);
        boolean shadowLeft = false, officeLocked = false;
        for (Door d : past.getRoom(LivingRoom.ID).getDoors()) {
            if (!d.isLocked()) continue;
            String to = d.getTargetRoomId();
            if (to.equals(Kitchen.ID) || to.equals(Bathroom.ID)) shadowLeft = true;
            if (to.equals(FathersOffice.ID)) officeLocked = true;
        }
        int mirrorItems = mirror.count();
        for (Item it : new Item[]{Items.HAIR_TIE, Items.ID_CARD, Items.SHOES}) if (inv.has(it.id)) mirrorItems++;
        boolean glassFull = inv.has(Items.CUP_WATER.id) || water.started();
        if (radio.isSolved()) f.add(Objectives.Fact.RADIO_SOLVED);
        if (!shadowLeft) f.add(Objectives.Fact.DOORS_FREE);
        if (!officeLocked) f.add(Objectives.Fact.OFFICE_OPEN);
        if (rules.mirrorUsed()) f.add(Objectives.Fact.MIRROR_SEEN);
        if (mirrorItems >= 3) f.add(Objectives.Fact.MIRROR_ITEMS);
        if (mirror.solved()) f.add(Objectives.Fact.MIRROR_SOLVED);
        if (rules.tableFree()) f.add(Objectives.Fact.TABLE_FREE);
        if (glassFull || inv.has(Items.CUP.id)) f.add(Objectives.Fact.HAS_GLASS);
        if (glassFull) f.add(Objectives.Fact.GLASS_FULL);
        if (water.solved()) f.add(Objectives.Fact.WATER_SOLVED);
        if (water.keyTaken()) f.add(Objectives.Fact.KEY_TAKEN);
        if (safe.isOpen()) f.add(Objectives.Fact.SAFE_OPEN);
        if (pegs.solved()) f.add(Objectives.Fact.VAULT_SOLVED);
        if (picture.solved()) f.add(Objectives.Fact.FRAME_WHOLE);
        return f;
    }
}
