package game.puzzle;

/** Every item in the game. Add new ones here (and an icon sprite). */
public final class Items {
    private Items() {}
    public static final Item CUP = new Item("cup", "Empty glass", "i_cup");
    public static final Item CUP_WATER = new Item("cup_water", "Glass of water", "i_cup_water");
    public static final Item CODE_PAPER = new Item("codepaper", "Crumpled paper", "i_note", true);
    /** The three things of the MC that the bathroom mirror asks for (the tie from the topknot, the ID from the chest, the shoes). */
    public static final Item HAIR_TIE = new Item("hairtie", "Hair tie", "i_hairtie");
    public static final Item ID_CARD = new Item("idcard", "ID", "i_id");
    public static final Item SHOES = new Item("shoes", "Shoes", "i_shoes");
    public static final Item OFFICE_KEY = new Item("officekey", "Office key", "i_key");
}
