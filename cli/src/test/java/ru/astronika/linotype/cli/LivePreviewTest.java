package ru.astronika.linotype.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.astronika.linotype.core.ProjectModel;
import ru.astronika.linotype.web.ProjectExporter;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static ru.astronika.linotype.core.ProjectModel.*;
import static ru.astronika.linotype.core.ProjectModel.Node.*;

class LivePreviewTest {
    @TempDir Path temp;

    @Test void updatesAndRecoversWithoutPublishingBrokenOrStaleFiles() throws Exception {
        Path input=Files.writeString(temp.resolve("content.txt"),"First");
        var client=HttpClient.newHttpClient();
        var output=new Path[1];
        try(var live=new LivePreview(temp,0,dir->{
            output[0]=dir;
            String value=Files.readString(input);
            if(value.equals("broken"))throw new IOException("Broken test input");
            var pages=value.equals("First")?List.of(
                new Page("","Home","en",text("title",Kind.HEADING,value)),
                new Page("removed","Old","en",text("old",Kind.HEADING,"Old page"))):
                List.of(new Page("","Home","en",text("title",Kind.HEADING,value)));
            ProjectExporter.build(new ProjectModel(1,"Demo",pages,List.of(),null),temp,dir);
        })) {
            Path initial=output[0];
            assertTrue(get(client,live,"").body().contains("First"));
            assertTrue(get(client,live,"").body().contains("/.linotype/reload.js?v=1"));
            assertFalse(Files.readString(initial.resolve("index.html")).contains("/.linotype/"));
            assertEquals("1\nready",get(client,live,".linotype/status").body());
            assertEquals(200,get(client,live,"removed/index.html").statusCode());
            assertFalse(live.refreshIfChanged());
            Files.writeString(input,"broken");
            assertFalse(live.refreshIfChanged());
            assertTrue(live.lastError().isPresent());
            assertTrue(get(client,live,"").body().contains("First"));
            assertEquals("1\nerror",get(client,live,".linotype/status").body());
            Files.writeString(input,"Recovered");
            assertTrue(live.refreshIfChanged());
            assertTrue(live.lastError().isEmpty());
            assertEquals("2\nready",get(client,live,".linotype/status").body());
            assertTrue(get(client,live,"").body().contains("Recovered"));
            assertEquals(404,get(client,live,"removed/index.html").statusCode());
            assertFalse(Files.exists(initial));
            assertEquals(404,get(client,live,"content.txt").statusCode());
            Files.createDirectories(temp.resolve("dist"));
            Files.writeString(temp.resolve("dist/ignored.txt"),"ignored");
            assertFalse(live.refreshIfChanged());
        }
        assertFalse(Files.exists(output[0]));
    }

    @Test void ordinaryPreviewDoesNotExposeDevelopmentEndpoints() throws Exception {
        Path dest=Files.createDirectory(temp.resolve("site"));
        Files.writeString(dest.resolve("index.html"),"Home");
        try(var server=new PreviewServer(dest,0)){
            var response=HttpClient.newHttpClient().send(HttpRequest.newBuilder(server.address().resolve(".linotype/status")).build(),HttpResponse.BodyHandlers.ofString());
            assertEquals(404,response.statusCode());
        }
    }

    private static HttpResponse<String> get(HttpClient client,LivePreview live,String path)throws Exception{
        return client.send(HttpRequest.newBuilder(live.address().resolve(path)).build(),HttpResponse.BodyHandlers.ofString());
    }
}
