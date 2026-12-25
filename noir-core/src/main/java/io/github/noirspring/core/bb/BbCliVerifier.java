package io.github.noirspring.core.bb;

import io.github.noirspring.core.NoirBackendException;
import io.github.noirspring.core.NoirProof;
import io.github.noirspring.core.NoirVerifier;
import io.github.noirspring.core.ProofLimits;
import io.github.noirspring.core.VerificationCapacityExceededException;
import io.github.noirspring.core.VerificationResult;
import io.github.noirspring.core.bb.ProcessRunner.ProcessResult;
import io.github.noirspring.core.circuit.CircuitDefinition;
import io.github.noirspring.core.circuit.CircuitRegistry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Stream;

/**
 * {@link NoirVerifier} that delegates to the Barretenberg {@code bb verify} command.
 *
 * <p>Each call writes the verification key, proof and public inputs to a private temporary
 * directory, runs {@code bb verify}, and deletes the directory. Exit code {@code 0} means the
 * proof is valid. Any other exit code yields an invalid result, unless {@code bb}'s output shows
 * a server-side problem (missing reference string, unreadable file, malformed verification key,
 * crash), which raises a {@link NoirBackendException} instead: a broken server is never reported
 * as an invalid proof.
 *
 * <p>Proofs are checked against {@link ProofLimits} before anything is written to disk, and at
 * most {@link BbCliOptions#maxConcurrentVerifications()} {@code bb} processes run at once;
 * beyond that, callers wait up to {@link BbCliOptions#queueTimeout()} and then get a
 * {@link VerificationCapacityExceededException}.
 *
 * <p>The {@linkplain VerificationResult#detail() detail} of an invalid result is {@code bb}'s raw
 * output: log it, but do not return it to clients, as it may reveal file system paths.
 *
 * <p>This backend needs {@code bb} installed in a version matching the one used to produce the
 * proofs and verification keys.
 */
public final class BbCliVerifier implements NoirVerifier {

    /**
     * Fragments of {@code bb} output that reveal a problem on the server rather than an invalid
     * proof. Checked against bb 6.
     */
    private static final List<String> BACKEND_FAILURE_MARKERS = List.of(
            "HTTP request failed",
            "Unable to open file",
            "invalid VK size",
            "Failed to download",
            "CRS");

    private static final Duration VERSION_TIMEOUT = Duration.ofSeconds(10);

    private final CircuitRegistry circuits;
    private final BbCliOptions options;
    private final ProcessRunner processRunner;
    private final ProofLimits limits;
    private final Semaphore slots;

    public BbCliVerifier(CircuitRegistry circuits, BbCliOptions options, ProcessRunner processRunner,
            ProofLimits limits) {
        this.circuits = Objects.requireNonNull(circuits, "circuits must not be null");
        this.options = Objects.requireNonNull(options, "options must not be null");
        this.processRunner = Objects.requireNonNull(processRunner, "processRunner must not be null");
        this.limits = Objects.requireNonNull(limits, "limits must not be null");
        this.slots = new Semaphore(options.maxConcurrentVerifications(), true);
    }

    public BbCliVerifier(CircuitRegistry circuits, BbCliOptions options, ProcessRunner processRunner) {
        this(circuits, options, processRunner, ProofLimits.defaults());
    }

    public BbCliVerifier(CircuitRegistry circuits) {
        this(circuits, BbCliOptions.defaults(), new DefaultProcessRunner());
    }

