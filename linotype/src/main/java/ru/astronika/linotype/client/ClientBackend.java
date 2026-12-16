package ru.astronika.linotype.client;

import java.io.IOException;
import java.nio.file.Path;

/** SPI for trusted compiler providers. A backend must preserve handler and target metadata. */
public interface ClientBackend {
    String id();
    ClientCompiler.Result compile(Path source) throws IOException;
}
