package game.puzzle;

/**
 * Every item in the game. Add new ones here (and an icon sprite). Each has a description (what it is, what it is for) and, if it
 * points somewhere, a clue given once when it comes into the bag. STORY: the words are placeholders.
 */
public final class Items {
    private Items() {}
    /** The clue of the hair tie, the ID and the shoes: all three go back to the mirror. */
    private static final String MIRROR_WAITS = "The fogged mirror is still waiting for what it showed you.";

    public static final Item CUP = new Item("cup", "Empty glass", "i_cup", false,
        "An empty drinking glass from the drawer. It can carry water.",
        "An empty glass wants filling. Where does water run in a kitchen?");
    public static final Item CUP_WATER = new Item("cup_water", "Glass of water", "i_cup_water", false,
        "A glass full of water. Something in the kitchen is thirsty for it.",
        "Water for the table. Is there anything on it that holds water?");
    public static final Item CODE_PAPER = new Item("codepaper", "Crumpled paper", "i_note", true,
        "Tatay's handwriting: numbers, scribbled and crossed out. Click it to read.",
        "Numbers want a lock. What in Tatay's office is shut tight?");
    /** The three things of the MC that the bathroom mirror asks for (the tie from the topknot, the ID from the chest, the shoes). */
    public static final Item HAIR_TIE = new Item("hairtie", "Hair tie", "i_hairtie", false,
        "My blue hair tie. The mirror showed my head without it.", MIRROR_WAITS);
    public static final Item ID_CARD = new Item("idcard", "ID", "i_id", false,
        "My ID on its strap. The mirror showed my chest without it.", MIRROR_WAITS);
    public static final Item SHOES = new Item("shoes", "Shoes", "i_shoes", false,
        "My old black shoes. The mirror showed my feet without them.", MIRROR_WAITS);

    /** The item with this id (a memory fragment too), or null: a save keeps only the ids. */
    public static Item byId(String id) {
        for (Item i : new Item[]{CUP, CUP_WATER, CODE_PAPER, HAIR_TIE, ID_CARD, SHOES, OFFICE_KEY}) if (i.id.equals(id)) return i;
        int piece = Fragments.indexOf(id);
        return piece < 0 ? null : Fragments.ITEMS[piece];
    }

    public static final Item OFFICE_KEY = new Item("officekey", "Office key", "i_key", false,
        "A small brass key from the pitcher. Select it, then press E on a locked door.",
        "Tatay always kept one door locked. Where we sat together, look up the east wall.");
}
