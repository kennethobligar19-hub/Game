package game.engine;

import game.story.Objectives.Fact;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * A save point: where the story is, so Continue on the title menu can start from it after the game was closed.
 * The game saves itself (GameFlow): when it reaches a new stage, and in the Past each time a new step is done (a fact of
 * story/Objectives), always at a calm moment (no puzzle screen, no scene, no fragment flying). Session.savePoint() makes one,
 * Session.restore() plays the game forward to it.
 *
 * The file is plain text (save.txt next to the game, or the path in the system property save.file, which the tests point at a
 * temp file): stage, the facts, the rooms already announced, and in the Past the room and spot the MC stood in. A missing or broken
 * file is simply no save (no Continue), never a crash.
 *
 * ENCAPSULATION: every field is final; the file format is known only to this class (write, load).
 * DSA: the stages are an ordered enum (a later stage is further on); the facts are an EnumSet (a bit set), and isAheadOf is a
 * subset test on them; the rooms are a sorted set, so the file always lists them the same way.
 */
public final class SaveGame {
    /** Where the story is, in the order it is played: a later stage is further on. */
    public enum Stage { PAST, CHASE_1, CHASE_2, CHASE_3, EMPTY_ROOM, BOSS_1, BOSS_2, BOSS_3, HOME }

    public final Stage stage;
    public final Set<Fact> facts;            // the steps done (in the Past: what to play forward)
    public final Set<String> rooms;          // the rooms whose objective was already announced
    public final String room;                // in the Past: the room the MC stood in, and where
    public final int x, y;

    public SaveGame(Stage stage, Set<Fact> facts, Set<String> rooms, String room, int x, int y) {
        this.stage = stage;
        this.facts = Collections.unmodifiableSet(facts.isEmpty() ? EnumSet.noneOf(Fact.class) : EnumSet.copyOf(facts));
        this.rooms = Collections.unmodifiableSet(new TreeSet<>(rooms));
        this.room = room; this.x = x; this.y = y;
    }

    /** Is this further on than `other` (a later stage, or the same stage with a new step done or a new room announced)? */
    public boolean isAheadOf(SaveGame other) {
        if (other == null || stage.compareTo(other.stage) > 0) return true;
        return stage == other.stage && (!other.facts.containsAll(facts) || !other.rooms.containsAll(rooms));
    }

    /** The save file. */
    static Path file() { return Path.of(System.getProperty("save.file", "save.txt")); }

    /** Is there a save to continue from? */
    public static boolean exists() { return load() != null; }

    /** The save on disk, or null when there is none or it cannot be read. */
    public static SaveGame load() {
        Path f = file();
        if (!Files.isRegularFile(f)) return null;
        try (Reader r = Files.newBufferedReader(f)) {
            Properties p = new Properties();
            p.load(r);
            Set<Fact> facts = EnumSet.noneOf(Fact.class);
            for (String s : list(p.getProperty("facts"))) facts.add(Fact.valueOf(s));
            return new SaveGame(Stage.valueOf(p.getProperty("stage")), facts, list(p.getProperty("rooms")),
                    p.getProperty("room"), Integer.parseInt(p.getProperty("x", "0")), Integer.parseInt(p.getProperty("y", "0")));
        } catch (IOException | RuntimeException e) {        // a broken file (a wrong name, a missing line) counts as no save
            return null;
        }
    }

    /** Writes this save point to the file (the old one is replaced). A disk error only means the game is not saved. */
    public void write() {
        Properties p = new Properties();
        p.setProperty("stage", stage.name());
        StringBuilder names = new StringBuilder();
        for (Fact f : facts) names.append(names.length() > 0 ? "," : "").append(f.name());
        p.setProperty("facts", names.toString());
        p.setProperty("rooms", String.join(",", rooms));
        if (room != null) { p.setProperty("room", room); p.setProperty("x", "" + x); p.setProperty("y", "" + y); }
        try (Writer w = Files.newBufferedWriter(file())) { p.store(w, "TUKTOK save point"); }
        catch (IOException e) { System.err.println("Could not save: " + e.getMessage()); }
    }

    private static Set<String> list(String s) {
        Set<String> out = new TreeSet<>();
        if (s != null) for (String part : s.split(",")) if (!part.isBlank()) out.add(part.trim());
        return out;
    }
}
