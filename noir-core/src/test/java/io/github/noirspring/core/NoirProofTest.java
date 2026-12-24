package io.github.noirspring.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NoirProofTest {

    @Test
    void isImmutable() {
        byte[] bytes = { 1, 2, 3 };
        List<String> inputs = new ArrayList<>(List.of("18"));

        NoirProof proof = NoirProof.of(bytes, inputs);
        bytes[0] = 9;
        inputs.add("19");
        proof.proof()[1] = 9;

        assertThat(proof.proof()).containsExactly(1, 2, 3);
        assertThat(proof.publicInputs()).containsExactly("18");
    }

    @Test
    void rejectsEmptyProof() {
        assertThatIllegalArgumentException().isThrownBy(() -> NoirProof.of(new byte[0], List.of()));
    }

    @Test
    void comparesByContent() {
        assertThat(NoirProof.of(new byte[] { 1 }, List.of("2")))
                .isEqualTo(NoirProof.of(new byte[] { 1 }, List.of("2")))
                .hasSameHashCodeAs(NoirProof.of(new byte[] { 1 }, List.of("2")));
    }
}
