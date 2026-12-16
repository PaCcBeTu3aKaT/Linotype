package ru.astronika.linotype.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.net.http.*;
import java.net.URI;
import static org.junit.jupiter.api.Assertions.*;

class CliTest {
    @TempDir Path temp;

    @Test void initializesChecksBuildsAndProtectsExistingFiles() throws Exception {
        Path project=temp.resolve("demo"), model=project.resolve("project.json"), out=temp.resolve("site");
        assertEquals(0, Main.execute("init", project.toString(), "--name", "Demo"));
        assertEquals(0, Main.execute("check", model.toString()));
        assertEquals(0, Main.execute("build", model.toString(), "-o", out.toString()));
        assertTrue(Files.isRegularFile(out.resolve("details/index.html")));
        Files.writeString(out.resolve("keep.txt"),"keep");
        assertNotEquals(0, Main.execute("build", model.toString(), "-o", out.toString()));
        assertEquals("keep", Files.readString(out.resolve("keep.txt")));
    }

    @Test void previewServesGeneratedFilesAndRejectsTraversal() throws Exception {
        Path site=Files.createDirectory(temp.resolve("site"));
        Files.writeString(site.resolve("index.html"),"Home");
        Files.writeString(temp.resolve("secret.txt"),"secret");
        try (var server=new PreviewServer(site,0)) {
            var client=HttpClient.newHttpClient();
            var response=client.send(HttpRequest.newBuilder(server.address()).build(),HttpResponse.BodyHandlers.ofString());
            assertEquals(200,response.statusCode()); assertEquals("Home",response.body());
            assertEquals("text/html; charset=UTF-8",response.headers().firstValue("Content-Type").orElseThrow());
            var bad=client.send(HttpRequest.newBuilder(URI.create(server.address()+"%2e%2e/secret.txt")).build(),HttpResponse.BodyHandlers.ofString());
            assertEquals(404,bad.statusCode());
            var post=client.send(HttpRequest.newBuilder(server.address()).POST(HttpRequest.BodyPublishers.noBody()).build(),HttpResponse.BodyHandlers.ofString());
            assertEquals(405,post.statusCode());
        }
    }
}
