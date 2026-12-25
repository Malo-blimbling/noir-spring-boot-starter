package io.github.noirspring.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class NoirVerifierTest {

    private static final NoirProof PROOF = NoirProof.of(new byte[] { 1 }, "2026", "18");

    @Test
    void requireValidReturnsSuccessfulResult() {
        NoirVerifier verifier = (circuit, proof) -> VerificationResult.valid(circuit, Duration.ZERO);

        assertThat(verifier.requireValid("age-over-18", PROOF).valid()).isTrue();
    }

    @Test
    void requireValidThrowsWithoutLeakingBackendOutput() {
        NoirVerifier verifier = (circuit, proof) ->
                VerificationResult.invalid(circuit, Duration.ZERO, "failed at /tmp/noir-verify-1/vk");

        assertThatExceptionOfType(InvalidProofException.class)
                .isThrownBy(() -> verifier.requireValid("age-over-18", PROOF))
                .withMessage("Invalid proof for circuit 'age-over-18'")
                .satisfies(ex -> assertThat(ex.getResult().detail()).contains("/tmp/noir-verify-1/vk"));
    }

    @Test
    void varargsFactoryKeepsInputOrder() {
        assertThat(PROOF.publicInputs()).containsExactly("2026", "18");
        assertThat(NoirProof.of(new byte[] { 1 }).publicInputs()).isEmpty();
    }
}
