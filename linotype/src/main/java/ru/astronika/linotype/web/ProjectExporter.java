package ru.astronika.linotype.web;

import ru.astronika.linotype.core.ProjectModel;
import ru.astronika.linotype.core.ProjectPaths;
import ru.astronika.linotype.client.ClientBackend;
import ru.astronika.linotype.client.ClientBackends;
import java.io.IOException;
import java.nio.file.*;
import static ru.astronika.linotype.web.Element.*;

/** Browser adapter for the neutral project model. Existing Website API is still supported. */
public final class ProjectExporter {
    private ProjectExporter() {}

    public static void build(ProjectModel model, Path projectRoot, Path output) throws IOException {
        build(model, projectRoot, output, ClientBackends.builtin());
    }

    public static void build(ProjectModel model, Path projectRoot, Path output, ClientBackend backend) throws IOException {
        var client = model.clientSource() == null ? null : ProjectPaths.input(projectRoot, model.clientSource());
        var css = new Css().rule("*","box-sizing","border-box")
            .rule("body","margin","0","font","16px/1.5 system-ui,sans-serif")
            .rule("main","max-width","70rem","margin","auto","padding","24px")
            .rule(".lt-column","display","flex","flex-direction","column","gap","12px")
            .rule(".lt-row","display","flex","flex-wrap","wrap","gap","12px","align-items","center")
            .rule(".lt-grid","display","grid","grid-template-columns","repeat(2,minmax(0,1fr))","gap","12px")
            .rule(".lt-stack","display","grid")
            .rule(".lt-stack > *","grid-area","1 / 1")
            .rule(".lt-column > *, .lt-row > *, .lt-grid > *, .lt-stack > *","min-width","0","overflow-wrap","anywhere")
            .media("(max-width:600px)",m->m.rule(".lt-grid","grid-template-columns","minmax(0,1fr)"))
            .rule("img","max-width","100%","height","auto")
            .rule("button","font","inherit")
            .rule("a:focus-visible,button:focus-visible","outline","2px solid currentColor","outline-offset","3px");
        var styles=new ModelStyles();
        var site = new Website(css, client, null, null, null, model.name(), backend);
        for (var page : model.pages()) {
            String base = "../".repeat(page.route().isEmpty() ? 0 : page.route().split("/").length);
            site.addPage(page.route(), new Page(page.title(), page.language(), main(render(page.root(), base, styles))));
        }
        styles.write(css);
        for (var resource : model.resources()) {
            Path source = ProjectPaths.input(projectRoot, resource.source());
            site.asset(resource.name(), Files.readAllBytes(source));
        }
        site.build(output);
    }

    private static Element render(ProjectModel.Node node, String base, ModelStyles styles) {
        var children = node.children().stream().map(n -> render(n, base, styles)).toArray(Element[]::new);
        Element element = switch (node.kind()) {
            case COLUMN -> group(children).cssClass("lt-column");
            case ROW -> group(children).cssClass("lt-row");
            case GRID -> group(children).cssClass("lt-grid");
            case STACK -> group(children).cssClass("lt-stack");
            case LIST -> list(children);
            case LIST_ITEM -> listItem(children);
            case SECTION -> section(children);
            case HEADING -> heading(node.text());
            case SUBHEADING -> subheading(node.text());
            case TEXT -> paragraph(node.text());
            case BUTTON -> button(node.text()).onClick(node.handler());
            case PAGE_LINK -> link(node.text(), Website.pageUrl(base + node.reference()));
            case EXTERNAL_LINK -> link(node.text(), node.reference());
            case IMAGE -> image(base + "assets/" + node.reference(), node.text());
        };
        String appearance=styles.classFor(node);
        if(!appearance.isEmpty()) {
            String classes=element.attributes().getOrDefault("class","");
            element=element.cssClass((classes+" "+appearance).strip());
        }
        return element.id(node.id());
    }
}
