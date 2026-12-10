package game.save;

import game.engine.ClueTracker;
import game.engine.FragmentDelivery;
import game.entity.Player;
import game.items.Fragments;
import game.items.Inventory;
import game.items.Item;
import game.items.Items;
import game.puzzle.Interactions;
import game.puzzle.MirrorPuzzle;
import game.puzzle.SafePuzzle;
import game.puzzle.WaterPuzzle;
import game.puzzle.dots.Board;
import game.puzzle.dots.Move;
import game.puzzle.dots.PegPuzzle;
import game.puzzle.dots.Solver;
import game.puzzle.radio.Radio;
import game.story.Objectives;
import game.story.Part;
import game.world.Door;
import game.world.World;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * What a save holds of the house, the bag and the notebook, as plain text entries, and putting it back into a new game.
 * What was done is done again through the same rules the player uses (the radio is tuned, the three things go back on the
 * mirror ...), so the bag, the doors and the puzzles always agree with each other.
 *
 * COMPOSITION: HAS (shares) the things the Session owns.
 * ABSTRACTION: Session only says write or read; this class alone knows what is in a save.
 * DSA: lists are comma-separated text; the clues keep their order, so each room ends up with its latest one.
 */
public final class Progress {
    private static final Item[] MIRROR_THINGS = {Items.HAIR_TIE, Items.ID_CARD, Items.SHOES};
    private static final String[] MIRROR_SPOTS = {"hairtie_spot", "id_spot", "shoes_spot"};

    private final World world;
    private final Player player;
    private final Inventory inv;
    private final Interactions rules;
    private final Radio radio;
    private final MirrorPuzzle mirror;
    private final WaterPuzzle water;
    private final SafePuzzle safe;
    private final PegPuzzle pegs;
    private final FragmentDelivery delivery;
    private final Objectives objectives;
    private final ClueTracker clues;

    public Progress(World world, Player player, Inventory inv, Interactions rules, Radio radio, MirrorPuzzle mirror, WaterPuzzle water,
             SafePuzzle safe, PegPuzzle pegs, FragmentDelivery delivery, Objectives objectives, ClueTracker clues) {
        this.world = world; this.player = player; this.inv = inv; this.rules = rules; this.radio = radio; this.mirror = mirror;
        this.water = water; this.safe = safe; this.pegs = pegs; this.delivery = delivery; this.objectives = objectives; this.clues = clues;
    }

    // ------------------------------------------------------------------ writing
    public void write(Properties p) {
        p.setProperty("room", world.getCurrent().getId());
        p.setProperty("x", String.valueOf(player.getX()));
        p.setProperty("y", String.valueOf(player.getY()));
        List<String> bag = new ArrayList<>(), doors = new ArrayList<>();
        for (Item it : inv.items()) bag.add(it.id);
        for (String id : world.roomIds())
            for (Door d : world.getRoom(id).getDoors()) if (!d.isLocked()) doors.add(id + ">" + d.getTargetRoomId());
        p.setProperty("bag", String.join(",", bag));
        p.setProperty("doors", String.join(",", doors));
        p.setProperty("radio", String.valueOf(radio.progress()));
        p.setProperty("mirror.seen", String.valueOf(rules.mirrorUsed()));
        p.setProperty("mirror.placed", String.valueOf(mirror.mask()));
        p.setProperty("table.free", String.valueOf(rules.tableFree()));
        p.setProperty("water", water.started() ? water.level(0) + "," + water.level(1) + "," + water.level(2) : "");
        p.setProperty("water.solved", String.valueOf(water.solved()));
        p.setProperty("water.keyTaken", String.valueOf(water.keyTaken()));
        p.setProperty("water.keyChair", String.valueOf(water.keyChair()));          // the kitchen chair the key fell onto
        p.setProperty("safe.open", String.valueOf(safe.isOpen()));
        p.setProperty("pegs", String.valueOf(pegs.board().encode()));
        p.setProperty("visited", String.join(",", objectives.visited()));
        p.setProperty("clues", clues.saved());
    }

