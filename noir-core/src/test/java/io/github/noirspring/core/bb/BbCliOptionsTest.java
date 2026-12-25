package io.github.noirspring.core.bb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class BbCliOptionsTest {

    @Test
    void defaults() {
        BbCliOptions options = BbCliOptions.defaults();

        assertThat(options.executable()).isEqualTo("bb");
        assertThat(options.scheme()).isEqualTo("ultra_honk");
        assertThat(options.timeout()).isEqualTo(Duration.ofSeconds(30));
        assertThat(options.extraArguments()).isEmpty();
        assertThat(options.crsPath()).isNull();
        assertThat(options.maxConcurrentVerifications()).isEqualTo(Runtime.getRuntime().availableProcessors());
        assertThat(options.queueTimeout()).isEqualTo(Duration.ofSeconds(5));
    }

    @Test
    void toBuilderKeepsEverySetting() {
        BbCliOptions options = BbCliOptions.builder().executable("/opt/bb").scheme("ultra_honk")
                .timeout(Duration.ofSeconds(3)).extraArguments(List.of("-v")).crsPath(Path.of("/crs"))
                .maxConcurrentVerifications(2).queueTimeout(Duration.ofSeconds(1)).build();

        assertThat(options.toBuilder().build()).isEqualTo(options);
    }

    @Test
    void rejectsInvalidSettings() {
        assertThatIllegalArgumentException().isThrownBy(() -> BbCliOptions.builder().executable(" ").build());
        assertThatIllegalArgumentException().isThrownBy(() -> BbCliOptions.builder().timeout(Duration.ZERO).build());
        assertThatIllegalArgumentException()
                .isThrownBy(() -> BbCliOptions.builder().maxConcurrentVerifications(0).build());
        assertThatIllegalArgumentException()
                .isThrownBy(() -> BbCliOptions.builder().queueTimeout(Duration.ofSeconds(-1)).build());
    }
}
