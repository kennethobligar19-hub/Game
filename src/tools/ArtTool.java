package tools;

import java.nio.file.Path;

/**
 * The parent of every art tool (they replace the old Python scripts). Run them from the project folder:
 *     javac -d out src/tools/*.java
 *     java -cp out tools.MakeStoryArt        (or any other Make*Art)
 *
 * ABSTRACTION: run() says WHAT a tool builds; each tool decides how.
 * INHERITANCE: every Make*Art class extends ArtTool and so shares ROOT and the helpers below (one copy, no copy-paste).
 * POLYMORPHISM: run() is overridden by every tool; main() of each one just calls it.
 * ENCAPSULATION: the tools only talk to the pictures through Img and Canvas, never to their raw arrays.
 */
abstract class ArtTool {
    /** The project folder: the tools are run from there, so every "res/..." path is relative to it. (-Dart.root=... moves it; only ToolsCheck does that.) */
    static final Path ROOT = Path.of(System.getProperty("art.root", "")).toAbsolutePath();

    /** Builds the art. `args` are the command line arguments (only MakeLivedInArt uses them). */
    abstract void run(String[] args) throws Exception;

    /** A file or folder below the project folder, e.g. res("res", "images", "npc", "mc.png"). */
    static Path res(String... parts) {
        Path p = ROOT;
        for (String part : parts) p = p.resolve(part);
        return p;
    }


    /** The lines of a depth-layer file, one per object: "x y w h baseY" (a few tools write them, MakeEndgameArt reads them). */
    static String joinLines(java.util.List<String> lines) {
        return String.join("\n", lines) + "\n";
    }
}
