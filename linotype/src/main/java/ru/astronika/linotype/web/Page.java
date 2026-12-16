package ru.astronika.linotype.web;
import java.util.Objects;
public record Page(String title, String language, Element root) {
    public Page { Objects.requireNonNull(title); Objects.requireNonNull(root); if(language==null || !language.matches("[a-zA-Z]{2,8}(-[a-zA-Z0-9]{1,8})*")) throw new IllegalArgumentException("Invalid language"); }
}
