package ru.astronika.example;

import ru.astronika.linotype.core.DataSpec;
import ru.astronika.linotype.core.DataSpec.Item;
import ru.astronika.linotype.core.ProjectModel.Kind;
import ru.astronika.linotype.ui.*;
import ru.astronika.linotype.client.Browser;
import java.util.*;

public final class DataClient {
    private static final List<Item> all=List.of(Item.row("orbita","Orbita","1.0"),
        Item.row("linotype","Linotype","0.6.1"),Item.row("irkut","Irkut","2.2"));
    private static final State<DataSpec> rows=State.of(new DataSpec(List.of("Product","Version"),all,""));
    public static void initialize(){DataViews.bind(rows,"products",Kind.TABLE);}
    public static void tableChanged(){
        String key=DataViews.selectedKey("products");
        rows.set(rows.get().select(key));Browser.text("selection",key);
    }
    public static void listChanged(){Browser.text("selection",DataViews.selectedKey("categories"));}
    public static void treeChanged(){Browser.text("selection",DataViews.selectedKey("files"));}
    public static void sort(){
        var sorted=new ArrayList<>(rows.get().items());
        sorted.sort(Comparator.comparing(i->i.cells().getFirst()));
        rows.set(rows.get().withItems(sorted));
    }
    public static void filter(){
        rows.set(rows.get().withItems(List.of(all.get(1))));
        Browser.text("selection",rows.get().selectedKey().isEmpty()?"None":rows.get().selectedKey());
    }
    public static void restore(){rows.set(rows.get().withItems(all));}
    public static void refresh(){
        var key=DataViews.selectedKey("files");
        DataViews.replace("files",Kind.TREE,new DataSpec(List.of(),List.of(
            Item.branch("project","Project",true,
                Item.branch("src","Source",false,Item.row("main","Main.java"),Item.row("extra","Extra.java")),
                Item.row("readme","README.md"))),key));
    }
}
