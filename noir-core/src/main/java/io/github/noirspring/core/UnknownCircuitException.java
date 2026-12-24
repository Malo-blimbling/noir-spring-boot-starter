package io.github.noirspring.core;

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
     * Returns the circuit name that was requested.
     *
     * @return the unknown circuit name
     */
    public String getCircuitName() {
        return circuitName;
    }
}
