package game.engine;

import game.puzzle.Fragments;
import game.puzzle.Interactions;
import game.puzzle.Inventory;
import game.puzzle.Item;
import game.puzzle.Items;
import game.puzzle.MirrorPuzzle;
import game.puzzle.SafePuzzle;
import game.puzzle.WaterPuzzle;
import game.puzzle.dots.PegPuzzle;
import game.puzzle.radio.Radio;
import game.rooms.FathersOffice;
import game.rooms.LivingRoom;
import game.story.Objectives;
import game.story.scenes.Prologue;
import game.entity.Player;
import game.world.Door;
import game.world.Room;
import game.world.World;
import java.awt.Rectangle;
import java.util.Set;

/**
 * Continue, the Past part: each puzzle step the save says was done is played again, in the order the house allows them, through the
 * same rules the player uses (the radio is tuned, the fragment is used on the doors, the water is poured ...), so the bag, the doors
 * and the puzzles always agree with each other. Then the MC stands where they were.
 * COMPOSITION: HAS (shares) the Past world, the bag and the puzzles Session owns.
 * ABSTRACTION: Session says "replay this save"; only this class knows the order of the steps.
 * DSA: the steps are an EnumSet of facts tested in a fixed order (a hand-made topological order of what unlocks what).
 */
final class PastReplay {
    private final World past;
    private final Player player;
    private final Inventory inv;
    private final Interactions rules;
    private final Radio radio;
    private final MirrorPuzzle mirror;
    private final WaterPuzzle water;
    private final SafePuzzle safe;
    private final PegPuzzle pegs;
    private final Fragments fragments;

    PastReplay(World past, Player player, Inventory inv, Interactions rules, Radio radio, MirrorPuzzle mirror,
               WaterPuzzle water, SafePuzzle safe, PegPuzzle pegs, Fragments fragments) {
        this.past = past; this.player = player; this.inv = inv; this.rules = rules; this.radio = radio;
        this.mirror = mirror; this.water = water; this.safe = safe; this.pegs = pegs; this.fragments = fragments;
    }

    void replay(SaveGame s) {
        Set<Objectives.Fact> f = s.facts;
        Room living = past.getRoom(LivingRoom.ID);
        Item radioPiece = Fragments.ITEMS[Fragments.RADIO], mirrorPiece = Fragments.ITEMS[Fragments.MIRROR];
        Item[] mirrorItems = {Items.HAIR_TIE, Items.ID_CARD, Items.SHOES};
        if (f.contains(Objectives.Fact.RADIO_SOLVED)) {
            for (int stop : Radio.SECRET) { radio.use("dial", "" + stop); radio.use("knob", ""); }
            deliverFragments();
        }
        if (f.contains(Objectives.Fact.DOORS_FREE))
            for (Door d : living.getDoors()) if (radioPiece.id.equals(d.getLockItem())) rules.door(d, radioPiece);
        if (f.contains(Objectives.Fact.MIRROR_SEEN)) rules.use("mirror", null);
        if (f.contains(Objectives.Fact.MIRROR_ITEMS)) for (String spot : new String[]{"hairtie_spot", "id_spot", "shoes_spot"}) rules.use(spot, null);
        if (f.contains(Objectives.Fact.MIRROR_SOLVED)) {
            for (Item it : mirrorItems) rules.placeOnMirror(it, mirror.patchFor(it));
            deliverFragments();
        }
        if (f.contains(Objectives.Fact.TABLE_FREE)) rules.use(Interactions.TABLE, mirrorPiece);
        if (f.contains(Objectives.Fact.HAS_GLASS)) rules.use("dishes", null);
        if (f.contains(Objectives.Fact.GLASS_FULL)) rules.use("sink", Items.CUP);
        if (f.contains(Objectives.Fact.WATER_SOLVED)) {
            rules.use(Interactions.TABLE, Items.CUP_WATER);
            for (int[] p : WaterPuzzle.solution()) water.pour(p[0], p[1]);
        }
        if (f.contains(Objectives.Fact.KEY_TAKEN)) { water.takeKey(); inv.add(Items.OFFICE_KEY); }
        if (f.contains(Objectives.Fact.OFFICE_OPEN)) rules.door(living.doorTo(FathersOffice.ID), Items.OFFICE_KEY);
        if (f.contains(Objectives.Fact.SAFE_OPEN)) { rules.use("cabinet", null); safe.tryCode(SafePuzzle.CODE); }
        inv.deselect();
    }

    /** The MC goes where the save says (or to the old clock when that spot is blocked or unknown). */
    void place(SaveGame s) {
        Room r = s.room == null ? null : past.getRoom(s.room);
        if (r != null && !r.isBlocked(new Rectangle(s.x, s.y, 10, 10))) past.enterAt(s.room, player, s.x, s.y);
        else past.enterAt(LivingRoom.ID, player, Prologue.FALL_X, Prologue.FALL_Y);
    }

    /** The fragments of the puzzles solved so far go straight into the bag, numbered in order (no animation: a loaded game). */
    private void deliverFragments() {
        for (int i : fragments.newlyEarned(mirror, radio, pegs, false)) inv.add(Fragments.item(i, fragments.nextNumber()));
    }
}
