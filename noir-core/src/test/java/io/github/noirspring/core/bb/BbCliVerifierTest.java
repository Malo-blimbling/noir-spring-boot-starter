package io.github.noirspring.core.bb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import io.github.noirspring.core.NoirBackendException;
import io.github.noirspring.core.NoirProof;
import io.github.noirspring.core.ProofLimits;
import io.github.noirspring.core.UnknownCircuitException;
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
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Test;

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
        BbCliOptions options = new BbCliOptions("/opt/bb", "ultra_honk", Duration.ofSeconds(5), List.of("--verbose"));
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

    private BbCliVerifier verifier(ProcessRunner runner) {
        return new BbCliVerifier(registry, BbCliOptions.defaults(), runner);
    }

    private static String argumentAfter(List<String> command, String flag) {
        return command.get(command.indexOf(flag) + 1);
    }
}
