package ru.astronika.linotype;

import ru.astronika.linotype.core.ProjectModel;
import ru.astronika.linotype.web.ProjectExporter;
import ru.astronika.linotype.client.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static ru.astronika.linotype.core.ProjectModel.*;
import static ru.astronika.linotype.core.ProjectModel.Node.*;

class ProjectExporterTest {
    @TempDir Path temp;

    @Test void exportsPortablePagesFromNeutralModel() throws Exception {
        var project = new ProjectModel(1, "Site", List.of(
            new Page("", "Home", "en", container("root", Kind.COLUMN, text("title", Kind.HEADING, "A < B"), link("next", "Next", "docs/start"))),
            new Page("docs/start", "Docs", "en", container("root", Kind.COLUMN, link("home", "Home", "")))), List.of(), null);
        var dest = temp.resolve("site");
        ProjectExporter.build(project, temp, dest);
        assertTrue(Files.readString(dest.resolve("index.html")).contains("A &lt; B"));
        assertTrue(Files.readString(dest.resolve("docs/start/index.html")).contains("../../index.html"));
        assertFalse(Files.exists(dest.resolve("assets/client.js")));
    }

    @Test void acceptsAlternateCompilerBackend() throws Exception {
        Files.writeString(temp.resolve("Client.java"), "class Client {}");
        var project = new ProjectModel(1, "Site", List.of(new Page("", "Home", "en", button("btn", "Click", "run"))), List.of(), "Client.java");
        var backend = new ClientBackend() {
            public String id() { return "test"; }
            public ClientCompiler.Result compile(Path source) { return new ClientCompiler.Result("// backend", Set.of("run"), Set.of()); }
        };
        ProjectExporter.build(project, temp, temp.resolve("site"), backend);
        assertEquals("// backend", Files.readString(temp.resolve("site/assets/client.js")));
        assertThrows(IllegalArgumentException.class, () -> ClientBackends.find("missing"));
    }
}
