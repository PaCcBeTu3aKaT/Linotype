package ru.astronika.linotype.core;

import java.io.IOException;
import java.nio.file.*;

/** Resolve only regular files inside a project; reject symbolic links and traversal. */
public final class ProjectPaths {
    private ProjectPaths() {}

    public static Path input(Path directory, String relative) throws IOException {
        ProjectModel.relativePath(relative);
        Path root = directory.toRealPath();
        Path result = root;
        for (Path part : Path.of(relative)) {
            result = result.resolve(part);
            if (Files.isSymbolicLink(result)) throw new IOException("Symbolic link in project: " + relative);
        }
        if (!result.startsWith(root) || !Files.isRegularFile(result)) throw new IOException("Missing project resource: " + relative);
        return result;
    }
}
