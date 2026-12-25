package io.github.noirspring.core;

import java.util.Collection;

/**
 * Thrown when a proof is verified against a circuit that is not registered.
 */
public class UnknownCircuitException extends NoirException {

    private static final long serialVersionUID = 1L;

    private final String circuitName;

    public UnknownCircuitException(String circuitName) {
        super("No Noir circuit registered under the name '" + circuitName + "'");
        this.circuitName = circuitName;
    }

    /**
     * Creates the exception, listing the registered circuits to help spot a typo.
     *
     * @param circuitName the requested circuit name
     * @param registeredNames the names of the registered circuits
     */
    public UnknownCircuitException(String circuitName, Collection<String> registeredNames) {
        super("No Noir circuit registered under the name '" + circuitName + "'. Registered circuits: "
                + registeredNames + ". Declare it under noir.circuits." + circuitName + ".verification-key");
        this.circuitName = circuitName;
    }

    /**
     * Returns the circuit name that was requested.
     *
     * @return the unknown circuit name
     */
    public String getCircuitName() {
        return circuitName;
    }
}
