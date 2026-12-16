package ru.astronika.linotype.cli;

import java.io.IOException;
import java.net.URI;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

/** Development session with isolated generations. Failed builds never replace the served tree.
 * Java providers are trusted code; the caller must explicitly allow executing them. */
public final class LivePreview implements AutoCloseable {
    @FunctionalInterface public interface Builder { void build(Path output) throws IOException; }
    private record Stamp(long size,java.nio.file.attribute.FileTime modified,Object fileKey) {}
    private static final Set<String> IGNORED=Set.of("build","dist","out","target","node_modules");
    private final Path sourceRoot,workspace;
    private final Builder builder;
    private final PreviewServer server;
    private Map<String,Stamp> observed;
    private volatile boolean closed;
    private String lastError;

    public LivePreview(Path sourceRoot,int port,Builder builder) throws IOException {
        this.sourceRoot=sourceRoot.toRealPath();
        if(!Files.isDirectory(this.sourceRoot))throw new IOException("Expected source directory");
        this.builder=Objects.requireNonNull(builder);
        workspace=Files.createTempDirectory("linotype-dev-");
        try {
            observed=snapshot();
            Path initial=Files.createTempDirectory(workspace,"generation-");
            builder.build(initial);
            server=new PreviewServer(initial,port,true);
        } catch(IOException|RuntimeException ex) {
            try {deleteTree(workspace);} catch(IOException cleanup){ex.addSuppressed(cleanup);}
            throw ex;
        }
    }

    public URI address(){return server.address();}
    public boolean isClosed(){return closed;}
    public synchronized Optional<String> lastError(){return Optional.ofNullable(lastError);}

    /** One polling cycle. Returns true only if a new successful generation was published. */
    public synchronized boolean refreshIfChanged() throws IOException {
        if(closed)return false;
        Map<String,Stamp> current=snapshot();
        if(current.equals(observed))return false;
        observed=current;
        Path next=Files.createTempDirectory(workspace,"generation-");
        Path old;
        try {
            builder.build(next);
            old=server.publish(next);
        } catch(IOException|RuntimeException ex) {
            lastError=ex.toString();
            server.markFailed();
            try {deleteTree(next);} catch(IOException cleanup){ex.addSuppressed(cleanup);}
            System.err.println("Linotype build failed: "+ex);
            return false;
        }
        lastError=null;
        deleteTree(old);
        System.out.println("Linotype: rebuilt "+address());
        return true;
    }

    private Map<String,Stamp> snapshot() throws IOException {
        var result=new TreeMap<String,Stamp>();
        Files.walkFileTree(sourceRoot,new SimpleFileVisitor<>() {
            @Override public FileVisitResult preVisitDirectory(Path directory,BasicFileAttributes attrs) {
                if(directory.equals(sourceRoot))return FileVisitResult.CONTINUE;
                String name=directory.getFileName().toString();
                if(directory.startsWith(workspace)||name.startsWith(".")||IGNORED.contains(name))return FileVisitResult.SKIP_SUBTREE;
                return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult visitFile(Path file,BasicFileAttributes attrs) throws IOException {
                if(attrs.isRegularFile()&&!file.getFileName().toString().startsWith(".")) {
                    if(result.size()>=20000)throw new IOException("Too many files in development project");
                    result.put(sourceRoot.relativize(file).toString(),new Stamp(attrs.size(),attrs.lastModifiedTime(),attrs.fileKey()));
                }
                return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult visitFileFailed(Path file,IOException error) throws IOException {
                if(error instanceof NoSuchFileException)return FileVisitResult.CONTINUE;
                throw error;
            }
        });
        return result;
    }

    @Override public synchronized void close() throws IOException {
        if(closed)return;
        closed=true;
        server.close();
        deleteTree(workspace);
    }

    private static void deleteTree(Path root)throws IOException {
        try(var files=Files.walk(root)){
            for(Path path:files.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);
        }
    }
}
