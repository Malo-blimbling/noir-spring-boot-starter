package io.github.noirspring.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.noirspring.core.bb.BbCliOptions;
import io.github.noirspring.core.bb.BbCliVerifier;
import io.github.noirspring.core.bb.ProcessRunner;
import io.github.noirspring.core.bb.ProcessRunner.ProcessResult;
import io.github.noirspring.core.circuit.CircuitDefinition;
import io.github.noirspring.core.circuit.InMemoryCircuitRegistry;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class NoirStartupReporterTest {

    private final InMemoryCircuitRegistry circuits =
            new InMemoryCircuitRegistry(List.of(new CircuitDefinition("age-over-18", new byte[] { 1 })));

    @Test
    void logsVersionAndCircuitsWhenBbIsAvailable(CapturedOutput output) {
        report((command, timeout) -> new ProcessResult(0, "6.0.0"));

        assertThat(output).contains("Noir proof verification ready: bb 6.0.0").contains("[age-over-18]");
    }

    @Test
    void warnsWithActionWhenBbIsMissing(CapturedOutput output) {
        report((command, timeout) -> {
            throw new IOException("Cannot run program \"bb\"");
        });

        assertThat(output).contains("Barretenberg could not be run").contains("noir.bb.executable");
    }

    private void report(ProcessRunner runner) {
        BbCliVerifier verifier = new BbCliVerifier(circuits, BbCliOptions.defaults(), runner);
        new NoirStartupReporter(verifier, circuits).onApplicationEvent(null);
    }
}
