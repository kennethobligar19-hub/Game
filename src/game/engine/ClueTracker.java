package game.engine;

import game.puzzle.Fragments;
import game.puzzle.Inventory;
import game.puzzle.Item;
import game.puzzle.Items;
import game.story.Objectives;
import game.ui.hud.DialogueBox;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * A new item in the bag with a clue (a riddle about where to go next): the clue waits until the line on screen has been read
 * (so it never wipes out "Memory fragment 2 of 4 is in your bag."), then shows for longer, in gold. The room it was found in
 * keeps it too, for the notebook and the goal line (Objectives.clue). A waiting clue is never shown over a puzzle screen, and
 * it is dropped if, by the time it would show, its item has been used up or what it points to is done (pouring the glass at
 * once must not bring "Water for the table" up afterwards).
 * ENCAPSULATION: what was clued and what waits are private; Session only calls update() and skip().
 * DSA: a Set of item ids already clued (once each), a FIFO ArrayDeque of the clues waiting for the line on screen to end, a Set of clue words
 * already shown (the hair tie, ID and shoes share one), and a Map from an item to the fact that makes its clue old news.
 */
final class ClueTracker {
    /** What each item's clue points to: once that fact is reached the clue is old news (Objectives.clue). */
    private static final Map<String, Objectives.Fact> ENDS = Map.of(
        Items.CUP.id, Objectives.Fact.GLASS_FULL, Items.CUP_WATER.id, Objectives.Fact.WATER_SOLVED,
        Items.CODE_PAPER.id, Objectives.Fact.SAFE_OPEN, Items.OFFICE_KEY.id, Objectives.Fact.OFFICE_OPEN,
        Items.HAIR_TIE.id, Objectives.Fact.MIRROR_SOLVED, Items.ID_CARD.id, Objectives.Fact.MIRROR_SOLVED, Items.SHOES.id, Objectives.Fact.MIRROR_SOLVED,
        Fragments.ITEMS[Fragments.MIRROR].id, Objectives.Fact.TABLE_FREE, Fragments.ITEMS[Fragments.RADIO].id, Objectives.Fact.DOORS_FREE,
        Fragments.ITEMS[Fragments.HIDDEN].id, Objectives.Fact.FRAME_WHOLE);

    private final Set<String> clued = new HashSet<>();
    private final ArrayDeque<Item> queue = new ArrayDeque<>();
    private final Set<String> said = new HashSet<>();

    /** Looks at the bag: new items with a clue are noted in `roomId`'s notebook page and queued; a queued clue shows when the box is idle and no screen is open. */
    void update(Inventory inv, Objectives objectives, String roomId, DialogueBox box, boolean screenOpen) {
        for (Item it : inv.items())
            if (clued.add(it.id) && it.clue != null) {
                objectives.clue(roomId, it.clue, ENDS.get(it.id));
                if (stillPoints(it, inv, objectives) && said.add(it.clue)) queue.add(it);   // once, and only while it still points somewhere
            }
        for (Iterator<Item> it = queue.iterator(); it.hasNext(); ) if (!stillPoints(it.next(), inv, objectives)) it.remove();
        if (box.idle() && !screenOpen && !queue.isEmpty()) box.clue("Clue: " + queue.poll().clue);
    }

    /** The item is still in the bag and what its clue points to is not done yet. */
    private static boolean stillPoints(Item it, Inventory inv, Objectives objectives) {
        Objectives.Fact until = ENDS.get(it.id);
        return inv.has(it.id) && (until == null || !objectives.reached(until));
    }

    /** Everything in the bag now counts as already clued (the test shortcuts fill the bag; the chase has no time for riddles). */
    void skip(Inventory inv) {
        for (Item it : inv.items()) clued.add(it.id);
        queue.clear();
    }
}
