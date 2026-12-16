package ru.astronika.linotype;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.astronika.linotype.client.ClientCompiler;
import ru.astronika.linotype.web.*;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
import static ru.astronika.linotype.web.Element.*;
import static ru.astronika.linotype.web.Element.Tag.*;

class WebsiteApiTest {
    @TempDir Path temp;
    @Test void semanticLinksAndImagesAreEscaped() {
        var root=main(node(NAV,link("<&", "../index.html").attr("aria-current","page")),image("assets/logo.svg","\"test\""));
        var html=WebExporter.renderPage(new Page("Title","ru",root),new WebExporter.Options("../assets/style.css",null,null,null,null,null),null,new StringBuilder());
        assertTrue(html.contains("href=\"../index.html\""));assertTrue(html.contains("&lt;&amp;"));assertTrue(html.contains("alt=\"&quot;test&quot;\""));assertFalse(html.contains("</img>"));
    }
    @Test void rejectsExecutableAttributesAndUrls() {
        assertThrows(IllegalArgumentException.class,()->link("bad","javascript:alert(1)"));
        assertThrows(IllegalArgumentException.class,()->span("x").attr("onclick","alert(1)"));
        assertThrows(IllegalArgumentException.class,()->link("bad","//evil.test/"));
        assertThrows(IllegalArgumentException.class,()->node(IMG,span("x")));
    }
    @Test void structuredCssMediaAndVariables() {
        String css=new Css().rule(":root","--ink","#123456").media("(max-width: 500px)", m->m.rule("nav","display","none")).render();
        assertTrue(css.contains("--ink: #123456;"));assertTrue(css.contains("@media (max-width: 500px)"));
        assertThrows(IllegalArgumentException.class,()->new Css().rule("body","color","red; display:none"));
    }
    @Test void compilesThemeAndPageInit() throws Exception {
        var src=Files.writeString(temp.resolve("Theme.java"),"import ru.astronika.linotype.client.Browser; public class Theme { public static void init(){Browser.restoreTheme(\"prefs\",\"paper\");} public static void dark(){Browser.setTheme(\"prefs\",\"dark\");} }");
        var client=ClientCompiler.compile(src);
        assertTrue(client.javascript().contains("restoreTheme(\"prefs\",\"paper\")"));assertTrue(client.javascript().contains("applyTheme(\"prefs\",\"dark\",true)"));
        var page=new Page("Theme","ru",main(button("Dark").attr("data-theme","dark").onClick("dark")));
        var html=WebExporter.renderPage(page,new WebExporter.Options("style.css","client.js",null,"paper","init",null),client,new StringBuilder());
        assertTrue(html.contains("data-linotype-init=\"init\""));
        assertThrows(IllegalArgumentException.class,()->WebExporter.renderPage(page,new WebExporter.Options("style.css","client.js",null,"paper","missing",null),client,new StringBuilder()));
    }
    @Test void sharedNamedClassAndGeneratedStyleCoexist() {
        var el=heading("x").cssClass("title").styled(new Style().fontSize(18));var css=new StringBuilder();
        var html=WebExporter.renderPage(new Page("x","ru",el),new WebExporter.Options("style.css",null,null,null,null,null),null,css);
        assertTrue(html.contains("class=\"title lt0\""));assertTrue(css.toString().contains("font-size: 18px"));
    }
}
