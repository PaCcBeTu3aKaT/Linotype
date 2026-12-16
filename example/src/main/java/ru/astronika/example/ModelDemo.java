package ru.astronika.example;

import ru.astronika.linotype.core.*;
import ru.astronika.linotype.core.ProjectModel.*;
import ru.astronika.linotype.web.ProjectExporter;
import java.nio.file.*;
import java.util.List;
import static ru.astronika.linotype.core.ProjectModel.Node.*;
import static ru.astronika.linotype.core.NodeStyle.Property.*;

/** A pure Java-authored model; the JSON representation is optional. */
public final class ModelDemo {
    public static void main(String[] args) throws Exception {
        var model = new ProjectModel(ProjectModel.SCHEMA, "Linotype", List.of(
            new Page("", "Java model", "en", container("root", Kind.COLUMN,
                text("title", Kind.HEADING, "Java model"),
                text("intro", Kind.TEXT, "This entire page is authored in Java."),
                container("cards", Kind.GRID,
                    text("card-one", Kind.TEXT, "Component one").styled(NodeStyle.empty().color(BACKGROUND,0xe7e4d9).with(PADDING,16)),
                    text("card-two", Kind.TEXT, "Component two").styled(NodeStyle.empty().color(BACKGROUND,0xe7e4d9).with(PADDING,16)))
                    .styled(NodeStyle.empty().with(GRID_COLUMNS,2).with(GAP,20))
                    .at(NodeStyle.Viewport.PHONE,NodeStyle.empty().with(GRID_COLUMNS,1).with(GAP,8)),
                link("details", "Details", "details"))),
            new Page("details", "Details", "en", container("root", Kind.COLUMN,
                text("title", Kind.HEADING, "Details"), link("home", "Home", "")))),
            List.of(), null);
        ProjectExporter.build(model, Path.of("."), Path.of(args[0]));
    }
}
