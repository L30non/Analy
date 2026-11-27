package com.analy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;

@SpringBootApplication
public class AnalyApplication {

    private final Environment env;

    public AnalyApplication(Environment env) {
        this.env = env;
    }

    public static void main(String[] args) {
        SpringApplication.run(AnalyApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    void printUrl() {
        String port = env.getProperty("local.server.port", env.getProperty("server.port", "8080"));
        System.out.println("Analy is running at http://localhost:" + port + "  (Ctrl+C to stop)");
    }
}
