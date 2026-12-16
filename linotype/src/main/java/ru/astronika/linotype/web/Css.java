package ru.astronika.linotype.web;

import java.util.*;
import java.util.function.Consumer;

/** Structured stylesheet API for trusted Java project authors; no raw rule blocks. */
public final class Css {
    private final StringBuilder output = new StringBuilder();
    public Css rule(String selector,String... declarations) {
        if(selector.isBlank() || selector.matches("(?s).*[{};\\x00-\\x1f].*")) throw new IllegalArgumentException("Invalid selector");
        if(declarations.length%2!=0) throw new IllegalArgumentException("Expected property/value pairs");
        output.append(selector).append(" {\n");
        for(int i=0;i<declarations.length;i+=2) {
            String key=declarations[i], value=declarations[i+1];
            if(!key.matches("(?:--)?[a-z][a-z0-9-]*") || value.isBlank() || value.matches("(?s).*[{};<>\\x00-\\x1f].*")) throw new IllegalArgumentException("Invalid CSS declaration: "+key);
            output.append("  ").append(key).append(": ").append(value).append(";\n");
        }
        output.append("}\n"); return this;
    }
    public Css media(String condition, Consumer<Css> rules) {
        if(condition.isBlank() || condition.matches("(?s).*[{};<>\\x00-\\x1f].*")) throw new IllegalArgumentException("Invalid media condition");
        Css nested=new Css(); rules.accept(nested);
        output.append("@media ").append(condition).append(" {\n").append(nested.render()).append("}\n");return this;
    }
    public Css keyframes(String name, Consumer<Css> frames) {
        if(!name.matches("[a-zA-Z][a-zA-Z0-9_-]*")) throw new IllegalArgumentException("Invalid animation name");
        Css nested = new Css(); frames.accept(nested);
        output.append("@keyframes ").append(name).append(" {\n").append(nested.render()).append("}\n");
        return this;
    }
    /** Local font resource, serialized by the stylesheet target. */
    public Css fontFace(String family,String path,int weight,boolean italic) {
        if(!family.matches("[A-Za-z0-9 -]+")||!path.matches("[A-Za-z0-9_/-]+\\.(?:ttf|woff2)")||path.contains("..")||weight<100||weight>900)
            throw new IllegalArgumentException("Invalid font resource");
        return rule("@font-face","font-family","\""+family+"\"","src","url(\""+path+"\")","font-weight",Integer.toString(weight),"font-style",italic?"italic":"normal","font-display","swap");
    }
    public Css pageTransitions() {output.append("@view-transition {\n  navigation: auto;\n}\n"); return this;}
    public String render() { return output.toString(); }
}
