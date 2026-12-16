package ru.astronika.linotype.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static ru.astronika.linotype.core.ProjectModel.*;
import static ru.astronika.linotype.core.ProjectModel.Node.*;

class ProjectModelTest {
    @TempDir Path temp;

    private ProjectModel model(Node root) {
        return new ProjectModel(SCHEMA, "Test", List.of(new Page("", "Home", "en", root)), List.of(), null);
    }

    @Test void roundTripAndJavaAuthoring() throws Exception {
        var original = model(container("root", Kind.COLUMN, text("heading", Kind.HEADING, "Привет"), link("home", "Home", "")));
        Path file = temp.resolve("project.json");
        ProjectCodec.write(original, file);
        assertEquals(original, ProjectCodec.read(file));
        Files.writeString(file, Files.readString(file).replace("\"schemaVersion\" : 1", "\"schemaVersion\" : 99"));
        assertThrows(Exception.class, () -> ProjectCodec.read(file));
    }

    @Test void rejectsInvalidRoutesIdsAndReferences() {
        assertThrows(IllegalArgumentException.class, () -> model(container("root", Kind.COLUMN, text("root", Kind.TEXT, "Duplicate"))));
        assertThrows(IllegalArgumentException.class, () -> model(link("bad", "Missing", "missing")));
        assertThrows(IllegalArgumentException.class, () -> new Resource("a.png", "../secret"));
        assertThrows(IllegalArgumentException.class, () -> model(button("btn", "Click", "run")));
    }

    @Test void resourceResolutionStaysInProject() throws Exception {
        Files.writeString(temp.resolve("file.txt"), "test");
        assertEquals(temp.resolve("file.txt").toRealPath(), ProjectPaths.input(temp, "file.txt"));
        assertThrows(IllegalArgumentException.class, () -> ProjectPaths.input(temp, "../secret"));
    }
}
