package io.github.noirspring.core.bb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import io.github.noirspring.core.NoirBackendException;
import io.github.noirspring.core.NoirProof;
import io.github.noirspring.core.VerificationResult;
import io.github.noirspring.core.circuit.CircuitDefinition;
import io.github.noirspring.core.circuit.InMemoryCircuitRegistry;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verifies real proofs with a real {@code bb} executable. Runs only when the system property
 * {@code noir.it.bb} names the executable, for example
 * {@code ./mvnw verify -Dnoir.it.bb=$HOME/.bb/bb}. Fixtures: {@code fixtures/age_over_18}.
 */
@EnabledIfSystemProperty(named = "noir.it.bb", matches = ".+")
class BbCliVerifierIntegrationTest {

    private static final String CIRCUIT = "age-over-18";

    private static final String FIXTURES = "/fixtures/age_over_18/";

    private final byte[] proof = fixture("proof");

    private final List<String> publicInputs = decodePublicInputs(fixture("public_inputs"));

    private final BbCliVerifier verifier = new BbCliVerifier(
            new InMemoryCircuitRegistry(List.of(new CircuitDefinition(CIRCUIT, fixture("vk")))),
            BbCliOptions.builder().executable(System.getProperty("noir.it.bb"))
                    .timeout(Duration.ofSeconds(120)).build(),
            new DefaultProcessRunner());

    @Test
    void fixturePublicInputsAreCurrentYearAndMinimumAge() {
        assertThat(publicInputs).hasSize(2);
        assertThat(PublicInputsEncoder.parse(publicInputs.get(0), 0)).hasToString("2026");
        assertThat(PublicInputsEncoder.parse(publicInputs.get(1), 1)).hasToString("18");
    }

    @Test
    void acceptsValidProof() {
        VerificationResult result = verifier.verify(CIRCUIT, NoirProof.of(proof, publicInputs));

        assertThat(result.valid()).as(result.detail()).isTrue();
    }

    @Test
    void acceptsDecimalPublicInputs() {
        assertThat(verifier.isValid(CIRCUIT, NoirProof.of(proof, List.of("2026", "18")))).isTrue();
    }

    @Test
    void rejectsWeakerStatement() {
        // The same proof must not pass for "min_age = 0": public inputs are bound to the proof.
        assertThat(verifier.isValid(CIRCUIT, NoirProof.of(proof, List.of("2026", "0")))).isFalse();
    }

    @Test
    void rejectsOtherYear() {
        assertThat(verifier.isValid(CIRCUIT, NoirProof.of(proof, List.of("2027", "18")))).isFalse();
    }

    @Test
    void rejectsTamperedProof() {
        byte[] tampered = proof.clone();
        tampered[tampered.length / 2] ^= 0x01;

        assertThat(verifier.isValid(CIRCUIT, NoirProof.of(tampered, publicInputs))).isFalse();
    }

    @Test
    void rejectsProofAgainstAnotherVerificationKey() {
        byte[] otherKey = fixture("vk").clone();
        otherKey[otherKey.length - 1] ^= 0x01;
        BbCliVerifier otherVerifier = new BbCliVerifier(
                new InMemoryCircuitRegistry(List.of(new CircuitDefinition(CIRCUIT, otherKey))),
                verifier.options(), new DefaultProcessRunner());

        assertThat(otherVerifier.isValid(CIRCUIT, NoirProof.of(proof, publicInputs))).isFalse();
    }

    @Test
    void rejectsWrongNumberOfPublicInputs() {
        assertThat(verifier.isValid(CIRCUIT, NoirProof.of(proof, "2026"))).isFalse();
    }

    @Test
    void reportsCorruptedVerificationKeyAsBackendError() {
        BbCliVerifier broken = new BbCliVerifier(
                new InMemoryCircuitRegistry(List.of(new CircuitDefinition(CIRCUIT, new byte[] { 1, 2, 3 }))),
                verifier.options(), new DefaultProcessRunner());

        assertThatExceptionOfType(NoirBackendException.class)
                .isThrownBy(() -> broken.verify(CIRCUIT, NoirProof.of(proof, publicInputs)))
                .withMessageContaining("invalid VK size");
    }

    @Test
    void usesConfiguredCrsDirectory(@TempDir Path crs) {
        BbCliVerifier withCrs = new BbCliVerifier(
                new InMemoryCircuitRegistry(List.of(new CircuitDefinition(CIRCUIT, fixture("vk")))),
                verifier.options().toBuilder().crsPath(crs).build(), new DefaultProcessRunner());

        assertThat(withCrs.isValid(CIRCUIT, NoirProof.of(proof, publicInputs))).isTrue();
        assertThat(crs.resolve("bn254_g1_compressed.dat")).exists();
    }

    @Test
    void reportsBbVersion() {
        assertThat(verifier.version()).isNotBlank();
    }

    private static List<String> decodePublicInputs(byte[] encoded) {
        int size = PublicInputsEncoder.FIELD_ELEMENT_BYTES;
        List<String> inputs = new ArrayList<>();
        for (int offset = 0; offset < encoded.length; offset += size) {
            inputs.add("0x" + HexFormat.of().formatHex(encoded, offset, offset + size));
        }
        return inputs;
    }

    private static byte[] fixture(String name) {
        try (InputStream in = BbCliVerifierIntegrationTest.class.getResourceAsStream(FIXTURES + name)) {
            if (in == null) {
                throw new IllegalStateException("Missing test fixture " + FIXTURES + name);
            }
            return in.readAllBytes();
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
