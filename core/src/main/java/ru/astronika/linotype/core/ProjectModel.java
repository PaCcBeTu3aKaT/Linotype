package ru.astronika.linotype.core;

import java.util.*;

/** Target-independent, versioned project data. No DOM, JavaFX or renderer dependency. */
public record ProjectModel(int schemaVersion, String name, List<Page> pages,
                           List<Resource> resources, String clientSource, String initializer) {
    public ProjectModel(int schemaVersion,String name,List<Page> pages,List<Resource> resources,String clientSource){
        this(schemaVersion,name,pages,resources,clientSource,null);
    }
    public static final int SCHEMA = 1;

    public enum Kind { COLUMN, ROW, GRID, STACK, SECTION, LIST, LIST_ITEM, HEADING, SUBHEADING, TEXT, BUTTON, TEXT_FIELD, CHECK_BOX, SELECT, RANGE, TABLE, DATA_LIST, TREE, TABS, TAB, DIALOG, MENU, CONTEXT_MENU, PAGE_LINK, EXTERNAL_LINK, IMAGE }

    public record Node(String id, Kind kind, String text, String reference,
                       String handler, List<Node> children, NodeStyle style, Map<NodeStyle.Viewport,NodeStyle> responsive, ControlSpec control, DataSpec data) {
        public Node(String id,Kind kind,String text,String reference,String handler,List<Node> children,NodeStyle style,Map<NodeStyle.Viewport,NodeStyle> responsive,ControlSpec control){
            this(id,kind,text,reference,handler,children,style,responsive,control,null);
        }
        public Node(String id,Kind kind,String text,String reference,String handler,List<Node> children,NodeStyle style,Map<NodeStyle.Viewport,NodeStyle> responsive){
            this(id,kind,text,reference,handler,children,style,responsive,null);
        }
        public Node(String id, Kind kind, String text, String reference, String handler, List<Node> children) {
            this(id,kind,text,reference,handler,children,NodeStyle.empty(),Map.of());
        }
        public Node {
            identifier(id);
            Objects.requireNonNull(kind);
            Objects.requireNonNull(text);
            children = List.copyOf(children);
            style=style==null?NodeStyle.empty():style;
            var variants=new EnumMap<NodeStyle.Viewport,NodeStyle>(NodeStyle.Viewport.class);
            if(responsive!=null)responsive.forEach((key,value)->variants.put(Objects.requireNonNull(key),Objects.requireNonNull(value)));
            responsive=Collections.unmodifiableMap(variants);
            boolean container = Set.of(Kind.COLUMN, Kind.ROW, Kind.GRID, Kind.STACK, Kind.SECTION, Kind.LIST, Kind.LIST_ITEM, Kind.TABS, Kind.TAB, Kind.DIALOG, Kind.MENU, Kind.CONTEXT_MENU).contains(kind);
            boolean namedContainer=Set.of(Kind.TABS,Kind.TAB,Kind.DIALOG,Kind.MENU,Kind.CONTEXT_MENU).contains(kind);
            if(namedContainer&&text.isBlank())throw new IllegalArgumentException("Component requires accessible label: "+id);
            if(kind==Kind.TABS&&(children.isEmpty()||children.stream().anyMatch(c->c.kind()!=Kind.TAB)))throw new IllegalArgumentException("Tabs require tab children");
            if(kind!=Kind.TABS&&children.stream().anyMatch(c->c.kind()==Kind.TAB))throw new IllegalArgumentException("Tab requires tabs parent");
            if(kind==Kind.MENU&&(children.isEmpty()||children.stream().anyMatch(c->c.kind()!=Kind.BUTTON)))throw new IllegalArgumentException("Menu requires action buttons");
            if(kind==Kind.CONTEXT_MENU&&(children.size()<2||children.subList(1,children.size()).stream().anyMatch(c->c.kind()!=Kind.BUTTON)))throw new IllegalArgumentException("Context menu requires a surface followed by action buttons");
            if(kind==Kind.LIST && children.stream().anyMatch(child->child.kind()!=Kind.LIST_ITEM))
                throw new IllegalArgumentException("List requires list items: "+id);
            if(kind!=Kind.LIST && children.stream().anyMatch(child->child.kind()==Kind.LIST_ITEM))
                throw new IllegalArgumentException("List item requires list parent: "+id);
            if (!container && !children.isEmpty()) throw new IllegalArgumentException("Leaf node has children: " + id);
            if (container && !namedContainer && !text.isEmpty()) throw new IllegalArgumentException("Container has text: " + id);
            if (Set.of(Kind.PAGE_LINK, Kind.EXTERNAL_LINK, Kind.IMAGE).contains(kind)) {
                if (reference == null) throw new IllegalArgumentException("Missing reference: " + id);
            } else if (kind==Kind.TABS) {
                if(reference==null||children.stream().noneMatch(c->c.id().equals(reference)))throw new IllegalArgumentException("Unknown initial tab: "+reference);
            } else if (reference != null) throw new IllegalArgumentException("Unexpected reference: " + id);
            if (kind == Kind.EXTERNAL_LINK && (!reference.startsWith("https://") || reference.chars().anyMatch(c -> c <= 32 || c == 127) || reference.contains("\\")))
                throw new IllegalArgumentException("Expected HTTPS link: " + id);
            boolean isControl=Set.of(Kind.TEXT_FIELD,Kind.CHECK_BOX,Kind.SELECT,Kind.RANGE).contains(kind);
            if(isControl){
                Objects.requireNonNull(control,"Missing control specification");
                if(text.isBlank())throw new IllegalArgumentException("Control requires label: "+id);
                control.validate(kind);
            }else if(control!=null)throw new IllegalArgumentException("Unexpected control specification");
            boolean isData=Set.of(Kind.TABLE,Kind.DATA_LIST,Kind.TREE).contains(kind);
            if(isData){
                Objects.requireNonNull(data,"Missing data specification");
                if(text.isBlank())throw new IllegalArgumentException("Data view requires label");
                data.validate(kind);
            }else if(data!=null)throw new IllegalArgumentException("Unexpected data specification");
            if (kind == Kind.BUTTON || isControl || isData) {
                if (handler == null) throw new IllegalArgumentException("Missing button handler: " + id);
                if(!handler.matches("[A-Za-z][A-Za-z0-9_]*"))throw new IllegalArgumentException("Invalid handler: "+handler);
            } else if (handler != null) throw new IllegalArgumentException("Unexpected handler: " + id);
        }

        public Node styled(NodeStyle value) {
            return new Node(id,kind,text,reference,handler,children,Objects.requireNonNull(value),responsive,control,data);
        }
        public Node at(NodeStyle.Viewport viewport,NodeStyle value) {
            var copy=new EnumMap<NodeStyle.Viewport,NodeStyle>(NodeStyle.Viewport.class);
            copy.putAll(responsive);copy.put(viewport,value);
            return new Node(id,kind,text,reference,handler,children,style,copy,control,data);
        }

        public static Node container(String id, Kind kind, Node... children) {
            return new Node(id, kind, "", null, null, List.of(children));
        }

        public static Node text(String id, Kind kind, String text) {
            return new Node(id, kind, text, null, null, List.of());
        }

        public static Node link(String id, String label, String route) {
            return new Node(id, Kind.PAGE_LINK, label, route, null, List.of());
        }

        public static Node externalLink(String id, String label, String url) {
            return new Node(id, Kind.EXTERNAL_LINK, label, url, null, List.of());
        }

        public static Node image(String id, String alt, String resource) {
            return new Node(id, Kind.IMAGE, alt, resource, null, List.of());
        }

        public static Node control(String id,Kind kind,String label,String handler,ControlSpec spec){
            return new Node(id,kind,label,null,handler,List.of(),NodeStyle.empty(),Map.of(),spec);
        }

        public static Node dataView(String id,Kind kind,String label,String handler,DataSpec spec){
            return new Node(id,kind,label,null,handler,List.of(),NodeStyle.empty(),Map.of(),null,spec);
        }

        public static Node namedContainer(String id,Kind kind,String label,String initial,Node... children){
            if(!Set.of(Kind.TABS,Kind.TAB,Kind.DIALOG,Kind.MENU,Kind.CONTEXT_MENU).contains(kind))throw new IllegalArgumentException("Not a named container");
            return new Node(id,kind,label,initial,null,List.of(children));
        }

        public static Node button(String id, String label, String handler) {
            return new Node(id, Kind.BUTTON, label, null, handler, List.of());
        }
    }

    public record Page(String route, String title, String language, Node root) {
        public Page {
            Objects.requireNonNull(route);
            if (!route.isEmpty() && !route.matches("[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)*"))
                throw new IllegalArgumentException("Invalid route: " + route);
            if (title == null || title.isBlank()) throw new IllegalArgumentException("Missing page title");
            if (language == null || !language.matches("[A-Za-z]{2,8}(-[A-Za-z0-9]{1,8})*"))
                throw new IllegalArgumentException("Invalid language");
            Objects.requireNonNull(root);
            if(root.kind()==Kind.LIST_ITEM||root.kind()==Kind.TAB)throw new IllegalArgumentException("List item cannot be page root");
        }
    }

    public record Resource(String name, String source) {
        public Resource {
            relativePath(name); relativePath(source);
            if (Set.of("style.css", "client.js", "linotype-widgets.js").contains(name)) throw new IllegalArgumentException("Reserved resource name");
        }
    }

    public ProjectModel {
        if (schemaVersion != SCHEMA) throw new IllegalArgumentException("Unsupported project schema: " + schemaVersion);
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Missing project name");
        pages = List.copyOf(pages);
        resources = List.copyOf(resources);
        if (clientSource != null) {
            relativePath(clientSource);
            if (!clientSource.endsWith(".java")) throw new IllegalArgumentException("Expected Java client source");
        }
        if(initializer!=null&&(clientSource==null||!initializer.matches("[A-Za-z][A-Za-z0-9_]*")))throw new IllegalArgumentException("Invalid project initializer");
        var routes = new HashSet<String>();
        for (var p : pages) if (!routes.add(p.route)) throw new IllegalArgumentException("Duplicate route: " + p.route);
        if (!routes.contains("")) throw new IllegalArgumentException("Missing home page");
        var names = new HashSet<String>();
        for (var r : resources) if (!names.add(r.name)) throw new IllegalArgumentException("Duplicate resource: " + r.name);
        for (var p : pages) validate(p.root, new HashSet<>(), routes, names, clientSource != null, 0);
    }

    private static void validate(Node node, Set<String> ids, Set<String> routes, Set<String> resources, boolean client, int depth) {
        if (depth > 100) throw new IllegalArgumentException("Component nesting exceeds 100");
        if (!ids.add(node.id)) throw new IllegalArgumentException("Duplicate node ID: " + node.id);
        if (node.kind == Kind.PAGE_LINK && !routes.contains(node.reference)) throw new IllegalArgumentException("Unknown route: " + node.reference);
        if (node.kind == Kind.IMAGE && !resources.contains(node.reference)) throw new IllegalArgumentException("Unknown resource: " + node.reference);
        if (node.handler != null && !client) throw new IllegalArgumentException("Interactive component requires Java client source: " + node.id);
        for (var child : node.children) validate(child, ids, routes, resources, client, depth + 1);
    }

    private static void identifier(String value) {
        if (value == null || !value.matches("[A-Za-z][A-Za-z0-9_-]*")) throw new IllegalArgumentException("Invalid identifier: " + value);
    }

    public static void relativePath(String value) {
        if (value == null || !value.matches("[A-Za-z0-9_-][A-Za-z0-9_.-]*(?:/[A-Za-z0-9_-][A-Za-z0-9_.-]*)*"))
            throw new IllegalArgumentException("Unsafe project path: " + value);
        for (var part : value.split("/")) {
            if (part.endsWith(".") || part.equals("..")) throw new IllegalArgumentException("Unsafe project path: " + value);
        }
    }
}
