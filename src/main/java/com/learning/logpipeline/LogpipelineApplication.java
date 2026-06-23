package com.learning.logpipeline;

import com.learning.logpipeline.agent.TriageSupervisor;
import com.learning.logpipeline.dto.FinalRoutingSlip;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class LogpipelineApplication {

    public static void main(String[] args) {
        SpringApplication.run(LogpipelineApplication.class, args);
    }

    @Bean
    public CommandLineRunner commandLineRunner(TriageSupervisor triageSupervisor) {
        return args -> {
            System.out.println("\n=== Spring Boot 4 AI Multi-Agent Environment Online ===");

            // Simulating a critical out-of-memory database pool event trace string
            String sampleCriticalLog = "2026-06-23 15:10:44.112 FATAL [HikariPool-1] " +
                    "com.zaxxer.hikari.pool.PoolBase - Connection timeout error. " +
                    "database.prod.internal:5432 refused connectivity state parameters.";

            System.out.println("Processing System Log Stream event...");
            FinalRoutingSlip slip = triageSupervisor.handlePipeline(sampleCriticalLog);

            System.out.println("\n=== PIPELINE WORKFLOW OUTPUT RECIEVED ===");
            System.out.println("Responsible Team:   " + slip.targetTeam());
            System.out.println("Operational Action: " + slip.actionTaken());
            System.out.println("Tracking reference: " + slip.ticketId());
            System.out.println("Executive Summary:  " + slip.summaryMarkdown());
            System.out.println("=========================================\n");
        };
    }

}
