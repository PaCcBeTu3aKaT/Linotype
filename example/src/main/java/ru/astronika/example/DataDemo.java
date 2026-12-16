package ru.astronika.example;

import ru.astronika.linotype.core.*;
import ru.astronika.linotype.core.ProjectModel.*;
import ru.astronika.linotype.core.DataSpec.Item;
import ru.astronika.linotype.client.ClientBackends;
import ru.astronika.linotype.web.ProjectExporter;
import static ru.astronika.linotype.ui.Ui.*;
import java.util.List;
import java.nio.file.Path;

public final class DataDemo {
    public static void main(String[] args)throws Exception{
        var source=Path.of(args[0]).toAbsolutePath().normalize();
        var rows=new DataSpec(List.of("Product","Version"),List.of(
            Item.row("orbita","Orbita","1.0"),Item.row("linotype","Linotype","0.6.1"),Item.row("irkut","Irkut","2.2")),"");
        var categories=new DataSpec(List.of(),List.of(Item.row("all","All"),Item.row("tools","Tools")),"all");
        var treeData=new DataSpec(List.of(),List.of(Item.branch("project","Project",true,
            Item.branch("src","Source",false,Item.row("main","Main.java")),Item.row("readme","README.md"))),"");
        var root=column("root",heading("title","Data views"),
            row("tools",button("sort","Sort","sort"),button("filter","Filter","filter"),button("restore","Restore","restore")),
            table("products","Products","tableChanged",rows),
            dataList("categories","Categories","listChanged",categories),
            tree("files","Files","treeChanged",treeData),
            label("selection","None"),button("refresh","Refresh tree","refresh"));
        var model=new ProjectModel(1,"Data views",List.of(new Page("","Data views","en",root)),List.of(),source.getFileName().toString(),"initialize");
        ProjectExporter.build(model,source.getParent(),Path.of(args[1]),ClientBackends.find("teavm"));
    }
}
