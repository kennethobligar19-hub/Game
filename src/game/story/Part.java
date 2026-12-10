package game.story;

import game.items.Fragments;
import game.story.boss.BossScene;
import game.story.chase.ChaseScene;
import game.story.moments.FindDocument;
import game.story.moments.GlassScene;

/**
 * The parts of the story a save can be made in, in order. Loading a save starts its part from the beginning; in the house the
 * puzzles, the bag and the spot the MC stood on come back as they were.
 * DSA: an ordered enum; resume() maps each part to the scene that starts it.
 */
public enum Part {
    INTRO("The opening"), HOUSE("In the house"), OFFICE("What Tatay hid"), CHASE("The chase"), BOSS("The final encounter"),
    REVEAL("After the encounter"), GLASS("The broken glass"), NIGHT("The last night"), ENDING("The ending"),
    DOCUMENT("What Tatay left");

    /** The pieces of glass in the order the story gives them. */
    public static final int[] FRAGMENT_ORDER = {Fragments.RADIO, Fragments.MIRROR, Fragments.VAULT, Fragments.TRAUMA};

    private final String title;

    Part(String title) { this.title = title; }

    /** What a save slot calls it. */
    public String title() { return title; }

    /** For the parts after the house: how many pieces of glass have been found when it starts ... */
    public int fragmentsFound() { return compareTo(OFFICE) < 0 ? 0 : compareTo(GLASS) < 0 ? 3 : 4; }
    /** ... and how many of them are in the bag (all go into the frame in the glass puzzle). */
    public int fragmentsHeld() { return compareTo(GLASS) > 0 ? 0 : fragmentsFound(); }

    /** The scene that starts this part (`stage`: of the final encounter), or null for the ones with no scene to start. */
    public Scene resume(int stage) {
        switch (this) {
            case OFFICE: return StoryScenes.office();
            case CHASE:  return new ChaseScene();
            case BOSS:   return new BossScene(stage);
            case REVEAL: return StoryScenes.reveal(160);
            case GLASS:  return new GlassScene();
            case NIGHT:  return StoryScenes.finalMemory();
            case ENDING: return StoryScenes.ending();
            case DOCUMENT: return new FindDocument();
            default:     return null;
        }
    }
}
