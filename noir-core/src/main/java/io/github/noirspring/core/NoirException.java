package io.github.noirspring.core;

/**
 * Base class of all exceptions thrown by this library.
 */
public class NoirException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NoirException(String message) {
        super(message);
    }

    public NoirException(String message, Throwable cause) {
        super(message, cause);
    }
}
