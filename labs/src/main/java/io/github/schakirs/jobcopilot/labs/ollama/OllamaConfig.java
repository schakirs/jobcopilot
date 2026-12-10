package io.github.schakirs.jobcopilot.labs.ollama;

import java.util.Objects;

/**
 * Where Ollama runs and which model to call. Read from the environment so nothing is hard-coded:
 * {@code OLLAMA_BASE_URL} (default {@value #DEFAULT_BASE_URL}) and {@code OLLAMA_MODEL} (default {@value #DEFAULT_MODEL}).
 */
public record OllamaConfig(String baseUrl, String model) {

    public static final String DEFAULT_BASE_URL = "http://localhost:11434";
    public static final String DEFAULT_MODEL = "llama3.1:8b";

    public OllamaConfig {
        Objects.requireNonNull(baseUrl, "baseUrl");
        Objects.requireNonNull(model, "model");
    }

    public static OllamaConfig fromEnv() {
        return new OllamaConfig(
                envOrDefault("OLLAMA_BASE_URL", DEFAULT_BASE_URL),
                envOrDefault("OLLAMA_MODEL", DEFAULT_MODEL));
    }

    private static String envOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
