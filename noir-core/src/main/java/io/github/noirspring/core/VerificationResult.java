package io.github.noirspring.core;

import java.time.Duration;
import java.util.Objects;

/**
 * The outcome of verifying a {@link NoirProof} against a circuit.
 *
 * @param circuitName the name of the circuit the proof was verified against
 * @param valid whether the proof is valid
 * @param duration how long the verification took
 * @param detail backend diagnostic output, empty when there is none
 */
public record VerificationResult(String circuitName, boolean valid, Duration duration, String detail) {

    public VerificationResult {
        Objects.requireNonNull(circuitName, "circuitName must not be null");
        Objects.requireNonNull(duration, "duration must not be null");
        detail = (detail != null) ? detail : "";
    }

    /**
     * Creates a successful result.
     *
     * @param circuitName the circuit name
     * @param duration the verification duration
     * @return a valid result
     */
    public static VerificationResult valid(String circuitName, Duration duration) {
        return new VerificationResult(circuitName, true, duration, "");
    }

    /**
     * Creates a failed result.
     *
     * @param circuitName the circuit name
     * @param duration the verification duration
     * @param detail why verification failed, as reported by the backend
     * @return an invalid result
     */
    public static VerificationResult invalid(String circuitName, Duration duration, String detail) {
        return new VerificationResult(circuitName, false, duration, detail);
    }
}
