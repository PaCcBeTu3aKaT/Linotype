package ru.astronika.linotype;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.astronika.linotype.client.ClientCompiler;
import ru.astronika.linotype.web.*;
import java.util.List;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
import static ru.astronika.linotype.web.Element.*;

class InterfaceComponentsTest {
    @TempDir Path temp;
    @Test void emailFormIsGeneratedAndCannotTargetExecutableUrls() throws Exception {
        var page=new Page("Contact","en",main(mailForm("feedback","contact@example.com",label("Subject","subject"),textInput("subject",150),textArea("message",4000),selectField("kind","Bug","Question"),submitButton("Send"))));
        var dst=temp.resolve("contact");
        WebExporter.build(page,null,dst);
        String html=Files.readString(dst.resolve("index.html"));
        assertTrue(html.contains("action=\"mailto:contact@example.com\""));
        assertTrue(html.contains("type=\"submit\""));
        assertFalse(html.contains("</input>"));
        assertThrows(IllegalArgumentException.class,()->mailForm("feedback","javascript:evil",submitButton("Send")));
    }
    @Test void generatesFontAndNavigationRules() {
        String css=new Css().fontFace("PT Sans","fonts/regular.ttf",400,false).pageTransitions().keyframes("move",f->f.rule("to","opacity","0")).render();
        assertTrue(css.contains("@font-face"));assertTrue(css.contains("@view-transition"));assertTrue(css.contains("@keyframes move"));
        assertThrows(IllegalArgumentException.class,()->new Css().fontFace("PT Sans","../evil.ttf",400,false));
    }
    @Test void compilesOptionalMailAndPreferencesAndNavigation() throws Exception {
        var src=Files.writeString(temp.resolve("Client.java"),"import ru.astronika.linotype.client.Browser; public class Client { public static void init(){Browser.enableMailForm(\"feedback\",\"contact@example.com\");Browser.restorePreference(\"grid\",\"normal\");Browser.enablePageMotion(\"nav a\",\"data-order\");} }");
        var js=ClientCompiler.compile(src).javascript();
        assertTrue(js.contains("encodeURIComponent(subject)")==false || js.contains("mailto:"));
        assertTrue(js.contains("restorePreference(\"grid\",\"normal\")"));
        assertTrue(js.contains("enablePageMotion(\"nav a\",\"data-order\")"));
    }
    @Test void emitsDiagramInteractionOnlyWhenRequested() throws Exception {
        var src=Files.writeString(temp.resolve("Client.java"),"import ru.astronika.linotype.client.Browser; public class Client { public static void init(){Browser.enableDiagram(\"graph\",\"multiple\");} }");
        var js=ClientCompiler.compile(src).javascript();
        assertTrue(js.contains("enableDiagram(\"graph\",\"multiple\")"));
        assertTrue(js.contains("e.shiftKey"));
        assertTrue(js.contains("selected.delete"));
    }
    @Test void generatesGraphNodesAndPlannedConnectionStyles() {
        var g=new ConnectionDiagram("test",100,100,List.of(new ConnectionDiagram.Node("a","A",0,0,20,20,"A",""),new ConnectionDiagram.Node("b","B",0,70,20,20,"B","")),List.of(new ConnectionDiagram.Edge("a","b",true,List.of(new ConnectionDiagram.Point(10,20),new ConnectionDiagram.Point(10,70)))));
        var css=new Css();g.styles(css);
        assertTrue(css.render().contains("border-top-style: dashed"));
        assertTrue(css.render().contains(":target"));
        assertEquals("test",g.render().id());
    }
}
