package io.github.noirspring.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.noirspring.core.NoirProof;
import io.github.noirspring.core.NoirVerifier;
import io.github.noirspring.core.ProofLimits;
import io.github.noirspring.core.VerificationResult;
import io.github.noirspring.core.bb.BbCliVerifier;
import io.github.noirspring.core.circuit.CircuitRegistry;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

class NoirAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(NoirAutoConfiguration.class));

    @Test
    void registersBbVerifierByDefault() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(NoirVerifier.class);
            assertThat(context.getBean(NoirVerifier.class)).isInstanceOf(BbCliVerifier.class);
            assertThat(context.getBean(CircuitRegistry.class).names()).isEmpty();
        });
    }

    @Test
    void loadsConfiguredCircuits() {
        contextRunner
                .withPropertyValues("noir.circuits.test-circuit.verification-key=classpath:circuits/test-circuit/vk")
                .run(context -> {
                    CircuitRegistry registry = context.getBean(CircuitRegistry.class);
                    assertThat(registry.require("test-circuit").verificationKey())
                            .isEqualTo("test-verification-key".getBytes(StandardCharsets.UTF_8));
                });
    }

    @Test
    void bindsBbOptions() {
        contextRunner
                .withPropertyValues("noir.bb.executable=/opt/bb/bin/bb", "noir.bb.scheme=ultra_keccak_honk",
                        "noir.bb.timeout=5s", "noir.bb.extra-arguments=--verbose")
                .run(context -> {
                    BbCliVerifier verifier = context.getBean(BbCliVerifier.class);
                    assertThat(verifier.options().executable()).isEqualTo("/opt/bb/bin/bb");
                    assertThat(verifier.options().scheme()).isEqualTo("ultra_keccak_honk");
                    assertThat(verifier.options().timeout()).isEqualTo(Duration.ofSeconds(5));
                    assertThat(verifier.options().extraArguments()).containsExactly("--verbose");
                });
    }

    @Test
    void bindsProofLimits() {
        contextRunner
                .withPropertyValues("noir.limits.max-proof-size=64KB", "noir.limits.max-public-inputs=4")
                .run(context -> {
                    BbCliVerifier verifier = context.getBean(BbCliVerifier.class);
                    assertThat(verifier.limits()).isEqualTo(new ProofLimits(64 * 1024, 4));
                });
    }

    @Test
    void usesDefaultProofLimits() {
        contextRunner.run(context -> assertThat(context.getBean(BbCliVerifier.class).limits())
                .isEqualTo(ProofLimits.defaults()));
    }

    @Test
    void failsFastWhenVerificationKeyIsMissing() {
        contextRunner
                .withPropertyValues("noir.circuits.ghost.verification-key=classpath:circuits/ghost/vk")
                .run(context -> assertThat(context).hasFailed()
                        .getFailure()
                        .rootCause()
                        .hasMessageContaining("Verification key of Noir circuit 'ghost' not found"));
    }

    @Test
    void backsOffWhenDisabled() {
        contextRunner.withPropertyValues("noir.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(NoirVerifier.class));
    }

    @Test
    void backsOffWhenUserDefinesVerifier() {
        contextRunner.withUserConfiguration(CustomVerifierConfiguration.class).run(context -> {
            assertThat(context).hasSingleBean(NoirVerifier.class);
            assertThat(context.getBean(NoirVerifier.class)).isSameAs(CustomVerifierConfiguration.VERIFIER);
        });
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomVerifierConfiguration {

        static final NoirVerifier VERIFIER = (String circuit, NoirProof proof) ->
                VerificationResult.valid(circuit, Duration.ZERO);

        @Bean
        NoirVerifier customVerifier() {
            return VERIFIER;
        }
    }
}