    // ------------------------------------------------------------------ reading (into a new game)
    /** The house as it was left, the bag, the notebook, and the MC where they stood. */
    public void readHouse(Properties p) {
        List<String> bag = list(p, "bag");
        for (int i = 0; i < number(p, "radio"); i++) { radio.use("dial", String.valueOf(Radio.SECRET[i])); radio.use("knob", ""); }
        if (yes(p, "mirror.seen")) {
            rules.use("mirror", null);
            for (int i = 0; i < MIRROR_THINGS.length; i++) {
                int patch = mirror.patchFor(MIRROR_THINGS[i]);
                boolean placed = (number(p, "mirror.placed") & 1 << patch) != 0;
                if (placed || bag.contains(MIRROR_THINGS[i].id)) rules.use(MIRROR_SPOTS[i], null);
                if (placed) rules.placeOnMirror(MIRROR_THINGS[i], patch);
            }
        }
        if (yes(p, "table.free")) rules.use(Interactions.TABLE, Fragments.ITEMS[Fragments.MIRROR]);
        List<String> levels = list(p, "water");
        if (!levels.isEmpty() || bag.contains(Items.CUP.id) || bag.contains(Items.CUP_WATER.id)) rules.use("dishes", null);
        if (!levels.isEmpty()) {
            rules.use(Interactions.TABLE, Items.CUP_WATER);                       // the glass is poured in: the puzzle begins
            water.setLevels(Integer.parseInt(levels.get(0)), Integer.parseInt(levels.get(1)), Integer.parseInt(levels.get(2)), yes(p, "water.solved"));
            int chair = Integer.parseInt(p.getProperty("water.keyChair", "-1"));
            if (chair >= 0) water.dropKey(chair);                                   // still lying on the chair it fell onto
            if (yes(p, "water.keyTaken")) water.takeKey();
        }
        if (bag.contains(Items.CODE_PAPER.id) || yes(p, "safe.open")) rules.use("cabinet", null);
        if (yes(p, "safe.open")) safe.tryCode(SafePuzzle.CODE);
        if (number(p, "pegs") == Board.goalState()) {
            for (Move m : new Solver().solve(Board.startState())) pegs.rotate(m.hub(), m instanceof Move.RotateCW);
        } else pegs.board().decode(number(p, "pegs"));
        List<String> open = list(p, "doors");
        for (String id : world.roomIds())
            for (Door d : world.getRoom(id).getDoors()) if (open.contains(id + ">" + d.getTargetRoomId())) d.unlock();

        emptyBag();                                                              // then exactly what was carried, in its order
        for (String id : bag) {
            Item it = item(id);
            int piece = Fragments.indexOf(id);
            if (piece < 0) inv.add(it);
            else {
                delivery.book().claim(piece);
                inv.add(Fragments.item(piece, delivery.book().nextNumber()));
            }
        }
        for (String id : list(p, "visited")) objectives.firstVisit(id);
        clues.restore(p.getProperty("clues", ""), objectives);
        place(p);
    }

    /** A part after the house: the MC, what is carried besides the glass, and the pieces of glass that part starts with. */
    public void readLater(Properties p, Part part) {
        emptyBag();
        for (String id : list(p, "bag")) if (Fragments.indexOf(id) < 0) inv.add(item(id));
        for (int k = 0; k < part.fragmentsFound(); k++) {
            int piece = Part.FRAGMENT_ORDER[k];
            delivery.book().claim(piece);
            int number = delivery.book().nextNumber();
            if (k < part.fragmentsHeld()) inv.add(Fragments.item(piece, number));
        }
        place(p);
    }

    private void place(Properties p) {
        String room = p.getProperty("room", "");
        if (world.getRoom(room) == null) throw new IllegalArgumentException("no such room: " + room);
        world.enterAt(room, player, number(p, "x"), number(p, "y"));
    }

    private void emptyBag() {
        for (Item it : new ArrayList<>(inv.items())) inv.remove(it.id);
    }

    private static Item item(String id) {
        Item it = Items.byId(id);
        if (it == null) throw new IllegalArgumentException("no such item: " + id);
        return it;
    }

    private static int number(Properties p, String key) { return Integer.parseInt(p.getProperty(key, "0")); }
    private static boolean yes(Properties p, String key) { return Boolean.parseBoolean(p.getProperty(key)); }

    /** A comma-separated entry as a list (empty when there is nothing in it). */
    public static List<String> list(Properties p, String key) {
        List<String> out = new ArrayList<>();
        for (String s : p.getProperty(key, "").split(",")) if (!s.isEmpty()) out.add(s);
        return out;
    }
}
