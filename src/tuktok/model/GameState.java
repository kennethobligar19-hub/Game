package tuktok.model;

import java.util.*;

/** All mutable story progress. Fields are private; everything goes through intention-revealing methods. */
public class GameState {
    private final Set<String> flags = new LinkedHashSet<>();
    private final Map<String, Item> inventory = new LinkedHashMap<>();
    private final List<MemoryFragment> fragments = new ArrayList<>();
    private final List<String> clues = new ArrayList<>();
    private long seed = new Random().nextLong();   // every new game shuffles its own puzzle details
    private int chapter = 0;                    // 0 = present-day prologue, 1..7 = the remembered house and beyond
    private String room = "p_entry";
    private double px = 3 * 16 + 4, py = 2 * 16 + 8;
    private double playTime;                    // seconds played (the speedrun timer)

    // ---- per-game randomness -------------------------------------------------------------------
    public long seed() { return seed; }
    public void setSeed(long s) { seed = s; }
    /** A repeatable random stream for one purpose, so the same game always rebuilds the same puzzles. */
    public Random rng(String salt) { return new Random(seed * 31L + salt.hashCode()); }
    private static final int[][] KNOCKS = {{11, 15}, {11, 20}, {11, 35}, {11, 40}, {11, 50}, {10, 40}, {10, 55}};
    public int knockHour() { return KNOCKS[rng("knock").nextInt(KNOCKS.length)][0]; }
    public int knockMinute() { return KNOCKS[rng("knock").nextInt(KNOCKS.length)][1]; }
    public String knockText() { return knockHour() + ":" + String.format("%02d", knockMinute()); }
    private int month() { return 1 + rng("date").nextInt(12); }
    private int day() { Random r = rng("date"); r.nextInt(12); return 1 + r.nextInt(28); }
    public String dateText() { return String.format("%02d-%02d", month(), day()); }
    public String dateCode() { return String.format("%02d%02d", month(), day()); }
    /** The computer's password is either the family date or the time of the knock. */
    public boolean pcByTime() { return rng("pc").nextBoolean(); }
    public String pcCode() { return pcByTime() ? String.format("%02d%02d", knockHour(), knockMinute()) : dateCode(); }
    public String pcHint() { return pcByTime() ? tuktok.core.Text.get("pc.hint.time") : tuktok.core.Text.get("pc.hint.date"); }

    // flags
    public boolean has(String f) { return flags.contains(f); }
    public void set(String f) { flags.add(f); }
    public void clear(String f) { flags.remove(f); }
    public Set<String> flags() { return Collections.unmodifiableSet(flags); }
    // items
    public boolean hasItem(String id) { return inventory.containsKey(id); }
    public void addItem(Item i) { inventory.put(i.id(), i); }
    public void removeItem(String id) { inventory.remove(id); }
    public Collection<Item> items() { return Collections.unmodifiableCollection(inventory.values()); }
    public int countItems(String... ids) { int n = 0; for (String s : ids) if (hasItem(s)) n++; return n; }
    // fragments
    public void addFragment(MemoryFragment f) { if (!hasFragment(f.id())) fragments.add(f); }
    public boolean hasFragment(int id) { for (MemoryFragment f : fragments) if (f.id() == id) return true; return false; }
    public List<MemoryFragment> fragments() { return Collections.unmodifiableList(fragments); }
    // clues
    public void addClue(String c) { if (!clues.contains(c)) clues.add(c); }
    public List<String> clues() { return Collections.unmodifiableList(clues); }
    // position & chapter
    public int chapter() { return chapter; }
    public void setChapter(int c) { chapter = c; }
    public String room() { return room; }
    public double px() { return px; }
    public double py() { return py; }
    public void place(String room, double px, double py) { this.room = room; this.px = px; this.py = py; }

    // play time
    public double playTime() { return playTime; }
    public void addTime(double dt) { playTime += dt; }
    /** "12:34.5", or "1:02:03.4" after an hour. */
    public static String clock(double seconds) {
        int tenths = (int) (seconds * 10), h = tenths / 36000, m = tenths / 600 % 60, sec = tenths / 10 % 60, t = tenths % 10;
        return h > 0 ? String.format("%d:%02d:%02d.%d", h, m, sec, t) : String.format("%d:%02d.%d", m, sec, t);
    }

    // persistence helpers
    public Properties toProperties() {
        Properties p = new Properties();
        p.setProperty("seed", String.valueOf(seed));
        p.setProperty("chapter", String.valueOf(chapter));
        p.setProperty("room", room);
        p.setProperty("px", String.valueOf(px));
        p.setProperty("py", String.valueOf(py));
        p.setProperty("flags", String.join(",", flags));
        p.setProperty("items", String.join(",", inventory.keySet()));
        StringBuilder fr = new StringBuilder();
        for (MemoryFragment f : fragments) fr.append(fr.length() > 0 ? "," : "").append(f.id());
        p.setProperty("fragments", fr.toString());
        p.setProperty("clues", String.join("|", clues));
        p.setProperty("time", String.valueOf(playTime));
        return p;
    }
    public static GameState fromProperties(Properties p) {
        GameState s = new GameState();
        s.seed = Long.parseLong(p.getProperty("seed", "0"));
        s.chapter = Integer.parseInt(p.getProperty("chapter", "0"));
        s.room = p.getProperty("room", "p_entry");
        s.px = Double.parseDouble(p.getProperty("px", "52"));
        s.py = Double.parseDouble(p.getProperty("py", "40"));
        for (String f : p.getProperty("flags", "").split(",")) if (!f.isEmpty()) s.flags.add(f);
        for (String i : p.getProperty("items", "").split(",")) if (!i.isEmpty()) s.addItem(Items.get(i));
        for (String f : p.getProperty("fragments", "").split(",")) if (!f.isEmpty()) s.addFragment(Fragments.get(Integer.parseInt(f)));
        for (String c : p.getProperty("clues", "").split("\\|")) if (!c.isEmpty()) s.clues.add(c);
        s.playTime = Double.parseDouble(p.getProperty("time", "0"));       // older saves have no time: start at zero
        return s;
    }
}
