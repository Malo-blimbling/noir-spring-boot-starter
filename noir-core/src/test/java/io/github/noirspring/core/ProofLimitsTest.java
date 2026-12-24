package io.github.noirspring.core;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import org.junit.jupiter.api.Test;

class ProofLimitsTest {

    @Test
    void acceptsProofAtTheLimits() {
        ProofLimits limits = new ProofLimits(3, 2);

        assertThatCode(() -> limits.check(NoirProof.of(new byte[3], List.of("1", "2")))).doesNotThrowAnyException();
    }

    @Test
    void rejectsOversizedProof() {
        ProofLimits limits = new ProofLimits(3, 2);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> limits.check(NoirProof.of(new byte[4], List.of())))
                .withMessageContaining("4 bytes");
    }

    @Test
    void rejectsTooManyPublicInputs() {
        ProofLimits limits = new ProofLimits(3, 2);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> limits.check(NoirProof.of(new byte[1], List.of("1", "2", "3"))))
                .withMessageContaining("3 public inputs");
    }

    @Test
    void rejectsInvalidLimits() {
        assertThatIllegalArgumentException().isThrownBy(() -> new ProofLimits(0, 1));
        assertThatIllegalArgumentException().isThrownBy(() -> new ProofLimits(1, -1));
    }
}
