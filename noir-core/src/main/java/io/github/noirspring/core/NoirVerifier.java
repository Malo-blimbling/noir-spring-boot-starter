package io.github.noirspring.core;

/**
 * Verifies Noir zero-knowledge proofs against registered circuits.
 *
 * <p>Implementations must be thread-safe.
 */
public interface NoirVerifier {

    /**
     * Verifies a proof against the named circuit.
     *
     * @param circuitName the name of a registered circuit
     * @param proof the proof to verify
     * @return the verification result; never {@code null}
     * @throws UnknownCircuitException if no circuit is registered under {@code circuitName}
     * @throws IllegalArgumentException if a public input is malformed
     * @throws NoirBackendException if the verification backend could not run
     */
    VerificationResult verify(String circuitName, NoirProof proof);

    /**
     * Convenience variant of {@link #verify(String, NoirProof)} returning only validity.
     *
     * @param circuitName the name of a registered circuit
     * @param proof the proof to verify
     * @return {@code true} if the proof is valid
     */
    default boolean isValid(String circuitName, NoirProof proof) {
        return verify(circuitName, proof).valid();
    }

    /**
     * Verifies a proof and throws if it is invalid. Convenient in web controllers, where an
     * exception handler can turn {@link InvalidProofException} into a {@code 4xx} response.
     *
     * @param circuitName the name of a registered circuit
     * @param proof the proof to verify
     * @return the successful verification result
     * @throws InvalidProofException if the proof is invalid
     */
    default VerificationResult requireValid(String circuitName, NoirProof proof) {
        VerificationResult result = verify(circuitName, proof);
        if (!result.valid()) {
            throw new InvalidProofException(result);
        }
        return result;
    }
}
