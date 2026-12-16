package ru.astronika.linotype.cli;

import picocli.CommandLine;
import picocli.CommandLine.*;
import ru.astronika.linotype.core.ProjectCodec;
import ru.astronika.linotype.core.ProjectModel;
import ru.astronika.linotype.core.ProjectModel.*;
import ru.astronika.linotype.client.ClientBackends;
import ru.astronika.linotype.web.ProjectExporter;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.Callable;
import static ru.astronika.linotype.core.ProjectModel.Node.*;

@Command(name="linotype", version="Linotype 0.5.3 Alpha", mixinStandardHelpOptions=true,
    description="Java web project tools",
    subcommands={Main.Init.class, Main.Check.class, Main.Build.class, Main.Preview.class, Main.Dev.class})
public final class Main implements Runnable {
    @Spec Model.CommandSpec spec;
    public static void main(String[] args) { System.exit(execute(args)); }
    public static int execute(String... args) { return new CommandLine(new Main()).execute(args); }
    @Override public void run() { spec.commandLine().usage(System.out); }

    @Command(name="init", mixinStandardHelpOptions=true, description="Create a Java project or a JSON model")
    static final class Init implements Callable<Integer> {
        @Parameters(index="0", description="New project directory") Path directory;
        @Option(names="--name", defaultValue="Linotype project") String name;
        @Option(names="--java", description="Create a pure Java project provider instead of JSON") boolean javaSource;
        @Override public Integer call() throws IOException {
            Files.createDirectories(directory);
            Path file=directory.resolve(javaSource?"Project.java":"project.json");
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Project already exists: " + file);
            var project = new ProjectModel(ProjectModel.SCHEMA, name,
                List.of(new Page("", name, "en", container("root", Kind.COLUMN,
                    text("heading", Kind.HEADING, name), text("intro", Kind.TEXT, "Built with Linotype."),
                    link("details", "Details", "details"))),
                    new Page("details", "Details", "en", container("root", Kind.COLUMN,
                    text("heading", Kind.HEADING, "Details"), link("home", "Home", "")))),
                List.of(), null);
            if(javaSource) {
                String literal=JavaProjectLoader.literal(name);
                String source="""
                    import java.util.List;
                    import ru.astronika.linotype.core.ProjectModel;
                    import ru.astronika.linotype.core.ProjectModel.*;
                    import static ru.astronika.linotype.core.ProjectModel.Node.*;

                    public class Project {
                        public static ProjectModel project() {
                            return new ProjectModel(ProjectModel.SCHEMA, %s, List.of(
                                new Page("", %s, "en", container("root", Kind.COLUMN,
                                    text("heading", Kind.HEADING, %s),
                                    text("intro", Kind.TEXT, "Built with Linotype."),
                                    link("details", "Details", "details"))),
                                new Page("details", "Details", "en", container("root", Kind.COLUMN,
                                    text("heading", Kind.HEADING, "Details"), link("home", "Home", "")))),
                                List.of(), null);
                        }
                    }
                    """.formatted(literal,literal,literal);
                Files.writeString(file,source,StandardOpenOption.CREATE_NEW);
            } else ProjectCodec.write(project, file);
            System.out.println("Created " + file.toAbsolutePath());
            return 0;
        }
    }

    static abstract class ProjectCommand {
        @Parameters(index="0", description="Project JSON or trusted Java provider file") Path project;
        @Option(names="--backend", defaultValue="source-js", description="Client compiler: source-js or teavm") String backend;
        @Option(names="--trusted-java", description="Explicitly allow executing a local Java provider (not sandboxed)") boolean trustedJava;
        void generate(Path out) throws IOException {
            Path file = project.toAbsolutePath().normalize();
            ProjectModel model;
            if(file.toString().endsWith(".java")) {
                if(!trustedJava) throw new IOException("Java provider execution requires --trusted-java");
                model=JavaProjectLoader.load(file);
            } else model=ProjectCodec.read(file);
            ProjectExporter.build(model, file.getParent(), out, ClientBackends.find(backend));
        }
    }

    @Command(name="check", mixinStandardHelpOptions=true, description="Validate model, resources and compilation")
    static final class Check extends ProjectCommand implements Callable<Integer> {
        @Override public Integer call() throws IOException {
            Path out = Files.createTempDirectory("linotype-check-");
            try { generate(out); System.out.println("Project validation passed"); }
            finally { deleteTemporary(out); }
            return 0;
        }
    }

    @Command(name="build", mixinStandardHelpOptions=true, description="Generate browser files into a new or empty directory")
    static final class Build extends ProjectCommand implements Callable<Integer> {
        @Option(names={"-o","--output"}, required=true) Path output;
        @Override public Integer call() throws IOException {
            Path target = output.toAbsolutePath().normalize();
            if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                if (Files.isSymbolicLink(target) || !Files.isDirectory(target)) throw new IOException("Expected empty directory: " + target);
                try (var files=Files.list(target)) {
                    if (files.findAny().isPresent()) throw new IOException("Output directory is not empty: " + target);
                }
            }
            Path stage = Files.createTempDirectory("linotype-build-");
            try {
                generate(stage);
                // Only registered generated files; never recursively delete a user's destination.
                var site = new ru.astronika.linotype.Site();
                try (var files=Files.walk(stage)) {
                    for (var file : files.filter(Files::isRegularFile).toList())
                        site.asset(stage.relativize(file).toString().replace(java.io.File.separatorChar,'/'), Files.readAllBytes(file));
                }
                site.write(target);
            } finally { deleteTemporary(stage); }
            System.out.println("Generated " + target);
            return 0;
        }
    }

    @Command(name="preview", mixinStandardHelpOptions=true, description="Serve a generated directory on loopback")
    static final class Preview implements Callable<Integer> {
        @Parameters(index="0", description="Generated site directory") Path directory;
        @Option(names="--port", defaultValue="0") int port;
        @Override public Integer call() throws IOException, InterruptedException {
            try (var server = new PreviewServer(directory, port)) {
                var done = new java.util.concurrent.CountDownLatch(1);
                var hook = new Thread(() -> { server.close(); done.countDown(); }, "linotype-preview-shutdown");
                Runtime.getRuntime().addShutdownHook(hook);
                try {
                    System.out.println("Preview: " + server.address() + " (Ctrl+C to stop)");
                    done.await();
                } finally {
                    try { Runtime.getRuntime().removeShutdownHook(hook); } catch (IllegalStateException ignored) {}
                }
            }
            return 0;
        }
    }

    @Command(name="dev", mixinStandardHelpOptions=true, description="Watch a project, rebuild and refresh the browser")
    static final class Dev extends ProjectCommand implements Callable<Integer> {
        @Option(names="--port",defaultValue="0") int port;
        @Override public Integer call() throws IOException,InterruptedException {
            Path root=project.toAbsolutePath().normalize().getParent();
            try(var live=new LivePreview(root,port,this::generate)) {
                var hook=new Thread(()->{
                    try{live.close();}catch(IOException ex){System.err.println(ex);}
                },"linotype-dev-shutdown");
                Runtime.getRuntime().addShutdownHook(hook);
                try {
                    System.out.println("Development preview: "+live.address()+" (Ctrl+C to stop)");
                    while(!live.isClosed()) {
                        Thread.sleep(500);
                        live.refreshIfChanged();
                    }
                } finally {
                    try{Runtime.getRuntime().removeShutdownHook(hook);}catch(IllegalStateException ignored){}
                }
            }
            return 0;
        }
    }

    private static void deleteTemporary(Path root) throws IOException {
        try (var paths = Files.walk(root)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        }
    }
}
