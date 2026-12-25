package io.github.noirspring.core.circuit;

import io.github.noirspring.core.UnknownCircuitException;
import java.util.Optional;
import java.util.Set;

/**
 * Looks up the circuits a verifier can check proofs against.
 */
public interface CircuitRegistry {

    /**
     * Finds a circuit by name.
     *
     * @param name the circuit name
     * @return the circuit, or empty if none is registered under that name
     */
    Optional<CircuitDefinition> find(String name);

    /**
     * Returns the names of all registered circuits.
     *
     * @return an unmodifiable set of circuit names
     */
    Set<String> names();

    /**
     * Returns the circuit registered under the given name.
     *
     * @param name the circuit name
     * @return the circuit
     * @throws UnknownCircuitException if no circuit is registered under that name
     */
    default CircuitDefinition require(String name) {
        return find(name).orElseThrow(() -> new UnknownCircuitException(name, names()));
    }
}
