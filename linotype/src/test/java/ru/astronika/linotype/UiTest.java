package ru.astronika.linotype;

import ru.astronika.linotype.ui.*;
import ru.astronika.linotype.core.*;
import ru.astronika.linotype.core.ProjectModel.*;
import ru.astronika.linotype.web.ProjectExporter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class UiTest {
    @TempDir Path temp;

    @Test void stateBindsImmediatelyNotifiesOnChangeAndUnsubscribes(){
        var state=State.of(1);
        var values=new ArrayList<String>();
        var subscription=state.bind(v->"value="+v,values::add);
        state.set(1);
        state.update(v->v+2);
        subscription.close();
        state.set(5);
        assertEquals(List.of("value=1","value=3"),values);
        assertEquals(5,state.get());
    }

    @Test void controlModelRoundTripsAndValidates()throws Exception{
        var root=Ui.column("root",
            Ui.textField("name","Name","Kit","changed"),
            Ui.checkBox("enabled","Enabled",true,"changed"),
            Ui.select("mode","Mode","a","changed",new ControlSpec.Choice("a","A"),new ControlSpec.Choice("b","B")),
            Ui.slider("amount","Amount",5,1,9,2,"changed"));
        var model=new ProjectModel(1,"UI",List.of(new Page("","UI","en",root)),List.of(),"Client.java","initialize");
        var json=temp.resolve("project.json");
        ProjectCodec.write(model,json);
        assertEquals(model,ProjectCodec.read(json));
        assertThrows(IllegalArgumentException.class,()->Ui.slider("invalid","Invalid",4,1,9,2,"changed"));
        assertThrows(IllegalArgumentException.class,()->Ui.select("invalid","Invalid","missing","changed",new ControlSpec.Choice("a","A")));
        assertThrows(IllegalArgumentException.class,()->new ProjectModel(1,"UI",List.of(new Page("","UI","en",root)),List.of(),null));
    }

    @Test void lightweightEventsAreExportedAndUnknownHandlersRejected()throws Exception{
        Files.writeString(temp.resolve("Client.java"),"""
            public class Client {
                public static void initialize(){}
                public static void changed(){}
            }
            """);
        var root=Ui.column("root",Ui.textField("name","Name","Kit","changed"),Ui.checkBox("enabled","Enabled",true,"changed"));
        var model=new ProjectModel(1,"UI",List.of(new Page("","UI","en",root)),List.of(),"Client.java","initialize");
        var out=temp.resolve("site");
        ProjectExporter.build(model,temp,out);
        String html=Files.readString(out.resolve("index.html"));
        assertTrue(html.contains("data-linotype-input=\"changed\""));
        assertTrue(html.contains("data-linotype-change=\"changed\""));
        assertTrue(html.contains("data-linotype-init=\"initialize\""));
        assertTrue(html.contains("checked=\"checked\""));
        var bad=new ProjectModel(1,"UI",List.of(new Page("","UI","en",Ui.textField("x","X","","missing"))),List.of(),"Client.java");
        assertThrows(IllegalArgumentException.class,()->ProjectExporter.build(bad,temp,temp.resolve("bad")));
    }
}
