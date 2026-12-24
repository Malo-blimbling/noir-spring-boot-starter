package io.github.noirspring.core.bb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;

import io.github.noirspring.core.bb.ProcessRunner.ProcessResult;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class DefaultProcessRunnerTest {

    private final DefaultProcessRunner runner = new DefaultProcessRunner();

    @Test
    void returnsExitCodeAndCombinedOutput() throws Exception {
        ProcessResult result = runner.run(List.of(javaExecutable(), "-version"), Duration.ofSeconds(30));

        assertThat(result.exitCode()).isZero();
        assertThat(result.output()).containsIgnoringCase("version");
    }

    @Test
    void reportsNonZeroExitCode() throws Exception {
        ProcessResult result = runner.run(List.of(javaExecutable(), "--no-such-option"), Duration.ofSeconds(30));

        assertThat(result.exitCode()).isNotZero();
    }

    @Test
    void missingExecutableFailsToStart() {
        assertThatIOException().isThrownBy(
                () -> runner.run(List.of("noir-spring-boot-missing-executable"), Duration.ofSeconds(5)));
    }

    private static String javaExecutable() {
        return Path.of(System.getProperty("java.home"), "bin", "java").toString();
    }
}
