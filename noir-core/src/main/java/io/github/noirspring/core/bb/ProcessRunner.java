package io.github.noirspring.core.bb;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeoutException;

/**
 * Runs an external command. Abstracted so the {@code bb} integration can be tested without
 * Barretenberg installed.
 */
@FunctionalInterface
public interface ProcessRunner {

    /**
     * Runs a command and waits for it to finish.
     *
     * @param command the executable followed by its arguments
     * @param timeout the maximum time to wait
     * @return the exit code and combined standard output and error
     * @throws IOException if the process could not be started
     * @throws InterruptedException if the calling thread was interrupted while waiting
     * @throws TimeoutException if the process did not finish in time; it is then killed
     */
    ProcessResult run(List<String> command, Duration timeout)
            throws IOException, InterruptedException, TimeoutException;

    /**
     * The result of a finished process.
     *
     * @param exitCode the process exit code
     * @param output the combined standard output and standard error
     */
    record ProcessResult(int exitCode, String output) {
    }
}
