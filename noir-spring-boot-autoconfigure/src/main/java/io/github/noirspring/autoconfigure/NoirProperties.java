package io.github.noirspring.autoconfigure;

import io.github.noirspring.core.ProofLimits;
import io.github.noirspring.core.bb.BbCliOptions;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;
import org.springframework.util.unit.DataSize;

/**
 * Configuration properties for Noir proof verification, bound to the {@code noir} prefix.
 */
@ConfigurationProperties(prefix = "noir")
public class NoirProperties {

    /**
     * Whether Noir proof verification is enabled.
     */
    private boolean enabled = true;

    /**
     * Barretenberg command-line backend settings.
     */
    private final Bb bb = new Bb();

    /**
     * Limits applied to incoming proofs before verification.
     */
    private final Limits limits = new Limits();

    /**
     * Circuits available for verification, keyed by circuit name. Use lowercase letters, digits
     * and dashes in names (for example "age-over-18"): Spring Boot drops other characters from
     * map keys unless they are written in brackets.
     */
    private final Map<String, Circuit> circuits = new LinkedHashMap<>();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Bb getBb() {
        return bb;
    }

    public Limits getLimits() {
        return limits;
    }

    public Map<String, Circuit> getCircuits() {
        return circuits;
    }

    /**
     * Barretenberg command-line backend settings.
     */
    public static class Bb {

        /**
         * Name or absolute path of the bb executable.
         */
        private String executable = BbCliOptions.DEFAULT_EXECUTABLE;

        /**
         * Proving scheme passed to bb as --scheme.
         */
        private String scheme = BbCliOptions.DEFAULT_SCHEME;

        /**
         * Maximum duration of a single verification.
         */
        private Duration timeout = BbCliOptions.DEFAULT_TIMEOUT;

        /**
         * Additional arguments appended to "bb verify".
         */
        private List<String> extraArguments = new ArrayList<>();

        public String getExecutable() {
            return executable;
        }

        public void setExecutable(String executable) {
            this.executable = executable;
        }

        public String getScheme() {
            return scheme;
        }

        public void setScheme(String scheme) {
            this.scheme = scheme;
        }

        public Duration getTimeout() {
            return timeout;
        }

        public void setTimeout(Duration timeout) {
            this.timeout = timeout;
        }

        public List<String> getExtraArguments() {
            return extraArguments;
        }

        public void setExtraArguments(List<String> extraArguments) {
            this.extraArguments = extraArguments;
        }
    }

    /**
     * Limits applied to incoming proofs before verification.
     */
    public static class Limits {

        /**
         * Maximum size of a proof. Larger proofs are rejected before verification.
         */
        private DataSize maxProofSize = DataSize.ofBytes(ProofLimits.DEFAULT_MAX_PROOF_BYTES);

        /**
         * Maximum number of public inputs of a proof.
         */
        private int maxPublicInputs = ProofLimits.DEFAULT_MAX_PUBLIC_INPUTS;

        public DataSize getMaxProofSize() {
            return maxProofSize;
        }

        public void setMaxProofSize(DataSize maxProofSize) {
            this.maxProofSize = maxProofSize;
        }

        public int getMaxPublicInputs() {
            return maxPublicInputs;
        }

        public void setMaxPublicInputs(int maxPublicInputs) {
            this.maxPublicInputs = maxPublicInputs;
        }

        ProofLimits toProofLimits() {
            long bytes = maxProofSize.toBytes();
            if (bytes > Integer.MAX_VALUE) {
                throw new IllegalStateException("noir.limits.max-proof-size must not exceed "
                        + Integer.MAX_VALUE + " bytes");
            }
            return new ProofLimits((int) bytes, maxPublicInputs);
        }
    }

    /**
     * A circuit available for verification.
     */
    public static class Circuit {

        /**
         * Location of the circuit's verification key, as written by "bb write_vk", for example
         * "classpath:circuits/age-over-18/vk".
         */
        private Resource verificationKey;

        public Resource getVerificationKey() {
            return verificationKey;
        }

        public void setVerificationKey(Resource verificationKey) {
            this.verificationKey = verificationKey;
        }
    }
}
