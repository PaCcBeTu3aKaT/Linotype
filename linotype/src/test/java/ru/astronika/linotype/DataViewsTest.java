package ru.astronika.linotype;

import ru.astronika.linotype.core.*;
import ru.astronika.linotype.core.ProjectModel.*;
import ru.astronika.linotype.core.DataSpec.Item;
import ru.astronika.linotype.ui.Ui;
import ru.astronika.linotype.web.ProjectExporter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class DataViewsTest {
    @TempDir Path temp;
    @Test void keyedSelectionAndValidation(){
        var a=Item.row("a","A","1");var b=Item.row("b","B","2");
        var data=new DataSpec(List.of("Name","Value"),List.of(a,b),"b");
        assertEquals("b",data.withItems(List.of(b,a)).selectedKey());
        assertEquals("",data.withItems(List.of(a)).selectedKey());
        assertThrows(IllegalArgumentException.class,()->new DataSpec(List.of(),List.of(a,a),""));
        assertThrows(IllegalArgumentException.class,()->data.select("missing"));
        assertThrows(IllegalArgumentException.class,()->Ui.table("table","Table","select",new DataSpec(List.of("Name"),List.of(a),"")));
        assertThrows(IllegalArgumentException.class,()->Ui.dataList("list","List","select",new DataSpec(List.of(),List.of(Item.branch("a","A",true,Item.row("b","B"))),"")));
    }
    @Test void roundTripAndSemanticExport()throws Exception{
        Files.writeString(temp.resolve("Client.java"),"public class Client { public static void select(){} }");
        var root=Ui.column("root",
            Ui.table("table","Table","select",new DataSpec(List.of("Name","Value"),List.of(Item.row("a","A & B","1")),"a")),
            Ui.tree("tree","Tree","select",new DataSpec(List.of(),List.of(Item.branch("root","Root",true,Item.row("leaf","Leaf"))),"")));
        var model=new ProjectModel(1,"Data",List.of(new Page("","Data","en",root)),List.of(),"Client.java");
        var json=temp.resolve("project.json");ProjectCodec.write(model,json);
        assertEquals(model,ProjectCodec.read(json));
        ProjectExporter.build(model,temp,temp.resolve("site"));
        var html=Files.readString(temp.resolve("site/index.html"));
        assertTrue(html.contains("<table"));assertTrue(html.contains("scope=\"col\""));
        assertTrue(html.contains("A &amp; B"));assertTrue(html.contains("aria-pressed=\"true\""));
        assertTrue(html.contains("<details"));assertTrue(html.contains("data-linotype-select=\"select\""));
    }
}
