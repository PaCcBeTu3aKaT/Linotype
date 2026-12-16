package ru.astronika.linotype;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.astronika.linotype.web.*;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
import static ru.astronika.linotype.web.Element.*;

class WebsiteBuildTest {
    @TempDir Path temp;
    private Website site() { return new Website(new Css().rule("body", "margin", "0"), null, null, null, null, null); }
    private Page page(String title) { return new Page(title, "ru", main(heading(title))); }
    @Test void buildsPagesFromRoutesWithoutApplicationWritingBrowserFiles() throws Exception {
        site().addPage("", page("Home")).addPage("docs/start", page("Start")).build(temp);
        assertTrue(Files.isRegularFile(temp.resolve("index.html")));
        assertTrue(Files.readString(temp.resolve("docs/start/index.html")).contains("href=\"../../assets/style.css\""));
        assertTrue(Files.isRegularFile(temp.resolve("assets/style.css")));
        assertFalse(Files.exists(temp.resolve("assets/client.js")));
    }
    @Test void routeReferencesAreGeneratedByTarget() {
        assertEquals("index.html", Website.pageUrl(""));
        assertEquals("../../docs/index.html", Website.pageUrl("../../docs"));
        assertThrows(IllegalArgumentException.class, () -> Website.pageUrl("https://example.com"));
    }
    @Test void rejectsInvalidRoutesAndDuplicatePages() {
        assertThrows(IllegalArgumentException.class, () -> site().addPage("../outside", page("x")));
        assertThrows(IllegalArgumentException.class, () -> site().addPage("docs", page("x")).addPage("docs", page("y")));
    }
    @Test void requiresHomePage() {
        assertThrows(IllegalArgumentException.class, () -> site().addPage("docs", page("x")).build(temp));
    }
}
