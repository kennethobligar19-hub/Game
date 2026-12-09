package tools;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Plain folder listing for the art tools (kept apart from ArtTool, whose ROOT must not be fixed before ToolsCheck sets art.root). */
final class FileList {
    private FileList() { }

    /** The files and folders directly inside `dir`, in sorted order (a plain File.listFiles). */
    static List<Path> listFiles(Path dir) {
        File[] found = dir.toFile().listFiles();
        List<Path> out = new ArrayList<>();
        if (found == null) return out;
        for (File f : found) out.add(f.toPath());
        Collections.sort(out);
        return out;
    }

    /** `dir` itself and everything below it, each folder before what it holds (so a copy can go in order and a delete in reverse). */
    static List<Path> walkFiles(Path dir) {
        List<Path> out = new ArrayList<>();
        out.add(dir);
        for (Path p : listFiles(dir)) {
            if (Files.isDirectory(p)) out.addAll(walkFiles(p)); else out.add(p);
        }
        return out;
    }
}
