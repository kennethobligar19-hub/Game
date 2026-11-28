package tuktok.model;

/**
 * One recovered memory. Natural ordering is CHRONOLOGICAL (when it happened), which differs from the
 * order in which the player finds them, so the final reconstruction has to be sorted by the player.
 */
public final class MemoryFragment implements Comparable<MemoryFragment> {
    private final int id, chrono;
    private final String title, timeHint, text;

    public MemoryFragment(int id, int chrono, String title, String timeHint, String text) {
        this.id = id; this.chrono = chrono; this.title = title; this.timeHint = timeHint; this.text = text;
    }
    public int id() { return id; }
    public int chrono() { return chrono; }
    public String title() { return title; }
    public String timeHint() { return timeHint; }
    public String text() { return text; }
    @Override public int compareTo(MemoryFragment o) { return Integer.compare(chrono, o.chrono); }
}
