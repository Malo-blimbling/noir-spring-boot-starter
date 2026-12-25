package io.github.noirspring.samples.age;

import io.github.noirspring.core.NoirBackendException;
import io.github.noirspring.core.NoirProof;
import io.github.noirspring.core.NoirVerifier;
import io.github.noirspring.core.VerificationCapacityExceededException;
import io.github.noirspring.core.VerificationResult;
import java.time.Clock;
import java.time.Year;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Accepts a proof that the user is at least {@value #MIN_AGE} years old. The server never sees
 * the birth year: only the proof.
 *
 * <p>The public inputs {@code [current_year, min_age]} are set by the server, never taken from
 * the request: otherwise a client could prove {@code min_age = 0} and pass the check.
 */
@RestController
@RequestMapping("/api/age")
class AgeVerificationController {

    static final String CIRCUIT = "age-over-18";

    static final int MIN_AGE = 18;

    private static final Logger log = LoggerFactory.getLogger(AgeVerificationController.class);

    private final NoirVerifier verifier;

    private final Clock clock;

    AgeVerificationController(NoirVerifier verifier, Clock clock) {
        this.verifier = verifier;
        this.clock = clock;
    }

    @PostMapping("/verify")
    AgeVerificationResponse verify(@RequestBody AgeVerificationRequest request) {
        if (request == null || request.proof() == null || request.proof().length == 0) {
            throw new IllegalArgumentException("proof is required");
        }
        List<String> publicInputs = List.of(String.valueOf(Year.now(clock).getValue()), String.valueOf(MIN_AGE));
        VerificationResult result = verifier.verify(CIRCUIT, NoirProof.of(request.proof(), publicInputs));
        if (!result.valid()) {
            // bb output stays in the server logs: it may contain file system paths.
            log.debug("Proof rejected for circuit {}: {}", CIRCUIT, result.detail());
        }
        return new AgeVerificationResponse(result.valid(), result.duration().toMillis());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(VerificationCapacityExceededException.class)
    ResponseEntity<Map<String, String>> overloaded(VerificationCapacityExceededException ex) {
        log.warn("Proof verification capacity exceeded: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, "1")
                .body(Map.of("error", "Too many verifications in progress, retry shortly"));
    }

    @ExceptionHandler(NoirBackendException.class)
    ResponseEntity<Map<String, String>> backendUnavailable(NoirBackendException ex) {
        log.error("Proof verification backend failed", ex);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", "Verification is temporarily unavailable"));
    }

    /**
     * @param proof the proof bytes, Base64-encoded in JSON
     */
    record AgeVerificationRequest(byte[] proof) {
    }

    record AgeVerificationResponse(boolean verified, long verificationMillis) {
    }
}