    @Override
    public VerificationResult verify(String circuitName, NoirProof proof) {
        Objects.requireNonNull(circuitName, "circuitName must not be null");
        Objects.requireNonNull(proof, "proof must not be null");
        limits.check(proof);
        CircuitDefinition circuit = circuits.require(circuitName);
        byte[] publicInputs = PublicInputsEncoder.encode(proof.publicInputs());

        acquireSlot(circuitName);
        long start = System.nanoTime();
        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("noir-verify-");
            Path vkFile = Files.write(workDir.resolve("vk"), circuit.verificationKey());
            Path proofFile = Files.write(workDir.resolve("proof"), proof.proof());
            Path inputsFile = Files.write(workDir.resolve("public_inputs"), publicInputs);

            ProcessResult result = processRunner.run(command(vkFile, proofFile, inputsFile), options.timeout());
            Duration elapsed = Duration.ofNanos(System.nanoTime() - start);
            String output = result.output().strip();
            if (result.exitCode() == 0) {
                return VerificationResult.valid(circuitName, elapsed);
            }
            if (isBackendFailure(result.exitCode(), output)) {
                throw new NoirBackendException("'" + options.executable() + " verify' failed for circuit '"
                        + circuitName + "' (exit code " + result.exitCode() + "): " + output);
            }
            return VerificationResult.invalid(circuitName, elapsed, output);
        }
        catch (IOException ex) {
            throw new NoirBackendException("Could not run '" + options.executable() + "' for circuit '"
                    + circuitName + "'. Is Barretenberg installed and on the PATH?", ex);
        }
        catch (TimeoutException ex) {
            throw new NoirBackendException("Verification of circuit '" + circuitName + "' timed out after "
                    + options.timeout(), ex);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new NoirBackendException("Interrupted while verifying circuit '" + circuitName + "'", ex);
        }
        finally {
            deleteQuietly(workDir);
            slots.release();
        }
    }

    /**
     * Runs {@code bb --version}. Useful to check at startup that the backend is installed.
     *
     * @return the version reported by {@code bb}, for example {@code 6.0.0}
     * @throws NoirBackendException if {@code bb} cannot be run or reports an error
     */
    public String version() {
        try {
            ProcessResult result = processRunner.run(List.of(options.executable(), "--version"), VERSION_TIMEOUT);
            if (result.exitCode() != 0) {
                throw new NoirBackendException("'" + options.executable() + " --version' failed with exit code "
                        + result.exitCode() + ": " + result.output().strip());
            }
            return result.output().strip();
        }
        catch (IOException | TimeoutException ex) {
            throw new NoirBackendException("Could not run '" + options.executable() + "'", ex);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new NoirBackendException("Interrupted while running '" + options.executable() + "'", ex);
        }
    }

    /**
     * Returns the options this verifier was created with.
     *
     * @return the options
     */
    public BbCliOptions options() {
        return options;
    }

    /**
     * Returns the limits proofs are checked against.
     *
     * @return the proof limits
     */
    public ProofLimits limits() {
        return limits;
    }

    List<String> command(Path vkFile, Path proofFile, Path publicInputsFile) {
        List<String> command = new ArrayList<>();
        command.add(options.executable());
        command.add("verify");
        command.add("--scheme");
        command.add(options.scheme());
        if (options.crsPath() != null) {
            command.add("-c");
            command.add(options.crsPath().toString());
        }
        command.add("-k");
        command.add(vkFile.toString());
        command.add("-p");
        command.add(proofFile.toString());
        command.add("-i");
        command.add(publicInputsFile.toString());
        command.addAll(options.extraArguments());
        return command;
    }

    static boolean isBackendFailure(int exitCode, String output) {
        // Exit codes above 128 mean the process was killed by a signal (crash, out of memory).
        if (exitCode < 0 || exitCode > 128) {
            return true;
        }
        return BACKEND_FAILURE_MARKERS.stream().anyMatch(output::contains);
    }

    private void acquireSlot(String circuitName) {
        try {
            if (!slots.tryAcquire(options.queueTimeout().toMillis(), TimeUnit.MILLISECONDS)) {
                throw new VerificationCapacityExceededException("All " + options.maxConcurrentVerifications()
                        + " verification slots stayed busy for " + options.queueTimeout()
                        + "; rejected verification of circuit '" + circuitName + "'");
            }
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new NoirBackendException("Interrupted while waiting to verify circuit '" + circuitName + "'", ex);
        }
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null) {
            return;
        }
        try (Stream<Path> paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                }
                catch (IOException ignored) {
                    // Best effort cleanup of a temporary directory.
                }
            });
        }
        catch (IOException ignored) {
            // Best effort cleanup of a temporary directory.
        }
    }
}
