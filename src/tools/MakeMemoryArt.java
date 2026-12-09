package tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

/**
 * The rooms the memories show: the Past rooms (tidy and lived in) in the Present's colours. Every pixel of res/images/past/ gets
 * back the colour it had before the "faded memory" grade (Palette.grade), which takes the dithered vignette off as well.
 * Output: res/images/memory/ with the same file names (the pictures, the depth layers and their _over.txt).
 *
 *     java -cp out tools.MakeMemoryArt          (from the project folder)
 *
 * INHERITANCE: extends ArtTool.
 * DSA: a HashMap from each graded colour to the colour it was made from (the grade, run backwards: O(1) a pixel).
 */
public final class MakeMemoryArt extends ArtTool {
    private static final String[] ROOMS = {"living_room", "mc_bedroom", "kitchen", "bathroom", "fathers_office"};
    private static final double[] SHADES = {1.0, 0.62};            // as MakeLivedInArt graded them: the room, and its vignette

    @Override
    void run(String[] args) throws IOException {
        Map<Integer, Integer> before = backwards();
        Path past = res("res", "images", "past"), memory = res("res", "images", "memory");
        Files.createDirectories(memory);
        for (String room : ROOMS) {
            restore(past.resolve(room + ".png"), memory.resolve(room + ".png"), before);
            restore(past.resolve(room + "_over.png"), memory.resolve(room + "_over.png"), before);
            Files.copy(past.resolve(room + "_over.txt"), memory.resolve(room + "_over.txt"), StandardCopyOption.REPLACE_EXISTING);
        }
        System.out.println("wrote the memory rooms");
    }

    /** Graded colour -> the room colour it came from. Stops if two colours were graded to the same one (it could not be undone). */
    private static Map<Integer, Integer> backwards() {
        Map<Integer, Integer> before = new HashMap<>();
        for (int colour : Palette.room().values()) {
            for (double shade : SHADES) {
                Integer other = before.put(Palette.grade(colour, shade), colour);
                if (other != null && other != colour) throw new IllegalStateException("two colours fade to the same one: " + Integer.toHexString(colour) + " and " + Integer.toHexString(other));
            }
        }
        return before;
    }

    private static void restore(Path from, Path to, Map<Integer, Integer> before) throws IOException {
        Img in = Img.load(from), out = new Img(in.width(), in.height());
        for (int y = 0; y < in.height(); y++) {
            for (int x = 0; x < in.width(); x++) {
                int p = in.get(x, y);
                if (Img.alpha(p) < 128) continue;                                   // stays clear
                Integer colour = before.get(Img.rgb(p));
                if (colour == null) throw new IllegalStateException(from.getFileName() + " has a colour that is not a faded room colour: " + Integer.toHexString(Img.rgb(p)) + " at " + x + "," + y);
                out.set(x, y, Img.argb(colour));
            }
        }
        out.save(to);
    }

    public static void main(String[] args) throws Exception { new MakeMemoryArt().run(args); }
}
