package tuktok.model;

import java.util.HashMap;
import java.util.Map;

/** Registry of every item in the game. Names and descriptions are in en.properties. */
public final class Items {
    private static final Map<String, Item> ALL = new HashMap<>();
    private static final String[] IDS = {"photo1", "photo2", "photo3", "tape1", "tape2", "tape3", "handh", "handm", "key", "note",
            "cabkey", "doc1", "doc2", "doc3", "toy", "jacket", "brokenphoto", "letter", "chasekey", "payslip"};
    static {
        for (String id : IDS) ALL.put(id, new Item(id));
    }
    private Items() {}
    public static Item get(String id) {
        Item i = ALL.get(id);
        if (i == null) throw new IllegalArgumentException("Unknown item " + id);
        return i;
    }
    /** Every item id (for tests). */
    public static String[] ids() { return IDS.clone(); }
}
