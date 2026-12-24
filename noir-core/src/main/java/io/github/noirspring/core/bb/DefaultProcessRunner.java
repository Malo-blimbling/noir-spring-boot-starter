package io.github.noirspring.core.bb;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * {@link ProcessRunner} based on {@link ProcessBuilder}. Output goes to a temporary file so a
 * verbose process can never block on a full pipe buffer, and at most
 * {@value #MAX_OUTPUT_BYTES} bytes of it are read back. The process is killed when it times out
 * or when the calling thread is interrupted.
 */
public final class DefaultProcessRunner implements ProcessRunner {

    /** Maximum number of output bytes kept from a process. */
    public static final int MAX_OUTPUT_BYTES = 64 * 1024;

    @Override
    public ProcessResult run(List<String> command, Duration timeout)
            throws IOException, InterruptedException, TimeoutException {
        Path log = Files.createTempFile("noir-process-", ".log");
        try {
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .redirectOutput(log.toFile())
                    .start();
            boolean finished;
            try {
                finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            }
            catch (InterruptedException ex) {
                process.destroyForcibly();
                throw ex;
            }
            if (!finished) {
                process.destroyForcibly();
                process.waitFor(5, TimeUnit.SECONDS);
                throw new TimeoutException("Process did not finish within " + timeout + ": " + command.get(0));
            }
            return new ProcessResult(process.exitValue(), readOutput(log));
        }
        finally {
            try {
                Files.deleteIfExists(log);
            }
            catch (IOException ignored) {
                // Best effort: the file lives in the temp directory.
            }
        }
    }

    private static String readOutput(Path log) throws IOException {
        try (InputStream in = Files.newInputStream(log)) {
            byte[] head = in.readNBytes(MAX_OUTPUT_BYTES);
            String output = new String(head, StandardCharsets.UTF_8);
            return (in.read() == -1) ? output : output + System.lineSeparator() + "[output truncated]";
        }
    }
}
