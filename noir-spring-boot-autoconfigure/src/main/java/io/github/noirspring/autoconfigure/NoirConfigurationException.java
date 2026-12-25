package io.github.noirspring.autoconfigure;

/**
 * Thrown at startup when the {@code noir.*} configuration is invalid. Spring Boot reports it
 * through {@link NoirConfigurationFailureAnalyzer}, with the property to fix.
 */
public class NoirConfigurationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String property;

    private final String action;

    public NoirConfigurationException(String property, String message, String action) {
        this(property, message, action, null);
    }

    public NoirConfigurationException(String property, String message, String action, Throwable cause) {
        super(message, cause);
        this.property = property;
        this.action = action;
    }

    /**
     * Returns the property to fix.
     *
     * @return the property name, for example {@code noir.bb.timeout}
     */
    public String getProperty() {
        return property;
    }

    /**
     * Returns what the user should do to fix the problem.
     *
     * @return the suggested action
     */
    public String getAction() {
        return action;
    }
}
