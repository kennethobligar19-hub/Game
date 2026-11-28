package tuktok.model;

import java.util.HashMap;
import java.util.Map;

/** Registry of every item in the game. */
public final class Items {
    private static final Map<String, Item> ALL = new HashMap<>();
    private static void reg(String id, String name, String desc) { ALL.put(id, new Item(id, name, desc)); }
    static {
        reg("photo1", "Photo scrap (left)", "A torn piece of a family photograph.");
        reg("photo2", "Photo scrap (middle)", "A torn piece of a family photograph.");
        reg("photo3", "Photo scrap (right)", "A torn piece of a family photograph.");
        reg("tape1", "Tape segment 1", "A cut piece of cassette tape, marked 00:12.");
        reg("tape2", "Tape segment 2", "A cut piece of cassette tape, marked 01:03.");
        reg("tape3", "Tape segment 3", "A cut piece of cassette tape, marked 02:10.");
        reg("handh", "Hour hand", "A brass hour hand from the grandfather clock.");
        reg("handm", "Minute hand", "A thin minute hand from the grandfather clock.");
        reg("key", "Brass key", "Taped behind the TV. It has a paper tag: 'Office'.");
        reg("note", "Handwritten note", "A note in Papa's handwriting.");
        reg("cabkey", "Cabinet key", "A small silver key from a hidden compartment.");
        reg("doc1", "Torn document (A)", "A ripped page from a logbook.");
        reg("doc2", "Torn document (B)", "A ripped page from a logbook.");
        reg("doc3", "Torn document (C)", "A ripped page from a logbook.");
        reg("toy", "Wooden toy", "My old wooden toy. One ear is chewed.");
        reg("jacket", "Papa's jacket", "It still smells like rain.");
        reg("brokenphoto", "Cracked photograph", "A glass frame, cracked right across Papa's face.");
        reg("letter", "Mama's letter", "A folded note in Mama's handwriting. Open the Clues tab to read it.");
        reg("chasekey", "Rusted key", "It fits the door that is blocking the way.");
    }
    private Items() {}
    public static Item get(String id) {
        Item i = ALL.get(id);
        if (i == null) throw new IllegalArgumentException("Unknown item " + id);
        return i;
    }
}
