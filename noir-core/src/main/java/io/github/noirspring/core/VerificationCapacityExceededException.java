package io.github.noirspring.core;

/**
 * Thrown when every verification slot stayed busy for longer than the configured queue timeout.
 * The server is overloaded: callers should answer with {@code 503 Service Unavailable} or
 * {@code 429 Too Many Requests} and let the client retry later.
 */
public class VerificationCapacityExceededException extends NoirBackendException {

    private static final long serialVersionUID = 1L;

    public VerificationCapacityExceededException(String message) {
        super(message);
    }
}
