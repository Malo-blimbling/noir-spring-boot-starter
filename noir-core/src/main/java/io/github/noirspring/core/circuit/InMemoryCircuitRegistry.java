package io.github.noirspring.core.circuit;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * An immutable {@link CircuitRegistry} backed by a map.
 */
public final class InMemoryCircuitRegistry implements CircuitRegistry {

    private final Map<String, CircuitDefinition> circuits;

    /**
     * Creates a registry holding the given circuits.
     *
     * @param circuits the circuits to register
     * @throws IllegalArgumentException if two circuits share the same name
     */
    public InMemoryCircuitRegistry(Collection<CircuitDefinition> circuits) {
        Objects.requireNonNull(circuits, "circuits must not be null");
        Map<String, CircuitDefinition> byName = new LinkedHashMap<>();
        for (CircuitDefinition circuit : circuits) {
            Objects.requireNonNull(circuit, "circuits must not contain null");
            if (byName.putIfAbsent(circuit.name(), circuit) != null) {
                throw new IllegalArgumentException("Duplicate circuit name '" + circuit.name() + "'");
            }
        }
        this.circuits = Collections.unmodifiableMap(byName);
    }

    @Override
    public Optional<CircuitDefinition> find(String name) {
        return Optional.ofNullable(circuits.get(name));
    }

    @Override
    public Set<String> names() {
        return circuits.keySet();
    }
}
