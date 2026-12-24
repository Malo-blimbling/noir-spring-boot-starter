package io.github.noirspring.core;

/**
 * Thrown when the verification backend fails to run, for example because it is not installed
 * or timed out. An invalid proof is not an error: it yields an invalid {@link VerificationResult}.
 */
public class NoirBackendException extends NoirException {

    private static final long serialVersionUID = 1L;

    public NoirBackendException(String message) {
        super(message);
    }

    public NoirBackendException(String message, Throwable cause) {
        super(message, cause);
    }
}
