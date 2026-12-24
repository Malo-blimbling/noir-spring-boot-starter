package io.github.noirspring.core.circuit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import io.github.noirspring.core.UnknownCircuitException;
import java.util.List;
import org.junit.jupiter.api.Test;

class InMemoryCircuitRegistryTest {

    private static final CircuitDefinition AGE = new CircuitDefinition("age-over-18", new byte[] { 1 });

    @Test
    void findsRegisteredCircuit() {
        InMemoryCircuitRegistry registry = new InMemoryCircuitRegistry(List.of(AGE));

        assertThat(registry.find("age-over-18")).contains(AGE);
        assertThat(registry.require("age-over-18")).isEqualTo(AGE);
        assertThat(registry.names()).containsExactly("age-over-18");
    }

    @Test
    void requireThrowsForUnknownCircuit() {
        InMemoryCircuitRegistry registry = new InMemoryCircuitRegistry(List.of());

        assertThat(registry.find("missing")).isEmpty();
        assertThatExceptionOfType(UnknownCircuitException.class).isThrownBy(() -> registry.require("missing"));
    }

    @Test
    void rejectsDuplicateNames() {
        CircuitDefinition other = new CircuitDefinition("age-over-18", new byte[] { 2 });

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new InMemoryCircuitRegistry(List.of(AGE, other)))
                .withMessageContaining("age-over-18");
    }
}
