package ru.astronika.linotype;

import ru.astronika.linotype.client.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class DiagnosticsCacheTest {
    @TempDir Path temp;

    @Test void javacDiagnosticsRetainFileLineAndColumn()throws Exception{
        var source=Files.writeString(temp.resolve("Client.java"),"""
            public class Client {
                static int count = "wrong";
                public static void run(){}
            }
            """);
        var ex=assertThrows(CompilationDiagnostics.class,()->ClientCompiler.compile(source));
        var diagnostic=ex.diagnostics().getFirst();
        assertEquals(2,diagnostic.line());
        assertTrue(diagnostic.column()>0);
        assertTrue(diagnostic.file().endsWith("Client.java"));
        assertTrue(diagnostic.code().startsWith("compiler."));
        assertEquals("client-java",diagnostic.stage());
    }

    @Test void cacheInvalidatesOnSourceAndClasspathContentAndDoesNotStoreFailures()throws Exception{
        var source=Files.writeString(temp.resolve("Client.java"),"first");
        var dependency=Files.writeString(temp.resolve("dependency.bin"),"one");
        String original=System.getProperty("java.class.path");
        var calls=new AtomicInteger();
        var cache=new SessionCompilerCache(new ClientBackend(){
            public String id(){return "test";}
            public ClientCompiler.Result compile(Path file)throws java.io.IOException{
                calls.incrementAndGet();
                String value=Files.readString(file);
                if(value.equals("broken"))throw new java.io.IOException("broken");
                return new ClientCompiler.Result(value,Set.of("run"),Set.of());
            }
        });
        try{
            System.setProperty("java.class.path",dependency.toString());
            assertEquals("first",cache.compile(source).javascript());
            assertFalse(cache.lastHit());
            assertEquals("first",cache.compile(source).javascript());
            assertTrue(cache.lastHit());assertEquals(1,calls.get());
            Files.writeString(dependency,"two");
            cache.compile(source);assertFalse(cache.lastHit());assertEquals(2,calls.get());
            Files.writeString(source,"second");
            assertEquals("second",cache.compile(source).javascript());assertEquals(3,calls.get());
            Files.writeString(source,"broken");
            assertThrows(java.io.IOException.class,()->cache.compile(source));
            assertThrows(java.io.IOException.class,()->cache.compile(source));
            assertEquals(5,calls.get());
            Files.writeString(source,"second");
            cache.compile(source);assertFalse(cache.lastHit());assertEquals(6,calls.get());
        }finally{
            if(original==null)System.clearProperty("java.class.path");
            else System.setProperty("java.class.path",original);
        }
    }
}
