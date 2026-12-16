package ru.astronika.linotype;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class SiteTest {
    @TempDir Path temp;
    @Test void writesNestedUtf8Pages() throws Exception {
        new Site().text("products/index.html", "Астроника").write(temp);
        assertEquals("Астроника", Files.readString(temp.resolve("products/index.html")));
    }
    @Test void rejectsTraversalAndAbsolutePaths() {
        for (String path : new String[]{"../escape", "/etc/passwd", "a/../b", "C:\\bad", ""})
            assertThrows(IllegalArgumentException.class, () -> new Site().text(path,"x"));
    }
    @Test void rejectsCollisions() {
        Site site = new Site().text("a/b", "x");
        assertThrows(IllegalArgumentException.class, () -> site.text("a/b", "y"));
        assertThrows(IllegalArgumentException.class, () -> site.text("a", "y"));
    }
    @Test void escapesHtml() {
        assertEquals("&lt;x a=&#39;&amp;&quot;&#39;&gt;", Site.escape("<x a='&\"'>"));
    }
    @Test void doesNotDeleteUnrelatedFiles() throws Exception {
        Files.writeString(temp.resolve("keep"), "keep");
        new Site().text("index.html", "x").write(temp);
        assertEquals("keep", Files.readString(temp.resolve("keep")));
    }
}
