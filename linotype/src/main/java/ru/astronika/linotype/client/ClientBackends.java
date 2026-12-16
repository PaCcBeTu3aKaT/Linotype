package ru.astronika.linotype.client;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

public final class ClientBackends {
    private ClientBackends() {}

    public static ClientBackend builtin() {
        return new ClientBackend() {
            @Override public String id() { return "source-js"; }
            @Override public ClientCompiler.Result compile(Path source) throws IOException {
                return ClientCompiler.compile(source);
            }
        };
    }

    public static ClientBackend find(String id) {
        Objects.requireNonNull(id);
        if (id.equals("source-js")) return builtin();
        ClientBackend match = null;
        for (ClientBackend provider : ServiceLoader.load(ClientBackend.class)) {
            if (!id.equals(provider.id())) continue;
            if (match != null) throw new IllegalArgumentException("Duplicate compiler backend: " + id);
            match = provider;
        }
        if (match == null) throw new IllegalArgumentException("Unknown compiler backend: " + id);
        return match;
    }
}
