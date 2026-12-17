package ru.astronika.linotype.web;

import java.util.*;

/** Immutable semantic page node. No raw HTML escape hatch. */
public record Element(Tag tag, String id, String text, Map<String,String> style,
                      List<Element> children, String clickHandler, Map<String,String> attributes) {
    public enum Tag { MAIN, SECTION, DIV, H1, H2, H3, P, SPAN, BUTTON, HEADER, NAV, FOOTER,
        ARTICLE, A, IMG, FIGURE, FIGCAPTION, SMALL, STRONG, DL, DT, DD, BR, UL, LI, CODE, PRE, FORM, LABEL, INPUT, TEXTAREA, SELECT, OPTION, TABLE, CAPTION, THEAD, TBODY, TR, TH, TD, DETAILS, SUMMARY, DIALOG }
    public Element(Tag tag,String id,String text,Map<String,String> style,List<Element> children,String clickHandler) {
        this(tag,id,text,style,children,clickHandler,Map.of());
    }
    public Element {
        Objects.requireNonNull(tag); Objects.requireNonNull(text);
        style=Collections.unmodifiableMap(new LinkedHashMap<>(style)); children=List.copyOf(children);
        attributes=Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
        if(id!=null && !id.matches("[A-Za-z][A-Za-z0-9_-]*")) throw new IllegalArgumentException("Invalid ID: "+id);
        if(clickHandler!=null && (tag!=Tag.BUTTON || !clickHandler.matches("[A-Za-z][A-Za-z0-9_]*"))) throw new IllegalArgumentException("Invalid click handler");
        attributes.forEach(Element::validateAttribute);
        if(attributes.containsKey("data-linotype-select")&&tag!=Tag.DIV)throw new IllegalArgumentException("Selection requires a data view container");
        if((attributes.containsKey("data-linotype-input")||attributes.containsKey("data-linotype-change"))&&!Set.of(Tag.INPUT,Tag.SELECT,Tag.TEXTAREA).contains(tag))throw new IllegalArgumentException("Input/change event requires a form control");
        if ((tag==Tag.IMG || tag==Tag.BR || tag==Tag.INPUT) && (!text.isEmpty() || !children.isEmpty())) throw new IllegalArgumentException("Void element has content");
    }
    private static void validateAttribute(String key,String value) {
        Objects.requireNonNull(value);
        if (!key.matches("class|href|src|alt|title|width|height|loading|role|tabindex|for|name|type|maxlength|required|checked|selected|disabled|min|max|step|rows|scope|open|hidden|autofocus|action|method|enctype|value|aria-[a-z-]+|data-[a-z0-9-]+") || key.equals("data-linotype-click")) throw new IllegalArgumentException("Unsupported attribute: "+key);
        if(key.equals("data-linotype-input")||key.equals("data-linotype-change")||key.equals("data-linotype-select")){
            if(!value.matches("[A-Za-z][A-Za-z0-9_]*"))throw new IllegalArgumentException("Invalid event handler");
        }
        if (key.equals("href") || key.equals("src") || key.equals("action")) {
            if (value.isBlank() || value.chars().anyMatch(c->c<=32 || c==127) || value.contains("\\") || value.startsWith("//") || (value.contains(":") && !value.startsWith("https://") && !((key.equals("href") || key.equals("action")) && value.matches("mailto:[A-Za-z0-9._+%-]+@[A-Za-z0-9.-]+")))) throw new IllegalArgumentException("Unsafe URL: "+value);
        }
    }
    public static Element node(Tag tag,Element... children) { return new Element(tag,null,"",Map.of(),List.of(children),null); }
    public static Element text(Tag tag,String text) { return new Element(tag,null,text,Map.of(),List.of(),null); }
    public static Element main(Element... children) { return node(Tag.MAIN,children); }
    public static Element section(Element... children) { return node(Tag.SECTION,children); }
    public static Element div(Element... children) { return node(Tag.DIV,children); }
    public static Element heading(String text) { return text(Tag.H1,text); }
    public static Element subheading(String text) { return text(Tag.H2,text); }
    public static Element paragraph(String text) { return text(Tag.P,text); }
    public static Element span(String text) { return text(Tag.SPAN,text); }
    public static Element button(String text) { return text(Tag.BUTTON,text); }
    public static Element link(String label,String href) { return text(Tag.A,label).attr("href",href); }
    public static Element image(String src,String alt) { return node(Tag.IMG).attr("src",src).attr("alt",alt); }
    // Component-oriented constructors. Browser tag names stay in the target adapter.
    public static Element mailLink(String label,String address) { return link(label,"mailto:"+address); }
    public static Element mailForm(String id,String recipient,Element... items) {
        if(!recipient.matches("[A-Za-z0-9._+%-]+@[A-Za-z0-9.-]+")) throw new IllegalArgumentException("Invalid email");
        return node(Tag.FORM,items).id(id).attr("data-mail-recipient",recipient).attr("action","mailto:"+recipient).attr("method","post").attr("enctype","text/plain");
    }
    public static Element label(String text,String field) {return text(Tag.LABEL,text).attr("for",field);}
    public static Element textInput(String name,int max) {return node(Tag.INPUT).id(name).attr("name",name).attr("type","text").attr("maxlength",Integer.toString(max)).attr("required","required");}
    public static Element textArea(String name,int max) {return node(Tag.TEXTAREA).id(name).attr("name",name).attr("rows","6").attr("maxlength",Integer.toString(max)).attr("required","required");}
    public static Element selectField(String name,String... options) {
        return node(Tag.SELECT,Arrays.stream(options).map(v->text(Tag.OPTION,v).attr("value",v)).toArray(Element[]::new)).id(name).attr("name",name);
    }
    public static Element submitButton(String title) {return button(title).attr("type","submit");}
    public static Element banner(Element... items) { return node(Tag.HEADER, items); }
    public static Element navigation(Element... items) { return node(Tag.NAV, items); }
    public static Element pageFooter(Element... items) { return node(Tag.FOOTER, items); }
    public static Element article(Element... items) { return node(Tag.ARTICLE, items); }
    public static Element group(Element... items) { return node(Tag.DIV, items); }
    public static Element inlineGroup(Element... items) { return node(Tag.SPAN, items); }
    public static Element compactGroup(Element... items) { return node(Tag.SMALL, items); }
    public static Element compactText(String value) { return text(Tag.SMALL, value); }
    public static Element emphasis(String value) { return text(Tag.STRONG, value); }
    public static Element lineBreak() { return node(Tag.BR); }
    public static Element titleGroup(Element... items) { return node(Tag.H1, items); }
    public static Element subsectionTitle(Element... items) { return node(Tag.H3, items); }
    public static Element textGroup(Element... items) { return node(Tag.P, items); }
    public static Element illustration(Element... items) { return node(Tag.FIGURE, items); }
    public static Element illustrationCaption(String value) { return text(Tag.FIGCAPTION, value); }
    public static Element termList(Element... items) { return node(Tag.DL, items); }
    public static Element term(String value) { return text(Tag.DT, value); }
    public static Element definition(String value) { return text(Tag.DD, value); }
    public static Element list(Element... items) { return node(Tag.UL, items); }
    public static Element listItem(Element... items) { return node(Tag.LI, items); }
    public static Element listItem(String value) { return text(Tag.LI, value); }
    public static Element codeBlock(Element... items) { return node(Tag.PRE, items); }
    public static Element inlineCode(String value) { return text(Tag.CODE, value); }
    public static Element linkGroup(String href, Element... items) { return node(Tag.A, items).attr("href", href); }
    public Element id(String id) { return new Element(tag,id,text,style,children,clickHandler,attributes); }
    public Element styled(Style style) { return new Element(tag,id,text,style.snapshot(),children,clickHandler,attributes); }
    public Element onClick(String method) { return new Element(tag,id,text,style,children,Objects.requireNonNull(method),attributes); }
    public Element onInput(String method){return attr("data-linotype-input",method);}
    public Element onChange(String method){return attr("data-linotype-change",method);}
    public Element cssClass(String value) { return attr("class",value); }
    public Element attr(String key,String value) { var copy=new LinkedHashMap<>(attributes);copy.put(key,value);return new Element(tag,id,text,style,children,clickHandler,copy); }
}
