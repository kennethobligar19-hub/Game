package tuktok.story;

import tuktok.core.Text;
import tuktok.model.GameState;
import tuktok.scene.CutsceneScene.Beat;

import java.util.ArrayList;
import java.util.List;

/** Scripts for the opening and the endings. The words are in en.properties under "cut.". */
public final class Cutscenes {
    private Cutscenes() {}

    private static Beat beat(String backdrop, String key, String sfx) { return new Beat(backdrop, Text.get(key), sfx); }

    public static List<Beat> opening() {
        List<Beat> b = new ArrayList<>();
        b.add(beat("rain", "cut.opening.1", "thunder"));
        b.add(beat("rain", "cut.opening.2", null));
        b.add(beat("strobe", "cut.opening.3", "knock"));
        b.add(beat("black", "cut.opening.4", "bang"));
        b.add(beat("black", "cut.opening.5", null));
        b.add(beat("rain", "cut.opening.6", "thunder"));
        b.add(beat("rain", "cut.opening.7", null));
        b.add(beat("rain", "cut.opening.8", "glitch"));
        return b;
    }

    /** The present-day house dissolves into the remembered one. */
    public static List<Beat> memoryEntry() {
        List<Beat> b = new ArrayList<>();
        b.add(beat("dust", "cut.entry.1", null));
        b.add(beat("knock", "cut.entry.2", "knock"));
        b.add(beat("dust", "cut.entry.3", "glitch"));
        b.add(beat("glow", "cut.entry.4", "heart"));
        b.add(beat("glow", "cut.entry.5", null));
        return b;
    }

    /**
     * One of the three endings (see Endings). The decision comes first, then lines that depend on how you played
     * (did you listen to the Echoes, did you hide or run in the chase, which truths did you find), then an epilogue.
     */
    public static List<Beat> ending(int choice, GameState s) {
        List<Beat> b = new ArrayList<>();
        String back;
        if (choice == Endings.REVEAL) {
            back = "warm";
            b.add(beat(back, "cut.reveal.1", null));
            b.add(beat(back, "cut.reveal.2", null));
            b.add(beat(back, "cut.reveal.3", null));
        } else if (choice == Endings.KEEP) {
            back = "knock";
            b.add(beat(back, "cut.keep.1", null));
            b.add(beat(back, "cut.keep.2", null));
            b.add(beat(back, "cut.keep.3", "knock"));
            b.add(beat(back, "cut.keep.4", null));
        } else {
            back = "dawn";
            b.add(beat(back, "cut.together.1", null));
            b.add(beat(back, "cut.together.2", null));
            b.add(beat(back, "cut.together.3", null));
            b.add(beat(back, "cut.together.4", null));
        }
        // how you played
        b.add(beat(back, Endings.echoes(s) >= Endings.NEED_ECHOES ? "cut.var.listened" : "cut.var.not_listened", null));
        b.add(beat(back, s.has("chase_hid") ? "cut.var.hid" : "cut.var.ran", null));
        if (choice != Endings.KEEP) {
            if (s.has("read_clipping") && s.has("read_effects")) b.add(beat(back, "cut.var.rosary", null));
            if (s.has("got_payslip")) b.add(beat(back, "cut.var.payslip", null));
        } else if (Endings.truths(s) >= Endings.NEED_TRUTHS) {
            b.add(beat(back, "cut.var.kept_knowing", null));
        }
        String epilogue = choice == Endings.REVEAL ? "cut.reveal.epilogue" : (choice == Endings.KEEP ? "cut.keep.epilogue" : "cut.together.epilogue");
        b.add(beat(back, epilogue, null));
        b.add(beat("dust", "cut.credits", null));
        String thanks = Text.get("cut.thanks");
        if (tuktok.core.Settings.showTimer) thanks += "\n" + Text.get("cut.time", GameState.clock(s.playTime()));   // the speedrun time
        b.add(new Beat("dust", thanks, null));
        return b;
    }
}
