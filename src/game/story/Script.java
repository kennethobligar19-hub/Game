package game.story;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The script: every line the MC, Mama and Papa say lives in res/script/script.txt, one per row ("ID | Speaker | Line | When | Next"),
 * so the story is written in one place. The code only asks for a line by its ID (like Images for pictures and Sound for sounds).
 * A missing ID gives "[ID]" on screen, so the game never breaks and the test finds the gap.
 *
 * ENCAPSULATION: the table is private and read once; callers get immutable Line objects.
 * ABSTRACTION: "the line called X" (text, line, beat); the file format is known only here.
 * DSA: a LinkedHashMap ID -> Line in file order; a beat follows the Next links like a linked list, with a HashSet so a loop ends it.
 */
public final class Script {
    /** Who speaks. The MC is shown as a thought (no name), the parents with their name; null speaker = a plain game message. */
    public static final String MC = "MC", MAMA = "Mama", PAPA = "Papa";
    /** The MC's own shadow (the end of the boss fight) and the stranger at the door (story/scenes/ThatNight): named, quoted, like the parents. */
    public static final String SHADOW = "Shadow", STRANGER = "Stranger";
    private static final String FILE = System.getProperty("script.file", "res/script/script.txt");
    private static final List<String> PROBLEMS = new ArrayList<>();   // before LINES: load() fills it
    private static final Map<String, Line> LINES = load();

    private Script() { }

    /** One line of the script. speaker is null for a game message ("Memory fragment 2 of 4 is in your bag."). */
    public static final class Line {
        private final String id;
        private final String speaker;
        private final String text;
        private final String next;
        public Line(String id, String speaker, String text, String next) { this.id = id; this.speaker = speaker; this.text = text; this.next = next; }
        public String id() { return id; }
        public String speaker() { return speaker; }
        public String text() { return text; }
        public String next() { return next; }
        /** A game message with no speaker (not from the script). */
        public static Line plain(String text) { return new Line(null, null, text, null); }
        /** The same line with `key` (like "{n}") filled in. */
        public Line fill(String key, Object value) { return new Line(id, speaker, text.replace(key, String.valueOf(value)), next); }
        public boolean isMc() { return MC.equals(speaker); }
        public boolean isParent() { return MAMA.equals(speaker) || PAPA.equals(speaker); }
        /** Someone who speaks out loud with a name tab: a parent, the shadow or the stranger. */
        public boolean isNamed() { return isParent() || SHADOW.equals(speaker) || STRANGER.equals(speaker); }
        /** The name on the tab: the stranger's is not known. */
        public String shownName() { return STRANGER.equals(speaker) ? "???" : speaker; }
    }

    /** The line called `id`; a missing one shows as "[id]". */
    public static Line line(String id) {
        Line l = LINES.get(id);
        return l != null ? l : new Line(id, MC, "[" + id + "]", null);
    }
    /** Only the words of the line called `id`. */
    public static String text(String id) { return line(id).text(); }

    /** The line called `id` and every line after it by Next, in order (a loop in the file stops at the first repeat). */
    public static List<Line> beat(String id) {
        List<Line> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String at = id; at != null && seen.add(at); at = LINES.containsKey(at) ? LINES.get(at).next() : null) out.add(line(at));
        return out;
    }

    /** The IDs that start with `prefix`, sorted (the whispers of one phase: "WHISPER_2_"). */
    public static List<String> ids(String prefix) {
        List<String> out = new ArrayList<>();
        for (String id : LINES.keySet()) if (id.startsWith(prefix)) out.add(id);
        Collections.sort(out);
        return out;
    }

    /** Every line, in file order (for the test). */
    public static Collection<Line> all() { return Collections.unmodifiableCollection(LINES.values()); }

    /** A row that repeats an ID is reported here (for the test), the first one wins. */
    public static List<String> problems() { return Collections.unmodifiableList(PROBLEMS); }

    private static Map<String, Line> load() {
        Map<String, Line> m = new LinkedHashMap<>();
        List<String> rows;
        try { rows = Files.readAllLines(Path.of(FILE), StandardCharsets.UTF_8); }
        catch (IOException e) { return m; }                               // no file: every line shows as [ID]
        for (String row : rows) {
            if (row.isBlank() || row.trim().startsWith("#")) continue;
            String[] c = row.split("\\|", -1);
            if (c.length < 3) { problem("too few columns: " + row.trim()); continue; }
            String id = c[0].trim(), next = c.length > 4 && !c[4].isBlank() ? c[4].trim() : null;
            if (m.containsKey(id)) { problem("the ID " + id + " is used twice"); continue; }
            m.put(id, new Line(id, c[1].trim(), c[2].trim(), next));
        }
        return m;
    }
    private static void problem(String p) { PROBLEMS.add(p); }
}
