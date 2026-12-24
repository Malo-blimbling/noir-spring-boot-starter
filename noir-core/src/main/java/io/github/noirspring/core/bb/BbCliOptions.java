package io.github.noirspring.core.bb;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Options for invoking the Barretenberg {@code bb} command-line tool.
 *
 * @param executable the {@code bb} executable name or absolute path
 * @param scheme the proving scheme passed as {@code --scheme}, for example {@code ultra_honk}
 * @param timeout the maximum time a single verification may take
 * @param extraArguments additional arguments appended to {@code bb verify}
 */
public record BbCliOptions(String executable, String scheme, Duration timeout, List<String> extraArguments) {

    public static final String DEFAULT_EXECUTABLE = "bb";
    public static final String DEFAULT_SCHEME = "ultra_honk";
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    public BbCliOptions {
        Objects.requireNonNull(executable, "executable must not be null");
        Objects.requireNonNull(scheme, "scheme must not be null");
        Objects.requireNonNull(timeout, "timeout must not be null");
        if (executable.isBlank()) {
            throw new IllegalArgumentException("executable must not be blank");
        }
        if (scheme.isBlank()) {
            throw new IllegalArgumentException("scheme must not be blank");
        }
        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("timeout must be positive");
        }
        extraArguments = (extraArguments != null) ? List.copyOf(extraArguments) : List.of();
    }

    /**
     * Returns the default options: {@code bb} on the {@code PATH}, UltraHonk, 30 seconds.
     *
     * @return the default options
     */
    public static BbCliOptions defaults() {
        return new BbCliOptions(DEFAULT_EXECUTABLE, DEFAULT_SCHEME, DEFAULT_TIMEOUT, List.of());
    }
}
