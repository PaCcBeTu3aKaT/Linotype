package ru.astronika.linotype.web;

import ru.astronika.linotype.core.*;
import ru.astronika.linotype.core.ProjectModel.Node;
import static ru.astronika.linotype.web.Element.*;
import static ru.astronika.linotype.web.Element.Tag.*;

/** Initial semantic browser view; no embedded markup. */
final class DataRenderer {
    private DataRenderer(){}
    static Element render(Node node){
        var data=node.data();
        var body=switch(node.kind()){
            case TABLE -> node(TABLE,
                node(THEAD,node(TR,data.columns().stream().map(c->text(TH,c).attr("scope","col")).toArray(Element[]::new))),
                node(TBODY,data.items().stream().map(i->tableRow(i,data.selectedKey())).toArray(Element[]::new))
            ).attr("aria-label",node.text());
            case DATA_LIST,TREE -> items(data.items(),data.selectedKey(),node.kind()==ProjectModel.Kind.TREE);
            default -> throw new IllegalArgumentException("Not a data view");
        };
        return group(body).cssClass("lt-data").attr("role","group").attr("aria-label",node.text())
            .attr("data-lt-kind",node.kind().name()).attr("data-selected-key",data.selectedKey())
            .attr("data-linotype-select",node.handler());
    }
    private static Element choice(DataSpec.Item item,String selected){
        return button(item.cells().getFirst()).attr("data-lt-key",item.key())
            .attr("aria-pressed",Boolean.toString(item.key().equals(selected)));
    }
    private static Element tableRow(DataSpec.Item item,String selected){
        var cells=new Element[item.cells().size()];
        cells[0]=node(TD,choice(item,selected));
        for(int i=1;i<cells.length;i++)cells[i]=text(TD,item.cells().get(i));
        return node(TR,cells);
    }
    private static Element items(java.util.List<DataSpec.Item> values,String selected,boolean tree){
        return list(values.stream().map(i->{
            if(tree&&!i.children().isEmpty()){
                var branch=node(DETAILS,node(SUMMARY,span(i.cells().getFirst())),
                    group(choice(i,selected),items(i.children(),selected,true))).attr("data-lt-branch",i.key());
                if(i.expanded())branch=branch.attr("open","open");
                return listItem(branch);
            }
            return listItem(choice(i,selected));
        }).toArray(Element[]::new));
    }
}
