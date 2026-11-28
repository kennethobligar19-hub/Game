package tuktok.model;

import tuktok.core.Text;

/**
 * One recovered memory. Natural ordering is CHRONOLOGICAL (when it happened), which differs from the
 * order in which the player finds them, so the final reconstruction has to be sorted by the player.
 * The words live in en.properties as frag.N.title, frag.N.time and frag.N.text.
 */
public final class MemoryFragment implements Comparable<MemoryFragment> {
    private final int id, chrono;

    public MemoryFragment(int id, int chrono) { this.id = id; this.chrono = chrono; }
    public int id() { return id; }
    public int chrono() { return chrono; }
    public String title() { return Text.get("frag." + id + ".title"); }
    /** When it happened ("Years before" ... "The night, after the knock"). Only shown once the night is reconstructed. */
    public String timeHint() { return Text.get("frag." + id + ".time"); }
    public String text() { return Text.get("frag." + id + ".text"); }
    @Override public int compareTo(MemoryFragment o) { return Integer.compare(chrono, o.chrono); }
}
