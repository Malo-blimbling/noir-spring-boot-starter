package io.github.noirspring.core;

/**
 * Thrown by {@link NoirVerifier#requireValid(String, NoirProof)} when a proof is invalid.
 *
 * <p>The message never contains backend output, so it can be returned to clients. The
 * backend diagnostic stays available through {@link #getResult()}.
 */
public class InvalidProofException extends NoirException {

    private static final long serialVersionUID = 1L;

    private final transient VerificationResult result;

    public InvalidProofException(VerificationResult result) {
        super("Invalid proof for circuit '" + result.circuitName() + "'");
        this.result = result;
    }

    /**
     * Returns the failed verification result, including the backend diagnostic.
     *
     * @return the verification result
     */
    public VerificationResult getResult() {
        return result;
    }
}
