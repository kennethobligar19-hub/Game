package tuktok.model;

/** The six memory fragments: id and when it happened (1 = earliest). The words are in en.properties. */
public final class Fragments {
    private Fragments() {}
    public static final MemoryFragment[] ALL = {
        new MemoryFragment(1, 1),   // Papa Lifts Me      - years before
        new MemoryFragment(2, 2),   // Sunday Table       - months before
        new MemoryFragment(3, 4),   // Mama's Whisper     - days before
        new MemoryFragment(4, 3),   // The Folder         - weeks before
        new MemoryFragment(5, 5),   // Behind the Door    - the night, before the knock
        new MemoryFragment(6, 6)    // The Last Knock     - the night, after the knock
    };
    public static MemoryFragment get(int id) { return ALL[id - 1]; }
}
