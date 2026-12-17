package io.github.schakirs.jobcopilot.labs.ollama;

/** One chat message. The role tells the model who speaks: system (instructions), user, or assistant. */
public record Message(String role, String content) {

    public static Message system(String content) {
        return new Message("system", content);
    }

    public static Message user(String content) {
        return new Message("user", content);
    }

    public static Message assistant(String content) {
        return new Message("assistant", content);
    }
}
