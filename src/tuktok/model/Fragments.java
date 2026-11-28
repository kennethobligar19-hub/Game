package tuktok.model;

/** The six memory fragments. */
public final class Fragments {
    private Fragments() {}
    public static final MemoryFragment[] ALL = {
        new MemoryFragment(1, 1, "Papa Lifts Me", "Years before",
            "Papa lifted me onto his shoulders and spun until the whole living room blurred. Mama scolded us both, laughing. His jacket smelled like rain."),
        new MemoryFragment(2, 2, "Sunday Table", "Months before",
            "Sunday dinner. Papa told the joke he always told badly. Mama pretended not to laugh. Nobody looked at the window."),
        new MemoryFragment(3, 4, "Mama's Whisper", "Days before",
            "Mama, whispering to the cassette recorder because she was too afraid to say it out loud: someone keeps leaving notes at our door."),
        new MemoryFragment(4, 3, "The Folder", "Weeks before",
            "Papa, kneeling by the desk, hiding papers under a floorboard. 'If anything happens, keep these safe. I never did what they say I did.'"),
        new MemoryFragment(5, 5, "Behind the Door", "The night, before the knock",
            "I hid in the closet with my toy. Through the slats: Papa kneeling, a finger to his lips. 'Stay quiet. I will be right back.'"),
        new MemoryFragment(6, 6, "The Last Knock", "The night, after the knock",
            "Three knocks. Mama begging, 'He is not what you think.' Papa stepping forward, hands open. Then two loud sounds, and a silence that never ended.")
    };
    public static MemoryFragment get(int id) { return ALL[id - 1]; }
}
