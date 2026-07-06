package com.enterprise.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Primary Bootstrap Configuration Entry Point for the Enterprise Excel Automation Platform Engine (ADR-001).
 * Activates high-availability asynchronous execution loops, backoff retry engines, and cron schedulers.
 */
@SpringBootApplication
@EnableScheduling
@EnableAsync
@EnableRetry
public class ExcelAutomationEngineApplication {

    /**
     * Microservice runtime engine initialization hook.
     *
     * @param args Command line arguments passed during container startup.
     */
    public static void main(String[] args) {
        SpringApplication.run(ExcelAutomationEngineApplication.class, args);
    }
}