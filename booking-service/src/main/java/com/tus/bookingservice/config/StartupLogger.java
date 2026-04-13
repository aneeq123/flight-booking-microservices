package com.tus.bookingservice.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StartupLogger {

    private static final Logger logger = LoggerFactory.getLogger(StartupLogger.class);

    @Value("${app.environment:UNKNOWN}")
    private String environment;

    @Value("${server.port}")
    private String serverPort;

    @Bean
    CommandLineRunner logEnvironmentAtStartup() {
        return args -> logger.info("Booking Service started with environment={} on port={}", environment, serverPort);
    }
}