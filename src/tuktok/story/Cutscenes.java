package tuktok.story;

import tuktok.scene.CutsceneScene.Beat;

import java.util.ArrayList;
import java.util.List;

/** Scripts for the opening and the two endings. */
public final class Cutscenes {
    private Cutscenes() {}

    public static List<Beat> opening() {
        List<Beat> b = new ArrayList<>();
        b.add(new Beat("rain", "For years, I believed what everyone told me.", "thunder"));
        b.add(new Beat("rain", "My father was a drug dealer. He died during a buy-bust operation. That was the story.", null));
        b.add(new Beat("strobe", "I remember lights. Red, blue, red, blue. Men at the door. Three knocks.", "knock"));
        b.add(new Beat("black", "A shout. Mama's voice. Then a sound that ended everything.", "bang"));
        b.add(new Beat("black", "Then nothing. Then silence.", null));
        b.add(new Beat("rain", "Fifteen years later, a message from Mama: \"Come home. Take some of your father's things. Please.\"", "thunder"));
        b.add(new Beat("rain", "I never questioned the story. I never asked what really happened that night.", null));
        b.add(new Beat("rain", "But lately I have been remembering things. Things I thought I had forgotten.", "glitch"));
        return b;
    }

    /** The present-day house dissolves into the remembered one. */
    public static List<Beat> memoryEntry() {
        List<Beat> b = new ArrayList<>();
        b.add(new Beat("dust", "The rain stops. All at once. The whole house holds its breath.", null));
        b.add(new Beat("knock", "Tuktok. Tuktok. Tuktok.", "knock"));
        b.add(new Beat("dust", "The dust lifts from the furniture like smoke. The sheets slide away. The wallpaper un-peels itself, strip by strip.", "glitch"));
        b.add(new Beat("glow", "Warm light. The smell of rice and rain. Mama laughing somewhere in the house. I look down at my hands. They are small.", "heart"));
        b.add(new Beat("glow", "I am home. Fifteen years ago. And the house remembers everything I tried to forget.", null));
        return b;
    }

    public static List<Beat> ending(int choice) {
        List<Beat> b = new ArrayList<>();
        if (choice == 0) {
            b.add(new Beat("warm", "I gathered the documents, the photographs and the recordings. Mama watched in silence, then sat down beside me.", null));
            b.add(new Beat("warm", "\"He deserves to be remembered for who he really was,\" I said. She took my hand. For the first time in fifteen years, neither of us was afraid of the knock.", null));
            b.add(new Beat("warm", "The truth cannot undo what happened. But silence should never be the only thing a family is left with.", null));
        } else {
            b.add(new Beat("knock", "I closed the folder and put it back beneath the floorboard. Mama let out a breath she had been holding for fifteen years.", null));
            b.add(new Beat("knock", "We locked the office. The house was quiet.", null));
            b.add(new Beat("knock", "Then, faintly, from somewhere far away: three knocks.", "knock"));
            b.add(new Beat("knock", "Some truths stay buried, not because they are forgotten, but because people are afraid to remember.", null));
        }
        b.add(new Beat("dust", "TUKTOK (KNOCKKNOCK)\nA work of fiction, inspired by families who lost someone and were left to carry the story alone.", null));
        b.add(new Beat("dust", "Thank you for playing.", null));
        return b;
    }
}
