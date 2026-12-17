package ru.astronika.linotype;

import ru.astronika.linotype.core.*;
import ru.astronika.linotype.core.ProjectModel.Page;
import ru.astronika.linotype.web.ProjectExporter;
import static ru.astronika.linotype.ui.Ui.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class WidgetTest {
    @TempDir Path temp;
    @Test void validatesStructureAndRoundTrips()throws Exception{
        assertThrows(IllegalArgumentException.class,()->tabs("tabs","Tabs","missing",tab("a","A",label("x","X"))));
        assertThrows(IllegalArgumentException.class,()->menu("menu","Menu",label("x","X")));
        var root=column("root",tabs("tabs","Tabs","a",tab("a","A",label("x","X")),tab("b","B",label("y","Y"))),
            dialog("dlg","Dialog",label("message","Hello")));
        var model=new ProjectModel(1,"Widgets",List.of(new Page("","Home","en",root)),List.of(),null);
        var file=temp.resolve("project.json");ProjectCodec.write(model,file);
        assertEquals(model,ProjectCodec.read(file));
        ProjectExporter.build(model,temp,temp.resolve("site"));
        var html=Files.readString(temp.resolve("site/index.html"));
        assertTrue(html.contains("role=\"tablist\""));assertTrue(html.contains("aria-controls=\"b\""));
        assertTrue(html.contains("hidden=\"hidden\""));assertTrue(html.contains("linotype-widgets.js"));
        assertTrue(Files.isRegularFile(temp.resolve("site/assets/linotype-widgets.js")));
        var plain=new ProjectModel(1,"Plain",List.of(new Page("","Home","en",label("plain","Plain"))),List.of(),null);
        ProjectExporter.build(plain,temp,temp.resolve("plain"));
        assertFalse(Files.exists(temp.resolve("plain/assets/linotype-widgets.js")));
    }

    @Test void unknownMenuHandlerIsRejected()throws Exception{
        Files.writeString(temp.resolve("Client.java"),"public class Client { public static void run(){} }");
        var model=new ProjectModel(1,"Menu",List.of(new Page("","Home","en",menu("menu","Menu",button("x","X","missing")))),List.of(),"Client.java");
        assertThrows(IllegalArgumentException.class,()->ProjectExporter.build(model,temp,temp.resolve("bad")));
    }
}
