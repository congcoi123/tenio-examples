package com.tenio.examples.example15;

import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Runs the HTTP API and the TenIO TCP listener in one Spring Boot application. */
@SpringBootApplication
public class LeaderboardApplication {

    /**
     * Starts the application.
     *
     * @param args Spring Boot command-line properties
     */
    public static void main(String[] args) {
        var application = new SpringApplication(LeaderboardApplication.class);
        application.setDefaultProperties(Map.of("spring.config.name", "example15"));
        application.run(args);
    }
}
