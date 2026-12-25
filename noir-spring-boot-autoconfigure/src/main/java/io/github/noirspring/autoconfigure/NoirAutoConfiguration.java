package io.github.noirspring.autoconfigure;

import io.github.noirspring.core.NoirVerifier;
import io.github.noirspring.core.ProofLimits;
import io.github.noirspring.core.bb.BbCliOptions;
import io.github.noirspring.core.bb.BbCliVerifier;
import io.github.noirspring.core.bb.DefaultProcessRunner;
import io.github.noirspring.core.bb.ProcessRunner;
import io.github.noirspring.core.circuit.CircuitDefinition;
import io.github.noirspring.core.circuit.CircuitRegistry;
import io.github.noirspring.core.circuit.InMemoryCircuitRegistry;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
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
 * off when the application defines its own. Invalid configuration stops the application at
 * startup with a report naming the property to fix.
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
    @ConditionalOnMissingBean(NoirVerifier.class)
    public BbCliVerifier noirVerifier(CircuitRegistry circuitRegistry, ProcessRunner processRunner,
            NoirProperties properties) {
        return new BbCliVerifier(circuitRegistry, bbOptions(properties.getBb()), processRunner,
                proofLimits(properties.getLimits()));
    }

    @Bean
    @ConditionalOnBean(BbCliVerifier.class)
    @ConditionalOnProperty(prefix = "noir.bb", name = "check-on-startup", havingValue = "true", matchIfMissing = true)
    NoirStartupReporter noirStartupReporter(BbCliVerifier verifier, CircuitRegistry circuitRegistry) {
        return new NoirStartupReporter(verifier, circuitRegistry);
    }

    static BbCliOptions bbOptions(NoirProperties.Bb bb) {
        if (bb.getCrsPath() != null && !Files.isDirectory(bb.getCrsPath())) {
            throw new NoirConfigurationException("noir.bb.crs-path",
                    "The CRS directory '" + bb.getCrsPath() + "' does not exist or is not a directory.",
                    "Create the directory and copy Barretenberg's CRS files into it (for example from ~/.bb-crs "
                            + "on a machine with internet access), or remove noir.bb.crs-path.");
        }
        BbCliOptions.Builder builder = BbCliOptions.builder()
                .executable(bb.getExecutable())
                .scheme(bb.getScheme())
                .timeout(bb.getTimeout())
                .extraArguments(bb.getExtraArguments())
                .crsPath(bb.getCrsPath())
                .queueTimeout(bb.getQueueTimeout());
        if (bb.getMaxConcurrentVerifications() != null) {
            builder.maxConcurrentVerifications(bb.getMaxConcurrentVerifications());
        }
        try {
            return builder.build();
        }
        catch (IllegalArgumentException | NullPointerException ex) {
            throw new NoirConfigurationException("noir.bb.*", ex.getMessage(),
                    "Fix the noir.bb.* properties: executable and scheme must not be blank, timeout and "
                            + "max-concurrent-verifications must be positive, queue-timeout must not be negative.",
                    ex);
        }
    }

    static ProofLimits proofLimits(NoirProperties.Limits limits) {
        try {
            return limits.toProofLimits();
        }
        catch (IllegalArgumentException ex) {
            throw new NoirConfigurationException("noir.limits.*", ex.getMessage(),
                    "Set noir.limits.max-proof-size to a positive size of at most 2GB and "
                            + "noir.limits.max-public-inputs to zero or more.",
                    ex);
        }
    }

    private static CircuitDefinition load(String name, NoirProperties.Circuit circuit) {
        String property = "noir.circuits." + name + ".verification-key";
        Resource verificationKey = circuit.getVerificationKey();
        if (verificationKey == null) {
            throw new NoirConfigurationException(property, "No verification key is configured for circuit '"
                    + name + "'.", "Set " + property + ", for example to classpath:circuits/" + name + "/vk.");
        }
        if (!verificationKey.exists()) {
            throw new NoirConfigurationException(property, "Verification key of Noir circuit '" + name
                    + "' not found: " + verificationKey.getDescription(),
                    "Generate it with 'bb write_vk' and check the location in " + property + ".");
        }
        byte[] bytes;
        try (InputStream in = verificationKey.getInputStream()) {
            bytes = in.readAllBytes();
        }
        catch (IOException ex) {
            throw new NoirConfigurationException(property, "Could not read the verification key of Noir circuit '"
                    + name + "': " + ex.getMessage(), "Check that " + property + " points to a readable file.", ex);
        }
        if (bytes.length == 0) {
            throw new NoirConfigurationException(property, "The verification key of Noir circuit '" + name
                    + "' is empty.", "Regenerate it with 'bb write_vk'.");
        }
        return new CircuitDefinition(name, bytes);
    }
}
