package io.github.noirspring.core.bb;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Options for invoking the Barretenberg {@code bb} command-line tool.
 *
 * <p>Create them with {@link #defaults()} or {@link #builder()}:
 *
 * <pre>{@code
 * BbCliOptions options = BbCliOptions.builder()
 *         .executable("/opt/bb/bb")
 *         .crsPath(Path.of("/var/lib/bb-crs"))
 *         .build();
 * }</pre>
 *
 * @param executable the {@code bb} executable name or absolute path
 * @param scheme the proving scheme passed as {@code --scheme}, for example {@code ultra_honk}
 * @param timeout the maximum time a single verification may take
 * @param extraArguments additional arguments appended to {@code bb verify}
 * @param crsPath the directory holding Barretenberg's common reference string, passed as
 *     {@code -c}; {@code null} lets {@code bb} use {@code ~/.bb-crs} and download missing files
 *     from the internet
 * @param maxConcurrentVerifications the maximum number of {@code bb} processes running at once
 * @param queueTimeout how long a verification waits for a free slot before being rejected
 */
public record BbCliOptions(String executable, String scheme, Duration timeout, List<String> extraArguments,
        Path crsPath, int maxConcurrentVerifications, Duration queueTimeout) {

    public static final String DEFAULT_EXECUTABLE = "bb";
    public static final String DEFAULT_SCHEME = "ultra_honk";
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);
    public static final Duration DEFAULT_QUEUE_TIMEOUT = Duration.ofSeconds(5);

    public BbCliOptions {
        Objects.requireNonNull(executable, "executable must not be null");
        Objects.requireNonNull(scheme, "scheme must not be null");
        Objects.requireNonNull(timeout, "timeout must not be null");
        Objects.requireNonNull(queueTimeout, "queueTimeout must not be null");
        if (executable.isBlank()) {
            throw new IllegalArgumentException("executable must not be blank");
        }
        if (scheme.isBlank()) {
            throw new IllegalArgumentException("scheme must not be blank");
        }
        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("timeout must be positive");
        }
        if (queueTimeout.isNegative()) {
            throw new IllegalArgumentException("queueTimeout must not be negative");
        }
        if (maxConcurrentVerifications <= 0) {
            throw new IllegalArgumentException("maxConcurrentVerifications must be positive");
        }
        extraArguments = (extraArguments != null) ? List.copyOf(extraArguments) : List.of();
    }

    /**
     * Returns the default maximum number of concurrent verifications: the number of available
     * processors.
     *
     * @return the default concurrency limit
     */
    public static int defaultMaxConcurrentVerifications() {
        return Runtime.getRuntime().availableProcessors();
    }

    /**
     * Returns the default options: {@code bb} on the {@code PATH}, UltraHonk, 30 seconds per
     * verification, one concurrent verification per processor.
     *
     * @return the default options
     */
    public static BbCliOptions defaults() {
        return builder().build();
    }

    /**
     * Returns a builder initialized with the default options.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns a builder initialized with these options.
     *
     * @return a new builder
     */
    public Builder toBuilder() {
        return new Builder().executable(executable).scheme(scheme).timeout(timeout)
                .extraArguments(extraArguments).crsPath(crsPath)
                .maxConcurrentVerifications(maxConcurrentVerifications).queueTimeout(queueTimeout);
    }

    /**
     * Builder for {@link BbCliOptions}. Every setting starts at its default.
     */
    public static final class Builder {

        private String executable = DEFAULT_EXECUTABLE;
        private String scheme = DEFAULT_SCHEME;
        private Duration timeout = DEFAULT_TIMEOUT;
        private List<String> extraArguments = List.of();
        private Path crsPath;
        private int maxConcurrentVerifications = defaultMaxConcurrentVerifications();
        private Duration queueTimeout = DEFAULT_QUEUE_TIMEOUT;

        private Builder() {
        }

        public Builder executable(String executable) {
            this.executable = executable;
            return this;
        }

        public Builder scheme(String scheme) {
            this.scheme = scheme;
            return this;
        }

        public Builder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public Builder extraArguments(List<String> extraArguments) {
            this.extraArguments = extraArguments;
            return this;
        }

        public Builder crsPath(Path crsPath) {
            this.crsPath = crsPath;
            return this;
        }

        public Builder maxConcurrentVerifications(int maxConcurrentVerifications) {
            this.maxConcurrentVerifications = maxConcurrentVerifications;
            return this;
        }

        public Builder queueTimeout(Duration queueTimeout) {
            this.queueTimeout = queueTimeout;
            return this;
        }

        /**
         * Builds the options.
         *
         * @return the options
         * @throws IllegalArgumentException if a setting is invalid
         */
        public BbCliOptions build() {
            return new BbCliOptions(executable, scheme, timeout, extraArguments, crsPath,
                    maxConcurrentVerifications, queueTimeout);
        }
    }
}
