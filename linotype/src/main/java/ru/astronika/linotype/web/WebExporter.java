package ru.astronika.linotype.web;

import ru.astronika.linotype.Site;
import ru.astronika.linotype.client.ClientCompiler;
import ru.astronika.linotype.client.ClientBackend;
import ru.astronika.linotype.client.ClientBackends;
import java.nio.file.Path;
import java.io.IOException;
import java.util.*;

/** Browser target. Serializes the page model using markup tokens, not templates. */
public final class WebExporter {
    private WebExporter() {}
    public record Options(String stylesheet, String script, String icon, String theme, String initHandler, String description) {
        public Options { Objects.requireNonNull(stylesheet); }
    }
    public static void build(Page page, Path clientSource, Path destination) throws IOException {
        build(page, clientSource, destination, ClientBackends.builtin());
    }
    public static void build(Page page, Path clientSource, Path destination, ClientBackend backend) throws IOException {
        var site = new Site();
        var result = clientSource == null ? null : Objects.requireNonNull(backend).compile(clientSource);
        var css = new StringBuilder(new Css().rule("*", "box-sizing", "border-box")
                .rule("body", "margin", "0").rule("button", "font", "inherit")
                .rule("button:focus-visible", "outline", "2px solid currentColor", "outline-offset", "3px").render());
        String html = renderPage(page, new Options("style.css", result == null ? null : "client.js", null, null, null, null), result, css);
        if (result != null) site.text("client.js", result.javascript());
        site.text("style.css", css.toString()).text("index.html", html).write(destination);
    }
    public static String renderPage(Page page, Options options, ClientCompiler.Result client, StringBuilder inlineCss) {
        return renderPage(page,options,client,inlineCss,null);
    }
    static String renderPage(Page page, Options options, ClientCompiler.Result client, StringBuilder inlineCss,String widgetScript) {
        var ids = new HashSet<String>();
        var bindings = new HashSet<String>();
        var writer = new MarkupWriter();
        writer.documentType("html"); writer.newline();
        writer.start("html"); writer.attribute("lang", page.language());
        if (options.theme() != null) writer.attribute("data-theme", options.theme());
        if (options.initHandler() != null) writer.attribute("data-linotype-init", options.initHandler());
        writer.finish();
        open(writer, "head");
        empty(writer, "meta", "charset", "UTF-8");
        empty(writer, "meta", "name", "viewport", "content", "width=device-width, initial-scale=1");
        open(writer, "title"); writer.text(page.title()); writer.end("title");
        if (options.description() != null) empty(writer, "meta", "name", "description", "content", options.description());
        if (options.icon() != null) empty(writer, "link", "rel", "icon", "href", options.icon());
        empty(writer, "link", "rel", "stylesheet", "href", options.stylesheet());
        if(widgetScript!=null){writer.start("script");writer.attribute("src",widgetScript);writer.attribute("defer",null);writer.finish();writer.end("script");}
        if (options.script() != null) {
            writer.start("script"); writer.attribute("src", options.script()); writer.attribute("defer", null); writer.finish(); writer.end("script");
        }
        writer.end("head"); open(writer, "body"); writer.newline();
        render(page.root(), writer, inlineCss, ids, bindings, new int[]{0});
        writer.end("body"); writer.end("html"); writer.newline();
        if (options.initHandler() != null) bindings.add(options.initHandler());
        if (client != null) {
            if (options.script() == null) throw new IllegalArgumentException("Missing client script URL");
            if (!client.handlers().containsAll(bindings)) throw new IllegalArgumentException("Unknown handler: " + bindings);
            if (!ids.containsAll(client.targets())) throw new IllegalArgumentException("Unknown DOM target: " + client.targets());
        } else if (!bindings.isEmpty() || options.script() != null) throw new IllegalArgumentException("Missing client source");
        return writer.toString();
    }
    /** Insert a development-only external script using the same markup serializer. */
    public static String withPreviewScript(String generatedDocument, long revision) {
        if(revision<1)throw new IllegalArgumentException("Invalid preview revision");
        var end=new MarkupWriter(); end.end("body");
        int offset=generatedDocument.lastIndexOf(end.toString());
        if(offset<0)throw new IllegalArgumentException("Expected a Linotype-generated document");
        var script=new MarkupWriter();
        script.start("script"); script.attribute("src","/.linotype/reload.js?v="+revision);
        script.attribute("defer",null); script.finish(); script.end("script"); script.newline();
        return generatedDocument.substring(0,offset)+script+generatedDocument.substring(offset);
    }

    private static void open(MarkupWriter writer, String name) { writer.start(name); writer.finish(); }
    private static void empty(MarkupWriter writer, String name, String... attributes) {
        writer.start(name);
        for (int i = 0; i < attributes.length; i += 2) writer.attribute(attributes[i], attributes[i + 1]);
        writer.finish();
    }
    private static void render(Element e, MarkupWriter writer, StringBuilder css, Set<String> ids, Set<String> bindings, int[] sequence) {
        String tag = e.tag().name().toLowerCase(Locale.ROOT); writer.start(tag);
        if (e.id() != null) {
            if (!ids.add(e.id())) throw new IllegalArgumentException("Duplicate ID: " + e.id());
            writer.attribute("id", e.id());
        }
        String classes = e.attributes().getOrDefault("class", "");
        if (!e.style().isEmpty()) {
            String cls = "lt" + sequence[0]++; classes = (classes + " " + cls).strip(); css.append('.').append(cls).append(" { ");
            e.style().forEach((k,v) -> {
                if (!k.matches("[a-z-]+") || !v.matches("[a-zA-Z0-9 #,.-]+")) throw new IllegalArgumentException("Invalid style value");
                css.append(k).append(": ").append(v).append("; ");
            }); css.append("}\n");
        }
        if (!classes.isEmpty()) writer.attribute("class", classes);
        e.attributes().forEach((k,v) -> { if (!k.equals("class")) writer.attribute(k,v); if(k.equals("data-linotype-input")||k.equals("data-linotype-change")||k.equals("data-linotype-select"))bindings.add(v); });
        if (e.tag() == Element.Tag.BUTTON && !e.attributes().containsKey("type")) writer.attribute("type", "button");
        if (e.clickHandler() != null) { bindings.add(e.clickHandler()); writer.attribute("data-linotype-click", e.clickHandler()); }
        writer.finish();
        if (e.tag() == Element.Tag.IMG || e.tag() == Element.Tag.BR || e.tag() == Element.Tag.INPUT) { writer.newline(); return; }
        writer.text(e.text());
        for (var child : e.children()) render(child, writer, css, ids, bindings, sequence);
        writer.end(tag); writer.newline();
    }
}
