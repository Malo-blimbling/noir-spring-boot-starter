package io.github.noirspring.samples.age;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class AgeVerificationApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgeVerificationApplication.class, args);
    }

    /**
     * Clock the current year is read from. UTC, so the result does not depend on the server's
     * time zone.
     *
     * @return the UTC system clock
     */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
