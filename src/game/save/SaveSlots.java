package game.save;

import game.story.Objectives;
import game.story.Part;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Properties;

/**
 * The save slots on disk: three plain text files (save1.txt to save3.txt) in the save folder next to the game, or in the folder
 * named by the system property save.dir. A missing or broken file is an empty slot, never a crash.
 * ABSTRACTION: the rest of the game reads and writes a slot by its number and never sees a file.
 */
public final class SaveSlots {
    private SaveSlots() { }

    public static final int COUNT = 3;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);

    private static Path file(int slot) { return Path.of(System.getProperty("save.dir", "save"), "save" + (slot + 1) + ".txt"); }

    /** Writes the save into the slot, over whatever was there. False if the disk would not take it. */
    public static boolean write(int slot, Properties save) {
        save.setProperty("when", LocalDateTime.now().format(WHEN));
        try {
            Files.createDirectories(file(slot).getParent());          // the first save makes the folder
            try (Writer w = Files.newBufferedWriter(file(slot))) {
                save.store(w, "TUKTOK save slot " + (slot + 1));
            }
            return true;
        } catch (IOException e) {
            System.err.println("Could not save: " + e.getMessage());
            return false;
        }
    }

    /** What is in the slot, or null when it is empty or cannot be read. */
    public static Properties read(int slot) {
        if (!Files.isRegularFile(file(slot))) return null;
        try (Reader r = Files.newBufferedReader(file(slot))) {
            Properties p = new Properties();
            p.load(r);
            Part.valueOf(p.getProperty("part", ""));
            Integer.parseInt(p.getProperty("stage", "0"));
            return p;
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }

    /** Where a save was made: "In the house: Kitchen", "The chase". */
    public static String where(Properties p) {
        Part part = Part.valueOf(p.getProperty("part"));
        if (part == Part.BOSS) return part.title() + ", " + (Integer.parseInt(p.getProperty("stage", "0")) + 1) + "/3";
        Objectives.Objective room = part == Part.HOUSE ? Objectives.of(p.getProperty("room", "")) : null;
        return room == null ? part.title() : room.room;
    }

    /** The smaller line under it: the memory fragments so far, and when it was saved. */
    public static String detail(Properties p) {
        return "Fragments " + p.getProperty("fragments.delivered", "0") + "/4   " + p.getProperty("when", "");
    }
}
