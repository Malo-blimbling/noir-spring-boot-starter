package io.github.noirspring.core.circuit;

import java.util.Arrays;
import java.util.Objects;

/**
 * A Noir circuit known to the verifier: a name and its verification key.
 */
public final class CircuitDefinition {

    private final String name;
    private final byte[] verificationKey;

    /**
     * Creates a circuit definition.
     *
     * @param name the unique circuit name, used to select the circuit at verification time
     * @param verificationKey the circuit's verification key, as written by {@code bb write_vk}
     * @throws IllegalArgumentException if the name is blank or the key is empty
     */
    public CircuitDefinition(String name, byte[] verificationKey) {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(verificationKey, "verificationKey must not be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (verificationKey.length == 0) {
            throw new IllegalArgumentException("verificationKey of circuit '" + name + "' must not be empty");
        }
        this.name = name;
        this.verificationKey = verificationKey.clone();
    }

    public String name() {
        return name;
    }

    /**
     * Returns a copy of the verification key.
     *
     * @return the verification key bytes
     */
    public byte[] verificationKey() {
        return verificationKey.clone();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CircuitDefinition that)) {
            return false;
        }
        return name.equals(that.name) && Arrays.equals(verificationKey, that.verificationKey);
    }

    @Override
    public int hashCode() {
        return 31 * name.hashCode() + Arrays.hashCode(verificationKey);
    }

    @Override
    public String toString() {
        return "CircuitDefinition[name=" + name + ", verificationKeyBytes=" + verificationKey.length + "]";
    }
}
