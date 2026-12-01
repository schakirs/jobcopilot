package io.github.schakirs.jobcopilot;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Fails the build if a module depends on another module's internals or if modules form a cycle.
 */
class ModularityTests {

    private final ApplicationModules modules = ApplicationModules.of(JobCopilotApplication.class);

    @Test
    void verifiesModularStructure() {
        modules.verify();
    }

    @Test
    void detectsAllApplicationModules() {
        assertThat(modules.stream().map(m -> m.getIdentifier().toString()))
                .containsExactlyInAnyOrder("offers", "profile", "matching", "knowledge", "prep",
                        "applications", "coach", "mcp", "platform");
    }
}
