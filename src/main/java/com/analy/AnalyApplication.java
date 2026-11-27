package com.analy;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

@SpringBootApplication
public class AnalyApplication {

    public static void main(String[] args) {
        SpringApplication.run(AnalyApplication.class, args);
    }

    // Starts the existing console menu once Spring has booted.
    // Disabled under the "test" profile so tests don't block waiting for keyboard input,
    // and under the "web" profile, where the browser UI is used instead.
    @Bean
    @Profile("!test & !web")
    CommandLineRunner consoleMenu() {
        return args -> App.main(args);
    }
}
