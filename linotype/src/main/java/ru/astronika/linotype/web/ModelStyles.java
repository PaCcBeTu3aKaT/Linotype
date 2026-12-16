package ru.astronika.linotype.web;

import ru.astronika.linotype.core.NodeStyle;
import ru.astronika.linotype.core.ProjectModel.Node;
import java.util.*;

/** Maps the neutral appearance model to CSS. Rules are scoped by generated classes. */
final class ModelStyles {
    private final Map<Appearance,String> classes=new LinkedHashMap<>();
    private record Appearance(NodeStyle base,Map<NodeStyle.Viewport,NodeStyle> variants) {}

    String classFor(Node node) {
        if(node.style().values().isEmpty()&&node.responsive().isEmpty())return "";
        return classes.computeIfAbsent(new Appearance(node.style(),node.responsive()),key->"lt-appearance-"+classes.size());
    }

    void write(Css css) {
        classes.forEach((style,name)->writeRule(css,"."+name,style.base()));
        // Wider rules first, so phone overrides tablet.
        for(var viewport:List.of(NodeStyle.Viewport.TABLET,NodeStyle.Viewport.PHONE)) {
            if(classes.keySet().stream().noneMatch(a->a.variants().containsKey(viewport)))continue;
            css.media("(max-width:"+viewport.maxWidth()+"px)",nested->classes.forEach((style,name)-> {
                if(style.variants().containsKey(viewport))writeRule(nested,"."+name,style.variants().get(viewport));
            }));
        }
    }

    private static void writeRule(Css css,String selector,NodeStyle style) {
        if(style.values().isEmpty())return;
        var properties=new ArrayList<String>();
        style.values().forEach((key,value)-> {
            String name=switch(key) {
                case BACKGROUND -> "background-color";
                case FOREGROUND -> "color";
                case BORDER_COLOR -> "border-color";
                case BORDER_WIDTH -> "border-width";
                case CORNER_RADIUS -> "border-radius";
                case PADDING -> "padding";
                case GAP -> "gap";
                case FONT_SIZE -> "font-size";
                case FONT_WEIGHT -> "font-weight";
                case MAX_WIDTH -> "max-width";
                case MIN_HEIGHT -> "min-height";
                case ALIGN -> "align-items";
                case JUSTIFY -> "justify-content";
                case TEXT_ALIGN -> "text-align";
                case GRID_COLUMNS -> "grid-template-columns";
            };
            String converted=switch(key) {
                case BACKGROUND,FOREGROUND,BORDER_COLOR -> value;
                case ALIGN,JUSTIFY -> switch(value) {
                    case "START" -> "flex-start";
                    case "END" -> "flex-end";
                    case "BETWEEN" -> "space-between";
                    default -> value.toLowerCase(Locale.ROOT);
                };
                case FONT_WEIGHT,TEXT_ALIGN -> value.toLowerCase(Locale.ROOT);
                case GRID_COLUMNS -> "repeat("+value+",minmax(0,1fr))";
                default -> value+"px";
            };
            properties.add(name);properties.add(converted);
            if(key==NodeStyle.Property.BORDER_WIDTH) {
                properties.add("border-style");properties.add("solid");
            }
        });
        css.rule(selector,properties.toArray(String[]::new));
    }
}
