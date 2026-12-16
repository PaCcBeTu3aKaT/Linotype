package ru.astronika.linotype.web;

import ru.astronika.linotype.Site;

/** Serializes markup tokens. It does not contain document templates. */
final class MarkupWriter {
    private final StringBuilder output = new StringBuilder();
    void documentType(String name) { output.append('<').append('!').append("doctype ").append(name).append('>'); }
    void start(String name) { output.append('<').append(name); }
    void attribute(String name, String value) {
        output.append(' ').append(name);
        if (value != null) output.append('=').append('"').append(Site.escape(value)).append('"');
    }
    void finish() { output.append('>'); }
    void end(String name) { output.append('<').append('/').append(name).append('>'); }
    void text(String text) { output.append(Site.escape(text)); }
    void newline() { output.append('\n'); }
    @Override public String toString() { return output.toString(); }
}
