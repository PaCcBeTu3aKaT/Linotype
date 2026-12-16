package ru.astronika.linotype.cli;

import com.sun.net.httpserver.*;
import java.net.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.nio.charset.StandardCharsets;
import ru.astronika.linotype.web.WebExporter;

/** Local static-file preview. Never serves directories, project sources or symlinks. */
public final class PreviewServer implements AutoCloseable {
    private static final Map<String,String> MIME = Map.ofEntries(
        Map.entry("html","text/html; charset=UTF-8"), Map.entry("css","text/css; charset=UTF-8"),
        Map.entry("js","text/javascript; charset=UTF-8"), Map.entry("json","application/json"),
        Map.entry("svg","image/svg+xml"), Map.entry("png","image/png"), Map.entry("jpg","image/jpeg"),
        Map.entry("jpeg","image/jpeg"), Map.entry("webp","image/webp"), Map.entry("gif","image/gif"),
        Map.entry("woff2","font/woff2"), Map.entry("ttf","font/ttf"), Map.entry("wasm","application/wasm"),
        Map.entry("ico","image/x-icon"), Map.entry("txt","text/plain; charset=UTF-8"));
    private final HttpServer server;
    private final ExecutorService executor;
    private Path root;
    private final boolean development;
    private final ReentrantReadWriteLock lock=new ReentrantReadWriteLock(true);
    private long revision=1;
    private boolean failed;
    private boolean closed;

    public PreviewServer(Path directory, int port) throws IOException {
        this(directory,port,false);
    }

    PreviewServer(Path directory,int port,boolean development) throws IOException {
        this.development=development;
        root=validateRoot(directory);
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 32);
        executor = Executors.newFixedThreadPool(8);
        server.setExecutor(executor);
        server.createContext("/", this::serve);
        server.start();
    }

    private static Path validateRoot(Path directory) throws IOException {
        Path root=directory.toRealPath();
        if (!Files.isDirectory(root) || !Files.isRegularFile(root.resolve("index.html"), LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Expected generated site directory");
        return root;
    }

    Path publish(Path directory) throws IOException {
        if(!development)throw new IllegalStateException("Not a development server");
        Path next=validateRoot(directory);
        lock.writeLock().lock();
        try {
            Path old=root;
            root=next; revision++; failed=false;
            return old;
        } finally {lock.writeLock().unlock();}
    }

    void markFailed() {
        lock.writeLock().lock();
        try {failed=true;} finally {lock.writeLock().unlock();}
    }

    public URI address() { return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/"); }

    private void serve(HttpExchange exchange) throws IOException {
        lock.readLock().lock();
        try (exchange) {
            var headers = exchange.getResponseHeaders();
            headers.set("X-Content-Type-Options", "nosniff");
            headers.set("Cache-Control", "no-store");
            String host=exchange.getRequestHeaders().getFirst("Host");
            int port=server.getAddress().getPort();
            if(host==null || !(host.equals("127.0.0.1:"+port) || host.equalsIgnoreCase("localhost:"+port))) {
                exchange.sendResponseHeaders(403,-1); return;
            }
            String method = exchange.getRequestMethod();
            if (!method.equals("GET") && !method.equals("HEAD")) {
                headers.set("Allow", "GET, HEAD");
                exchange.sendResponseHeaders(405, -1); return;
            }
            String path = exchange.getRequestURI().getPath();
            if (path == null || !path.startsWith("/") || path.startsWith("//") || path.contains("\\") || path.contains(":") || path.chars().anyMatch(c -> c < 32 || c == 127)) {
                exchange.sendResponseHeaders(400, -1); return;
            }
            if(development && path.equals("/.linotype/status")) {
                sendText(exchange,method,"text/plain; charset=UTF-8",revision+"\n"+(failed?"error":"ready"));
                return;
            }
            if(development && path.equals("/.linotype/reload.js")) {
                sendText(exchange,method,"text/javascript; charset=UTF-8",ReloadRuntime.SCRIPT);
                return;
            }
            Path file = root;
            for (String part : path.substring(1).split("/")) {
                if (part.isEmpty()) continue;
                if (part.startsWith(".")) { exchange.sendResponseHeaders(404, -1); return; }
                file = file.resolve(part);
                if (Files.isSymbolicLink(file)) { exchange.sendResponseHeaders(404, -1); return; }
            }
            if (Files.isDirectory(file, LinkOption.NOFOLLOW_LINKS)) {
                if (!path.endsWith("/")) {
                    headers.set("Location",exchange.getRequestURI().getRawPath()+"/");
                    exchange.sendResponseHeaders(308,-1); return;
                }
                file = file.resolve("index.html");
            }
            if (!file.startsWith(root) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                exchange.sendResponseHeaders(404, -1); return;
            }
            String name = file.getFileName().toString();
            String ext = name.substring(name.lastIndexOf('.') + 1).toLowerCase(java.util.Locale.ROOT);
            if (!MIME.containsKey(ext)) { exchange.sendResponseHeaders(404, -1); return; }
            if(development && ext.equals("html")) {
                sendText(exchange,method,MIME.get(ext),WebExporter.withPreviewScript(Files.readString(file),revision));
                return;
            }
            headers.set("Content-Type", MIME.get(ext));
            long size = Files.size(file);
            headers.set("Content-Length", Long.toString(size));
            if (method.equals("HEAD") || size == 0) { exchange.sendResponseHeaders(200, -1); return; }
            exchange.sendResponseHeaders(200, size);
            Files.copy(file, exchange.getResponseBody());
        } finally {lock.readLock().unlock();}
    }

    private static void sendText(HttpExchange exchange,String method,String mime,String text) throws IOException {
        byte[] bytes=text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type",mime);
        exchange.getResponseHeaders().set("Content-Length",Integer.toString(bytes.length));
        if(method.equals("HEAD")||bytes.length==0){exchange.sendResponseHeaders(200,-1);return;}
        exchange.sendResponseHeaders(200,bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    @Override public synchronized void close() {
        if(closed)return;
        closed=true;
        server.stop(0);
        executor.shutdownNow();
    }
}
