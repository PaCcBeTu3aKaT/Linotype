package ru.astronika.linotype;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.astronika.linotype.client.ClientCompiler;
import ru.astronika.linotype.web.*;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
import static ru.astronika.linotype.web.Element.*;

class JavaWebTest {
    @TempDir Path temp;
    Path client(String body) throws Exception {
        return Files.writeString(temp.resolve("Client.java"), "import ru.astronika.linotype.client.Browser; public class Client { " + body + " }");
    }
    Page page(String handler) {
        return new Page("<Test>","ru", main(paragraph("0").id("counter"),button("+").onClick(handler)));
    }
    @Test void generatesHtmlCssAndClientFromJava() throws Exception {
        var src=client("static int count=0; public static void add(){count++; Browser.text(\"counter\", \"\"+count);}");
        var dst=temp.resolve("site");
        WebExporter.build(page("add"),src,dst);
        assertTrue(Files.readString(dst.resolve("index.html")).contains("&lt;Test&gt;"));
        assertTrue(Files.readString(dst.resolve("index.html")).contains("data-linotype-click=\"add\""));
        assertTrue(Files.readString(dst.resolve("client.js")).contains("v_count = (v_count + 1) | 0"));
        assertTrue(Files.exists(dst.resolve("style.css")));
    }
    @Test void rejectsUnrecognizedJavaRatherThanSilentlyChangingBehavior() throws Exception {
        var src=client("public static void run(){System.out.println(\"wrong\");}");
        assertThrows(IllegalArgumentException.class,()->ClientCompiler.compile(src));
    }
    @Test void rejectsJavaTypeErrors() throws Exception {
        var src=client("static int count=\"wrong\"; public static void run(){}");
        assertThrows(IllegalArgumentException.class,()->ClientCompiler.compile(src));
    }
    @Test void rejectsMissingHandler() throws Exception {
        var src=client("public static void run(){}");
        assertThrows(IllegalArgumentException.class,()->WebExporter.build(page("missing"),src,temp.resolve("out")));
    }
    @Test void rejectsMissingDomTarget() throws Exception {
        var src=client("public static void run(){Browser.text(\"missing\",\"x\");}");
        assertThrows(IllegalArgumentException.class,()->WebExporter.build(page("run"),src,temp.resolve("out")));
    }
    @Test void rejectsDuplicateId() {
        var p=new Page("x","ru",main(span("a").id("same"),span("b").id("same")));
        assertThrows(IllegalArgumentException.class,()->WebExporter.build(p,null,temp.resolve("out")));
    }
    @Test void staticPageDoesNotRequireJavaScript() throws Exception {
        var dst=temp.resolve("out");
        WebExporter.build(new Page("x","ru",main(heading("<x>"))),null,dst);
        assertFalse(Files.exists(dst.resolve("client.js")));
        assertFalse(Files.readString(dst.resolve("index.html")).contains("<script"));
        assertTrue(Files.readString(dst.resolve("index.html")).contains("&lt;x&gt;"));
    }
    @Test void stylesAreSnapshotsAndGenerated() throws Exception {
        var style=new Style().foreground(0x123456);
        var elem=heading("x").styled(style);
        style.foreground(0xffffff);
        var dst=temp.resolve("out");
        WebExporter.build(new Page("x","ru",elem),null,dst);
        assertTrue(Files.readString(dst.resolve("style.css")).contains("#123456"));
        assertFalse(Files.readString(dst.resolve("style.css")).contains("#ffffff"));
    }
    @Test void compilesScopedLocalsAndLoops() throws Exception {
        var src=client("static int result=0; public static void run(){int total=0; for(int i=0;i<5;i++){if(i==2)continue;total=total+i;} while(total<10){total++;} do {total=total-1;} while(total>9); result=total; Browser.text(\"counter\",\"\"+result);}");
        var js=ClientCompiler.compile(src).javascript();
        assertTrue(js.contains("let l_1 = 0"));
        assertTrue(js.contains("for (;")); assertTrue(js.contains("continue;")); assertTrue(js.contains("while (")); assertTrue(js.contains("do {"));
    }
    @Test void rejectsUnsupportedLocalTypes() throws Exception {
        var src=client("public static void run(){double x=0.5;}");
        assertThrows(IllegalArgumentException.class,()->ClientCompiler.compile(src));
    }
    @Test void preservesJavaIntegerAndStringOperators() throws Exception {
        var src=client("static int x=2147483647; public static void run(){x=x+1; Browser.text(\"counter\",\"\"+x);}");
        assertTrue(ClientCompiler.compile(src).javascript().contains("((v_x+1)|0)"));
    }
}
