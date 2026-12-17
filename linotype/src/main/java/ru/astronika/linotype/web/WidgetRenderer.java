package ru.astronika.linotype.web;

import ru.astronika.linotype.core.ProjectModel.*;
import static ru.astronika.linotype.web.Element.*;
import static ru.astronika.linotype.web.Element.Tag.*;
import java.util.*;

final class WidgetRenderer {
    private WidgetRenderer(){}
    static boolean needed(Node node){
        return Set.of(Kind.TABS,Kind.DIALOG,Kind.MENU,Kind.CONTEXT_MENU).contains(node.kind())||node.children().stream().anyMatch(WidgetRenderer::needed);
    }
    static Element render(Node model,Element[] content){
        return switch(model.kind()){
            case TAB -> group(content).cssClass("lt-tab-panel").attr("role","tabpanel");
            case TABS -> tabs(model,content);
            case DIALOG -> dialog(model,content);
            case MENU,CONTEXT_MENU -> menu(model,content);
            default -> throw new IllegalArgumentException("Not a widget");
        };
    }
    private static Element tabs(Node model,Element[] content){
        var buttons=new ArrayList<Element>();
        var panels=new ArrayList<Element>();
        for(int i=0;i<content.length;i++){
            var tab=model.children().get(i);
            String buttonId=tab.id()+"-lt-tab";
            boolean active=tab.id().equals(model.reference());
            buttons.add(button(tab.text()).id(buttonId).attr("role","tab").attr("aria-controls",tab.id())
                .attr("aria-selected",Boolean.toString(active)).attr("tabindex",active?"0":"-1"));
            var panel=content[i].attr("aria-labelledby",buttonId).attr("tabindex","0");
            panels.add(active?panel:panel.attr("hidden","hidden"));
        }
        return group(group(buttons.toArray(Element[]::new)).cssClass("lt-tab-list").attr("role","tablist")
            .attr("aria-label",model.text()),group(panels.toArray(Element[]::new)))
            .cssClass("lt-tabs").attr("data-lt-tabs","true").attr("data-active-tab",model.reference());
    }
    private static Element dialog(Node model,Element[] content){
        String id=model.id()+"-lt-dialog";
        return group(button(model.text()).attr("data-lt-dialog-open",id).attr("aria-haspopup","dialog").attr("aria-controls",id),
            node(DIALOG,subheading(model.text()),group(content),button("Close").attr("data-lt-dialog-close","true"))
                .id(id).cssClass("lt-dialog").attr("aria-label",model.text())).cssClass("lt-dialog-root");
    }
    private static Element menu(Node model,Element[] content){
        boolean context=model.kind()==Kind.CONTEXT_MENU;
        String id=model.id()+"-lt-popup";
        var actions=new ArrayList<Element>();
        for(int i=context?1:0;i<content.length;i++)actions.add(content[i].attr("role","menuitem").attr("tabindex","-1"));
        var trigger=button(model.text()).attr("data-lt-menu-trigger","true").attr("aria-haspopup","menu")
            .attr("aria-expanded","false").attr("aria-controls",id);
        var popup=group(actions.toArray(Element[]::new)).id(id).cssClass("lt-menu-popup")
            .attr("role","menu").attr("aria-label",model.text()).attr("hidden","hidden");
        return (context?group(group(content[0]).attr("data-lt-context-surface","true").attr("tabindex","0")
                .attr("aria-label",model.text()),trigger,popup):group(trigger,popup))
                .cssClass("lt-menu").attr("data-lt-menu","true");
    }
    static void styles(Css css){
        css.rule(".lt-tabs [hidden],.lt-menu [hidden]","display","none!important")
            .rule(".lt-tab-list","display","flex","flex-wrap","wrap","gap","4px","border-bottom","1px solid #999")
            .rule(".lt-tab-list button","padding","8px 12px","cursor","pointer")
            .rule(".lt-tab-list [aria-selected=true]","font-weight","bold","border-bottom","3px solid currentColor")
            .rule(".lt-tab-panel","padding","12px 0")
            .rule(".lt-dialog","max-width","min(90vw,36rem)","max-height","85vh","overflow","auto","padding","20px","border","1px solid #999","border-radius","8px")
            .rule(".lt-dialog::backdrop","background","rgba(0,0,0,.45)")
            .rule(".lt-menu","position","relative","min-width","0")
            .rule(".lt-menu-popup","position","fixed","z-index","1000","display","flex","flex-direction","column","gap","2px","padding","6px","min-width","120px","max-width","calc(100vw - 16px)","max-height","calc(100vh - 16px)","overflow","auto","background","Canvas","color","CanvasText","border","1px solid #999","border-radius","6px","box-shadow","0 4px 16px rgba(0,0,0,.15)")
            .rule(".lt-menu-popup button","text-align","start","padding","8px 12px","cursor","pointer")
            .rule("[data-lt-context-surface]","padding","12px","border","1px dashed #999");
    }
}
