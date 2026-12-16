package ru.astronika.linotype.web;

import java.util.*;

/** Typed styling API: no raw CSS input is required. */
public final class Style {
    private final Map<String,String> values = new LinkedHashMap<>();
    private Style put(String key, String value) { values.put(key,value); return this; }
    private static String px(int n) { if(n<0 || n>10000) throw new IllegalArgumentException("Invalid size"); return n+"px"; }
    private static String color(int rgb) { if(rgb<0 || rgb>0xffffff) throw new IllegalArgumentException("Invalid RGB"); return "#%06x".formatted(rgb); }
    public Style background(int rgb) { return put("background-color",color(rgb)); }
    public Style foreground(int rgb) { return put("color",color(rgb)); }
    public Style padding(int n) { return put("padding",px(n)); }
    public Style marginTop(int n) { return put("margin-top",px(n)); }
    public Style maxWidth(int n) { return put("max-width",px(n)); }
    public Style fontSize(int n) { return put("font-size",px(n)); }
    public Style radius(int n) { return put("border-radius",px(n)); }
    public Style gap(int n) { return put("gap",px(n)); }
    public Style center() { return put("margin-inline","auto"); }
    public Style row() { return put("display","flex").put("flex-wrap","wrap").put("align-items","center"); }
    public Style column() { return put("display","flex").put("flex-direction","column"); }
    public Style systemFont() { return put("font-family","system-ui, sans-serif"); }
    public Style borderless() { return put("border","0"); }
    public Style pointer() { return put("cursor","pointer"); }
    public Style bold() { return put("font-weight","700"); }
    Map<String,String> snapshot() { return Collections.unmodifiableMap(new LinkedHashMap<>(values)); }
}
