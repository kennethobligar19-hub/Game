package tuktok.story;

import tuktok.model.GameState;

import java.util.ArrayList;
import java.util.List;

/** Holds the chapter list and picks the active one from the game state. */
public class Story {
    private final List<Chapter> chapters = new ArrayList<>();

    public Story() {
        chapters.add(new Chapters.Ch0());
        chapters.add(new Chapters.Ch1());
        chapters.add(new Chapters.Ch2());
        chapters.add(new Chapters.Ch3());
        chapters.add(new Chapters.Ch4());
        chapters.add(new Chapters.Ch5());
        chapters.add(new Chapters.Ch6());
        chapters.add(new Chapters.Ch7());
    }
    public Chapter current(GameState s) { return chapters.get(Math.max(0, Math.min(chapters.size() - 1, s.chapter()))); }
}
