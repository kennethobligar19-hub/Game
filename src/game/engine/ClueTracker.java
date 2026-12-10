package game.engine;

import game.items.Fragments;
import game.items.Inventory;
import game.items.Item;
import game.items.Items;
import game.story.Objectives;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A new item in the bag with a clue (a riddle about where to go next): the room it was found in keeps the clue, for the
 * notebook and the goal line (Objectives.clue). Nothing pops up for it.
 * ENCAPSULATION: what was clued is private; Session only calls update().
 * DSA: a LinkedHashMap from each item already clued (once each) to the room it was found in, in the order they were found
 * (a save keeps it); and a Map from an item to the fact that makes its clue old news.
 */
public final class ClueTracker {
    /** What each item's clue points to: once that fact is reached the clue is old news (Objectives.clue). */
    private static final Map<String, Objectives.Fact> ENDS = Map.of(
        Items.CUP.id, Objectives.Fact.GLASS_FULL, Items.CUP_WATER.id, Objectives.Fact.WATER_SOLVED,
        Items.CODE_PAPER.id, Objectives.Fact.SAFE_OPEN, Items.OFFICE_KEY.id, Objectives.Fact.OFFICE_OPEN,
        Items.HAIR_TIE.id, Objectives.Fact.MIRROR_SOLVED, Items.ID_CARD.id, Objectives.Fact.MIRROR_SOLVED, Items.SHOES.id, Objectives.Fact.MIRROR_SOLVED,
        Fragments.ITEMS[Fragments.MIRROR].id, Objectives.Fact.TABLE_FREE, Fragments.ITEMS[Fragments.RADIO].id, Objectives.Fact.DOORS_FREE);

    private final Map<String, String> clued = new LinkedHashMap<>();     // item id -> room id

    /** Looks at the bag: a new item's clue is noted on `roomId`'s page of the notebook (once). */
    void update(Inventory inv, Objectives objectives, String roomId) {
        for (Item it : inv.items()) note(it, objectives, roomId);
    }

    private void note(Item it, Objectives objectives, String roomId) {
        if (clued.putIfAbsent(it.id, roomId) == null && it.clue != null) objectives.clue(roomId, it.clue, ENDS.get(it.id));
    }

    /** For a save: "item:room" for each item seen, in order, separated by commas. */
    public String saved() {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, String> e : clued.entrySet()) out.add(e.getKey() + ":" + e.getValue());
        return String.join(",", out);
    }

    /** A loaded game: the same clues in the same rooms. */
    public void restore(String saved, Objectives objectives) {
        for (String entry : saved.split(",")) {
            String[] pair = entry.split(":");
            Item it = pair.length == 2 ? Items.byId(pair[0]) : null;
            if (it != null) note(it, objectives, pair[1]);
        }
    }
}
