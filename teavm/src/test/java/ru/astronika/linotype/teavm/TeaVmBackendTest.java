package ru.astronika.linotype.teavm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.astronika.linotype.client.ClientBackends;
import java.nio.file.*;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;

class TeaVmBackendTest {
    @TempDir Path temp;

    @Test void registersBackendAndRejectsUnsupportedBrowserApi() throws Exception {
        assertEquals("teavm",ClientBackends.find("teavm").id());
        var src=Files.writeString(temp.resolve("Client.java"),"""
            import ru.astronika.linotype.client.Browser;
            public class Client {
                public static void run(){Browser.enableDiagram("graph","multiple");}
            }
            """);
        var ex=assertThrows(IOException.class,()->new TeaVmBackend().compile(src));
        assertTrue(ex.getMessage().contains("Browser.enableDiagram"),ex.getMessage());
    }

    @Test void rejectsJavaErrors() throws Exception {
        var src=Files.writeString(temp.resolve("Client.java"),"public class Client { public static void run(){int x=\"bad\";} }");
        assertThrows(IOException.class,()->new TeaVmBackend().compile(src));
    }
}
