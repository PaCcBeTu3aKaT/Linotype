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

    @Test void exportsScopedResponsiveAppearance() throws Exception {
        var base=ru.astronika.linotype.core.NodeStyle.empty().with(ru.astronika.linotype.core.NodeStyle.Property.GRID_COLUMNS,3);
        var phone=base.with(ru.astronika.linotype.core.NodeStyle.Property.GRID_COLUMNS,1);
        var node=container("root",Kind.GRID,text("child",Kind.TEXT,"One")).styled(base)
            .at(ru.astronika.linotype.core.NodeStyle.Viewport.PHONE,phone);
        var model=new ProjectModel(1,"Styled",List.of(new Page("","Home","en",node)),List.of(),null);
        var out=temp.resolve("styled");
        ProjectExporter.build(model,temp,out);
        var css=Files.readString(out.resolve("assets/style.css"));
        assertTrue(css.contains("repeat(3,minmax(0,1fr))"));
        assertTrue(css.contains("@media (max-width:600px)"));
        assertTrue(css.contains(".lt-appearance-0"));
        assertTrue(Files.readString(out.resolve("index.html")).contains("lt-grid lt-appearance-0"));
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
