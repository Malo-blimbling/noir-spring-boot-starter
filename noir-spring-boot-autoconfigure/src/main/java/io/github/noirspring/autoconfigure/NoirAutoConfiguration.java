package io.github.noirspring.autoconfigure;

import io.github.noirspring.core.NoirVerifier;
import io.github.noirspring.core.bb.BbCliOptions;
import io.github.noirspring.core.bb.BbCliVerifier;
import io.github.noirspring.core.bb.DefaultProcessRunner;
import io.github.noirspring.core.bb.ProcessRunner;
import io.github.noirspring.core.circuit.CircuitDefinition;
import io.github.noirspring.core.circuit.CircuitRegistry;
import io.github.noirspring.core.circuit.InMemoryCircuitRegistry;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.Resource;

/**
 * Auto-configuration for Noir zero-knowledge proof verification.
 *
 * <p>Registers a {@link CircuitRegistry} built from {@code noir.circuits.*} and a
 * {@link NoirVerifier} backed by the Barretenberg {@code bb} command-line tool. Every bean backs
 * off when the application defines its own.
 */
@AutoConfiguration
@ConditionalOnProperty(prefix = "noir", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(NoirProperties.class)
public class NoirAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public CircuitRegistry noirCircuitRegistry(NoirProperties properties) {
        List<CircuitDefinition> circuits = new ArrayList<>();
        properties.getCircuits().forEach((name, circuit) -> circuits.add(load(name, circuit)));
        return new InMemoryCircuitRegistry(circuits);
    }

    @Bean
    @ConditionalOnMissingBean
    public ProcessRunner noirProcessRunner() {
        return new DefaultProcessRunner();
    }

    @Bean
    @ConditionalOnMissingBean
    public NoirVerifier noirVerifier(CircuitRegistry circuitRegistry, ProcessRunner processRunner,
            NoirProperties properties) {
        NoirProperties.Bb bb = properties.getBb();
        BbCliOptions options = new BbCliOptions(bb.getExecutable(), bb.getScheme(), bb.getTimeout(),
                bb.getExtraArguments());
        return new BbCliVerifier(circuitRegistry, options, processRunner, properties.getLimits().toProofLimits());
    }

    private static CircuitDefinition load(String name, NoirProperties.Circuit circuit) {
        Resource verificationKey = circuit.getVerificationKey();
        if (verificationKey == null) {
            throw new IllegalStateException(
                    "Property 'noir.circuits." + name + ".verification-key' is required");
        }
        if (!verificationKey.exists()) {
            throw new IllegalStateException("Verification key of Noir circuit '" + name + "' not found: "
                    + verificationKey.getDescription());
        }
        try (InputStream in = verificationKey.getInputStream()) {
            return new CircuitDefinition(name, in.readAllBytes());
        }
        catch (IOException ex) {
            throw new UncheckedIOException("Could not read verification key of Noir circuit '" + name + "'", ex);
        }
    }
}
