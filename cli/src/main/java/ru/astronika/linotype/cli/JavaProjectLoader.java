package ru.astronika.linotype.cli;

import ru.astronika.linotype.core.ProjectModel;
import javax.tools.*;
import java.io.IOException;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Compile and execute a deliberately trusted local Java project provider. Not a sandbox. */
final class JavaProjectLoader {
    private JavaProjectLoader() {}

    static ProjectModel load(Path source) throws IOException {
        String name=source.getFileName().toString();
        if (!name.matches("[A-Za-z][A-Za-z0-9_]*\\.java")) throw new IOException("Expected an unqualified Java provider class file");
        String className=name.substring(0,name.length()-5);
        var compiler=ToolProvider.getSystemJavaCompiler();
        if (compiler==null) throw new IOException("A full JDK is required");
        var diagnostics=new DiagnosticCollector<JavaFileObject>();
        Path out=Files.createTempDirectory("linotype-provider-");
        try {
            try (var manager=compiler.getStandardFileManager(diagnostics,Locale.ROOT,StandardCharsets.UTF_8)) {
                var options=List.of("-proc:none","-classpath",System.getProperty("java.class.path"),"-d",out.toString());
                if (!compiler.getTask(null,manager,diagnostics,options,null,manager.getJavaFileObjects(source)).call()) {
                    try {ru.astronika.linotype.client.CompilationDiagnostics.requireValid(diagnostics,"project-java");}
                    catch(ru.astronika.linotype.client.CompilationDiagnostics ex){throw new IOException(ex.getMessage(),ex);}
                    throw new IOException("Project provider compilation failed");
                }
            }
            if (!Files.isRegularFile(out.resolve(className+".class"))) throw new IOException("Provider must be in the unnamed package: "+className);
            try (var loader=new URLClassLoader(new java.net.URL[]{out.toUri().toURL()},JavaProjectLoader.class.getClassLoader())) {
                var cls=Class.forName(className,false,loader);
                if (cls.getClassLoader()!=loader) throw new IOException("Provider class collides with tool classpath");
                var factory=cls.getMethod("project");
                if (!java.lang.reflect.Modifier.isStatic(factory.getModifiers()) || factory.getReturnType()!=ProjectModel.class)
                    throw new IOException("Expected public static ProjectModel project()");
                return Objects.requireNonNull((ProjectModel) factory.invoke(null), "Provider returned null");
            } catch (ReflectiveOperationException ex) {
                throw new IOException("Cannot execute Java project provider",ex);
            }
        } finally {
            try (var files=Files.walk(out)) {
                for (Path path : files.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }

    static String literal(String value) {
        var result=new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            switch(c) {
                case '\\' -> result.append("\\\\");
                case '"' -> result.append("\\\"");
                case '\n' -> result.append("\\n");
                case '\r' -> result.append("\\r");
                case '\t' -> result.append("\\t");
                default -> { if(c<32 || c==127) result.append(String.format(Locale.ROOT,"\\%03o",(int)c)); else result.append(c); }
            }
        }
        return result.append('"').toString();
    }
}
