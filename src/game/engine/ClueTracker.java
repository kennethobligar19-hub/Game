package game.engine;

import game.puzzle.Fragments;
import game.puzzle.Inventory;
import game.puzzle.Item;
import game.puzzle.Items;
import game.story.Objectives;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * A new item in the bag with a clue (a riddle about where to go next): the room it was found in keeps the clue, for the
 * notebook and the goal line (Objectives.clue). Nothing pops up for it.
 * ENCAPSULATION: what was clued is private; Session only calls update().
 * DSA: a Set of item ids already clued (once each), and a Map from an item to the fact that makes its clue old news.
 */
final class ClueTracker {
    /** What each item's clue points to: once that fact is reached the clue is old news (Objectives.clue). */
    private static final Map<String, Objectives.Fact> ENDS = Map.of(
        Items.CUP.id, Objectives.Fact.GLASS_FULL, Items.CUP_WATER.id, Objectives.Fact.WATER_SOLVED,
        Items.CODE_PAPER.id, Objectives.Fact.SAFE_OPEN, Items.OFFICE_KEY.id, Objectives.Fact.OFFICE_OPEN,
        Items.HAIR_TIE.id, Objectives.Fact.MIRROR_SOLVED, Items.ID_CARD.id, Objectives.Fact.MIRROR_SOLVED, Items.SHOES.id, Objectives.Fact.MIRROR_SOLVED,
        Fragments.ITEMS[Fragments.MIRROR].id, Objectives.Fact.TABLE_FREE, Fragments.ITEMS[Fragments.RADIO].id, Objectives.Fact.DOORS_FREE);

    private final Set<String> clued = new HashSet<>();

    /** Looks at the bag: a new item's clue is noted on `roomId`'s page of the notebook (once). */
    void update(Inventory inv, Objectives objectives, String roomId) {
        for (Item it : inv.items())
            if (clued.add(it.id) && it.clue != null) objectives.clue(roomId, it.clue, ENDS.get(it.id));
    }
}
