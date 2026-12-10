package io.github.schakirs.jobcopilot.labs;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** Reads the lab inputs (fictional offers, versioned prompts) from the test classpath. */
public final class LabResources {

    private LabResources() {
    }

    public static String read(String path) {
        try (InputStream in = LabResources.class.getResourceAsStream("/" + path)) {
            if (in == null) {
                throw new IllegalArgumentException("Missing test resource " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
