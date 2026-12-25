package io.github.noirspring.samples.age;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import io.github.noirspring.core.NoirBackendException;
import io.github.noirspring.core.NoirProof;
import io.github.noirspring.core.VerificationCapacityExceededException;
import io.github.noirspring.core.VerificationResult;
import io.github.noirspring.samples.age.AgeVerificationController.AgeVerificationRequest;
import io.github.noirspring.samples.age.AgeVerificationController.AgeVerificationResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class AgeVerificationControllerTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-01T00:00:00Z"), ZoneOffset.UTC);

    private final List<NoirProof> received = new ArrayList<>();

    private final AgeVerificationController controller = new AgeVerificationController((circuit, proof) -> {
        received.add(proof);
        return VerificationResult.valid(circuit, Duration.ofMillis(7));
    }, CLOCK);

    @Test
    void publicInputsAreSetByTheServer() {
        AgeVerificationResponse response = controller.verify(new AgeVerificationRequest(new byte[] { 1, 2, 3 }));

        assertThat(response.verified()).isTrue();
        assertThat(received).singleElement()
                .satisfies(proof -> assertThat(proof.publicInputs()).containsExactly("2026", "18"));
    }

    @Test
    void missingProofIsRejected() {
        assertThatIllegalArgumentException().isThrownBy(() -> controller.verify(new AgeVerificationRequest(null)));
        assertThatIllegalArgumentException().isThrownBy(() -> controller.verify(new AgeVerificationRequest(new byte[0])));
        assertThat(received).isEmpty();
    }

    @Test
    void overloadAsksClientToRetry() {
        var response = controller.overloaded(new VerificationCapacityExceededException("all slots busy"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getHeaders().getFirst("Retry-After")).isEqualTo("1");
    }

    @Test
    void backendFailureDoesNotLeakDetails() {
        var response = controller.backendUnavailable(new NoirBackendException("bb not found at /opt/secret/bb"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).doesNotContainValue("bb not found at /opt/secret/bb");
    }
}
