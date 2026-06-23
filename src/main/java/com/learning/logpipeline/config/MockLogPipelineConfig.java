package com.learning.logpipeline.config;

import com.learning.logpipeline.agent.TriageSupervisor;
import com.learning.logpipeline.agent.LogAnalyzerAgent;
import com.learning.logpipeline.agent.AlertRouterAgent;
import com.learning.logpipeline.dto.DiagnosticReport;
import com.learning.logpipeline.dto.FinalRoutingSlip;
import com.learning.logpipeline.repository.LogIncidentRepository;
import com.learning.logpipeline.tool.LogOrchestratorTool;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration
// This file activates ONLY when the mock flag is explicitly set to true
@ConditionalOnProperty(name = "app.ai.mock.enabled", havingValue = "true")
public class MockLogPipelineConfig {

    @Bean
    public LogAnalyzerAgent logAnalyzerAgent() {
        return rawLogDump -> new DiagnosticReport(
                "Connection timeout error",
                "prod-aws-node-09",
                "com.zaxxer.hikari.pool.PoolBase",
                true
        );
    }

    @Bean
    public AlertRouterAgent alertRouterAgent() {
        return analysisSummary -> new FinalRoutingSlip(
                "DB-Ops",
                "PagerDuty Triggered via Mock Configuration",
                "INC-MOCK-2026",
                "Mocked structural execution report pipeline verification"
        );
    }

    @Bean
    public TriageSupervisor triageSupervisor(
            LogAnalyzerAgent analyzer,
            AlertRouterAgent router,
            LogIncidentRepository repository) {

        System.out.println("\n[SYSTEM] --> BOOTSTRAPPING ISOLATED OFFLINE MOCK ORCHESTRATION PIPELINE");

        // We build our same clean LogOrchestrator bean using our local mocks
        LogOrchestratorTool orchestrator = LogOrchestratorTool.builder()
                .logAnalyzerAgent(analyzer)
                .alertRouterAgent(router)
                .incidentRepository(repository)
                .build();

        // Standard programmatic stub matching the supervisor's workflow expectation
        return rawLogDump -> {
            DiagnosticReport report = orchestrator.analyzeLog(rawLogDump);

            String mockSummaryContext = String.format(
                    "Root Cause: %s, Environment: %s, Component: %s",
                    report.rootCause(), report.environment(), report.component()
            );

            return orchestrator.route(mockSummaryContext);
        };
    }
}