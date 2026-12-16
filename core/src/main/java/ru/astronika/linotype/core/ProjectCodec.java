package ru.astronika.linotype.core;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.nio.file.*;

/** Explicit record schema, no polymorphic class loading. Unsupported data fails rather than disappearing. */
public final class ProjectCodec {
    private static final long MAX_BYTES = 4L * 1024 * 1024;
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private ProjectCodec() {}

    public static ProjectModel read(Path file) throws IOException {
        if (Files.size(file) > MAX_BYTES) throw new IOException("Project exceeds 4 MiB");
        try (var input = Files.newInputStream(file)) {
            var bytes = input.readNBytes((int) MAX_BYTES + 1);
            if (bytes.length > MAX_BYTES) throw new IOException("Project exceeds 4 MiB");
            return MAPPER.readValue(bytes, ProjectModel.class);
        }
    }

    /** Replace a saved project only after serialization succeeds. */
    public static void write(ProjectModel model, Path file) throws IOException {
        byte[] bytes = MAPPER.writerWithDefaultPrettyPrinter().writeValueAsBytes(model);
        if (bytes.length > MAX_BYTES) throw new IOException("Project exceeds 4 MiB");
        Path target = file.toAbsolutePath().normalize();
        Path temp = Files.createTempFile(target.getParent(), ".linotype-", ".tmp");
        try {
            Files.write(temp, bytes);
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
