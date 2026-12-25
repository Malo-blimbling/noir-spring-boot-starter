package io.github.noirspring.core.bb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import io.github.noirspring.core.NoirBackendException;
import io.github.noirspring.core.NoirProof;
import io.github.noirspring.core.ProofLimits;
import io.github.noirspring.core.UnknownCircuitException;
import io.github.noirspring.core.VerificationCapacityExceededException;
import io.github.noirspring.core.VerificationResult;
import io.github.noirspring.core.bb.ProcessRunner.ProcessResult;
import io.github.noirspring.core.circuit.CircuitDefinition;
import io.github.noirspring.core.circuit.InMemoryCircuitRegistry;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BbCliVerifierTest {

    private static final byte[] VK = "verification-key".getBytes(StandardCharsets.UTF_8);
    private static final byte[] PROOF_BYTES = "proof".getBytes(StandardCharsets.UTF_8);

    private final InMemoryCircuitRegistry registry =
            new InMemoryCircuitRegistry(List.of(new CircuitDefinition("age-over-18", VK)));

    @Test
    void validWhenBbExitsWithZero() {
        BbCliVerifier verifier = verifier((command, timeout) -> new ProcessResult(0, "ok"));

        VerificationResult result = verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES, List.of("2026", "18")));

        assertThat(result.valid()).isTrue();
        assertThat(result.circuitName()).isEqualTo("age-over-18");
        assertThat(result.detail()).isEmpty();
    }

    @Test
    void invalidWhenBbExitsWithNonZero() {
        BbCliVerifier verifier = verifier((command, timeout) -> new ProcessResult(1, "  proof verification failed\n"));

        VerificationResult result = verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES, List.of()));

        assertThat(result.valid()).isFalse();
        assertThat(result.detail()).isEqualTo("proof verification failed");
    }

    @Test
    void passesFilesAndOptionsToBb() {
        List<String> captured = new ArrayList<>();
        List<byte[]> files = new ArrayList<>();
        BbCliOptions options = BbCliOptions.builder().executable("/opt/bb").timeout(Duration.ofSeconds(5))
                .extraArguments(List.of("--verbose")).build();
        BbCliVerifier verifier = new BbCliVerifier(registry, options, (command, timeout) -> {
            captured.addAll(command);
            assertThat(timeout).isEqualTo(Duration.ofSeconds(5));
            files.add(Files.readAllBytes(Path.of(argumentAfter(command, "-k"))));
            files.add(Files.readAllBytes(Path.of(argumentAfter(command, "-p"))));
            files.add(Files.readAllBytes(Path.of(argumentAfter(command, "-i"))));
            return new ProcessResult(0, "");
        });

        verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES, List.of("18")));

        assertThat(captured).startsWith("/opt/bb", "verify", "--scheme", "ultra_honk").endsWith("--verbose");
        assertThat(files.get(0)).isEqualTo(VK);
        assertThat(files.get(1)).isEqualTo(PROOF_BYTES);
        assertThat(files.get(2)).isEqualTo(PublicInputsEncoder.encode(List.of("18")));
    }

    @Test
    void deletesTemporaryFilesAfterVerification() {
        List<Path> workDirs = new ArrayList<>();
        BbCliVerifier verifier = verifier((command, timeout) -> {
            workDirs.add(Path.of(argumentAfter(command, "-k")).getParent());
            return new ProcessResult(0, "");
        });

        verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES, List.of()));

        assertThat(workDirs.get(0)).doesNotExist();
    }

    @Test
    void unknownCircuitIsRejected() {
        BbCliVerifier verifier = verifier((command, timeout) -> new ProcessResult(0, ""));

        assertThatExceptionOfType(UnknownCircuitException.class)
                .isThrownBy(() -> verifier.verify("missing", NoirProof.of(PROOF_BYTES, List.of())))
                .withMessageContaining("Registered circuits: [age-over-18]")
                .satisfies(ex -> assertThat(ex.getCircuitName()).isEqualTo("missing"));
    }

    @Test
    void missingExecutableIsBackendError() {
        BbCliVerifier verifier = verifier((command, timeout) -> {
            throw new IOException("Cannot run program \"bb\"");
        });

        assertThatExceptionOfType(NoirBackendException.class)
                .isThrownBy(() -> verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES, List.of())))
                .withMessageContaining("Is Barretenberg installed");
    }

    @Test
    void timeoutIsBackendError() {
        BbCliVerifier verifier = verifier((command, timeout) -> {
            throw new TimeoutException("too slow");
        });

        assertThatExceptionOfType(NoirBackendException.class)
                .isThrownBy(() -> verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES, List.of())))
                .withMessageContaining("timed out");
    }

    @Test
    void oversizedProofIsRejectedBeforeRunningBb() {
        List<List<String>> calls = new ArrayList<>();
        BbCliVerifier verifier = new BbCliVerifier(registry, BbCliOptions.defaults(), (command, timeout) -> {
            calls.add(command);
            return new ProcessResult(0, "");
        }, new ProofLimits(4, 8));

        assertThatIllegalArgumentException()
                .isThrownBy(() -> verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES, List.of())))
                .withMessageContaining("above the limit");
        assertThat(calls).isEmpty();
    }

    @Test
    void tooManyPublicInputsAreRejectedBeforeRunningBb() {
        List<List<String>> calls = new ArrayList<>();
        BbCliVerifier verifier = new BbCliVerifier(registry, BbCliOptions.defaults(), (command, timeout) -> {
            calls.add(command);
            return new ProcessResult(0, "");
        }, new ProofLimits(1024, 1));

        assertThatIllegalArgumentException()
                .isThrownBy(() -> verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES, List.of("1", "2"))))
                .withMessageContaining("public inputs");
        assertThat(calls).isEmpty();
    }

    @Test
    void usesDefaultLimitsUnlessGiven() {
        assertThat(verifier((command, timeout) -> new ProcessResult(0, "")).limits()).isEqualTo(ProofLimits.defaults());
    }

    @Test
    void passesCrsPathWhenConfigured() {
        List<String> captured = new ArrayList<>();
        BbCliOptions options = BbCliOptions.builder().crsPath(Path.of("/var/lib/bb-crs")).build();
        BbCliVerifier verifier = new BbCliVerifier(registry, options, (command, timeout) -> {
            captured.addAll(command);
            return new ProcessResult(0, "");
        });

        verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES));

        assertThat(argumentAfter(captured, "-c")).isEqualTo(Path.of("/var/lib/bb-crs").toString());
    }

    @Test
    void omitsCrsPathByDefault() {
        List<String> captured = new ArrayList<>();
        BbCliVerifier verifier = verifier((command, timeout) -> {
            captured.addAll(command);
            return new ProcessResult(0, "");
        });

        verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES));

        assertThat(captured).doesNotContain("-c");
    }

    // Outputs captured from bb 6.0.0 for proofs that are invalid: they must stay invalid results.
    @ParameterizedTest
    @ValueSource(strings = {
        "UltraVerifier: verification failed at reduction step\nProof verification failed",
        "Assertion failed: (num_public_inputs == static_cast<size_t>(vk->num_public_inputs))\n"
                + "  Reason  : OinkVerifier: num_public_inputs mismatch with VK",
        "UltraHonk proof file size must be a multiple of 32 bytes, got 100" })
    void invalidProofOutputsYieldInvalidResult(String output) {
        BbCliVerifier verifier = verifier((command, timeout) -> new ProcessResult(1, output));

        assertThat(verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES)).valid()).isFalse();
    }

    // Outputs captured from bb 6.0.0 for server-side problems: never reported as invalid proofs.
    @ParameterizedTest
    @ValueSource(strings = {
        "HTTP request failed for http://crs.aztec-labs.com/g1_compressed.dat: Could not establish connection",
        "Unable to open file: /tmp/noir-verify-1/vk (No such file or directory)",
        "Proof verification failed: invalid VK size. Expected 3680 bytes, got 7" })
    void serverSideFailuresAreBackendErrors(String output) {
        BbCliVerifier verifier = verifier((command, timeout) -> new ProcessResult(1, output));

        assertThatExceptionOfType(NoirBackendException.class)
                .isThrownBy(() -> verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES)))
                .withMessageContaining(output);
    }

    @Test
    void crashedProcessIsBackendError() {
        BbCliVerifier verifier = verifier((command, timeout) -> new ProcessResult(137, "Killed"));

        assertThatExceptionOfType(NoirBackendException.class)
                .isThrownBy(() -> verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES)))
                .withMessageContaining("exit code 137");
    }

    @Test
    void rejectsVerificationWhenAllSlotsStayBusy() throws Exception {
        CountDownLatch running = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        BbCliOptions options = BbCliOptions.builder().maxConcurrentVerifications(1)
                .queueTimeout(Duration.ofMillis(100)).build();
        BbCliVerifier verifier = new BbCliVerifier(registry, options, (command, timeout) -> {
            running.countDown();
            release.await(10, TimeUnit.SECONDS);
            return new ProcessResult(0, "");
        });
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<VerificationResult> first = executor.submit(
                    () -> verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES)));
            assertThat(running.await(10, TimeUnit.SECONDS)).isTrue();

            assertThatExceptionOfType(VerificationCapacityExceededException.class)
                    .isThrownBy(() -> verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES)))
                    .withMessageContaining("slots stayed busy");

            release.countDown();
            assertThat(first.get(10, TimeUnit.SECONDS).valid()).isTrue();
            assertThat(verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES)).valid()).isTrue();
        }
        finally {
            release.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void releasesSlotWhenBackendFails() {
        BbCliOptions options = BbCliOptions.builder().maxConcurrentVerifications(1)
                .queueTimeout(Duration.ZERO).build();
        BbCliVerifier verifier = new BbCliVerifier(registry, options, (command, timeout) -> {
            throw new IOException("boom");
        });

        for (int i = 0; i < 3; i++) {
            assertThatExceptionOfType(NoirBackendException.class)
                    .isThrownBy(() -> verifier.verify("age-over-18", NoirProof.of(PROOF_BYTES)))
                    .isNotInstanceOf(VerificationCapacityExceededException.class);
        }
    }

    @Test
    void reportsBbVersion() {
        BbCliVerifier verifier = verifier((command, timeout) -> {
            assertThat(command).containsExactly("bb", "--version");
            return new ProcessResult(0, "6.0.0\n");
        });

        assertThat(verifier.version()).isEqualTo("6.0.0");
    }

    @Test
    void versionFailsClearlyWhenBbIsMissing() {
        BbCliVerifier verifier = verifier((command, timeout) -> {
            throw new IOException("Cannot run program \"bb\"");
        });

        assertThatExceptionOfType(NoirBackendException.class).isThrownBy(verifier::version)
                .withMessageContaining("Could not run 'bb'");
    }

    private BbCliVerifier verifier(ProcessRunner runner) {
        return new BbCliVerifier(registry, BbCliOptions.defaults(), runner);
    }

    private static String argumentAfter(List<String> command, String flag) {
        return command.get(command.indexOf(flag) + 1);
    }
}
