package ru.astronika.linotype;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** A small static output writer; callers supply trusted templates and escaped data. */
public final class Site {
    private final Map<Path, byte[]> files = new LinkedHashMap<>();

    public Site text(String relativePath, String content) {
        return asset(relativePath, Objects.requireNonNull(content).getBytes(StandardCharsets.UTF_8));
    }

    public Site asset(String relativePath, byte[] bytes) {
        Objects.requireNonNull(relativePath);
        if (relativePath.isBlank() || relativePath.contains("\\") || relativePath.contains(":")) {
            throw new IllegalArgumentException("Expected a relative web path: " + relativePath);
        }
        Path path = Path.of(relativePath);
        if (path.isAbsolute() || !path.equals(path.normalize()) || path.startsWith("..") || path.toString().isBlank()) {
            throw new IllegalArgumentException("Unsafe output path: " + relativePath);
        }
        for (Path existing : files.keySet()) {
            if (path.startsWith(existing) || existing.startsWith(path)) {
                throw new IllegalArgumentException("Conflicting output path: " + relativePath);
            }
        }
        files.put(path, Objects.requireNonNull(bytes).clone());
        return this;
    }

    /** Writes only registered files. Does not delete unrelated existing files. */
    public void write(Path destination) throws IOException {
        Path root = destination.toAbsolutePath().normalize();
        Files.createDirectories(root);
        if (Files.isSymbolicLink(root)) throw new IOException("Output root is a symbolic link");
        for (var entry : files.entrySet()) {
            Path target = root.resolve(entry.getKey());
            Path current = root;
            for (Path part : entry.getKey()) {
                current = current.resolve(part);
                if (Files.isSymbolicLink(current)) throw new IOException("Symbolic link in output: " + current);
            }
            Files.createDirectories(target.getParent());
            Files.write(target, entry.getValue());
        }
    }

    public static String escape(String text) {
        return Objects.requireNonNull(text).replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
