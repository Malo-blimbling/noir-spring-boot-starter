package io.github.noirspring.autoconfigure;

import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

/**
 * Turns a {@link NoirConfigurationException} into Spring Boot's "APPLICATION FAILED TO START"
 * report, naming the property to fix and how to fix it.
 */
class NoirConfigurationFailureAnalyzer extends AbstractFailureAnalyzer<NoirConfigurationException> {

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, NoirConfigurationException cause) {
        String description = "Invalid Noir configuration for property '" + cause.getProperty() + "':\n\n    "
                + cause.getMessage();
        return new FailureAnalysis(description, cause.getAction(), cause);
    }
}
