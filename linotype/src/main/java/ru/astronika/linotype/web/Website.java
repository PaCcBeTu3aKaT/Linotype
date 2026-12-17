package ru.astronika.linotype.web;

import ru.astronika.linotype.Site;
import ru.astronika.linotype.client.ClientBackend;
import ru.astronika.linotype.client.ClientBackends;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

/** A multipage Java-authored website; output paths and serialization belong to Linotype. */
public final class Website {
    private final Map<String, Page> pages = new LinkedHashMap<>();
    private final Map<String, byte[]> assets = new LinkedHashMap<>();
    private final Css stylesheet;
    private final ClientBackend backend;
    private final Path clientSource;
    private final String icon, theme, initializer, description;
    private boolean widgets;
    void enableWidgets(){widgets=true;}

    public Website(Css stylesheet, Path clientSource, String icon, String theme, String initializer, String description) {
        this(stylesheet, clientSource, icon, theme, initializer, description, ClientBackends.builtin());
    }
    public Website(Css stylesheet, Path clientSource, String icon, String theme, String initializer, String description, ClientBackend backend) {
        this.backend = Objects.requireNonNull(backend);
        this.stylesheet = Objects.requireNonNull(stylesheet); this.clientSource = clientSource;
        this.icon = icon; this.theme = theme; this.initializer = initializer; this.description = description;
    }
    public Website addPage(String route, Page page) {
        Objects.requireNonNull(route); Objects.requireNonNull(page);
        if (!route.isEmpty() && !route.matches("[a-zA-Z0-9_-]+(?:/[a-zA-Z0-9_-]+)*")) throw new IllegalArgumentException("Invalid route: " + route);
        if (pages.putIfAbsent(route, page) != null) throw new IllegalArgumentException("Duplicate route: " + route);
        return this;
    }
    public Website asset(String name, byte[] bytes) {
        if (assets.putIfAbsent(name, bytes.clone()) != null) throw new IllegalArgumentException("Duplicate asset: " + name);
        return this;
    }
    /** Resolves a relative page reference to the browser target's portable file URL. */
    public static String pageUrl(String directory) {
        Objects.requireNonNull(directory);
        if (!directory.matches("(?:\\.\\.?/)*(?:[a-zA-Z0-9_-]+/)*[a-zA-Z0-9_-]*")) throw new IllegalArgumentException("Invalid page reference: " + directory);
        return directory + (directory.isEmpty() || directory.endsWith("/") ? "" : "/") + "index.html";
    }
    public void build(Path destination) throws IOException {
        if (!pages.containsKey("")) throw new IllegalArgumentException("Missing home page");
        var compiled = clientSource == null ? null : backend.compile(clientSource);
        var output = new Site();
        String shared = stylesheet.render();
        for (var entry : pages.entrySet()) {
            String route = entry.getKey();
            String base = "../".repeat(route.isEmpty() ? 0 : route.split("/").length);
            var inline = new StringBuilder();
            String document = WebExporter.renderPage(entry.getValue(), new WebExporter.Options(base + "assets/style.css", compiled == null ? null : base + "assets/client.js", icon == null ? null : base + "assets/" + icon, theme, initializer, description), compiled, inline, widgets?base+"assets/linotype-widgets.js":null);
            if (!inline.isEmpty()) throw new IllegalArgumentException("Multipage sites currently require shared stylesheet classes");
            output.text(pageUrl(route), document);
        }
        output.text("assets/style.css", shared).text(".nojekyll", "");
        if (compiled != null) output.text("assets/client.js", compiled.javascript());
        if(widgets)output.text("assets/linotype-widgets.js",WidgetRuntime.SCRIPT);
        assets.forEach((name, bytes) -> output.asset("assets/" + name, bytes));
        output.write(destination);
    }
}
