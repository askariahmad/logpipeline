package com.learning.logpipeline.config;

import com.learning.logpipeline.agent.TriageSupervisor;
import com.learning.logpipeline.agent.LogAnalyzerAgent;
import com.learning.logpipeline.agent.AlertRouterAgent;
import com.learning.logpipeline.dto.DiagnosticReport;
import com.learning.logpipeline.dto.FinalRoutingSlip;
import com.learning.logpipeline.mock.MockLogClassifier;
import com.learning.logpipeline.repository.LogIncidentRepository;
import com.learning.logpipeline.tool.LogOrchestratorTool;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
// This file activates ONLY when the mock flag is explicitly set to true
@ConditionalOnProperty(name = "app.ai.mock.enabled", havingValue = "true")
public class MockLogPipelineConfig {

    @Bean
    public LogAnalyzerAgent logAnalyzerAgent() {
        log.warn("MOCK MODE: Creating MockLogAnalyzerAgent using MockLogClassifier");
        return rawLogDump -> MockLogClassifier.classify(rawLogDump);
    }

    @Bean
    public AlertRouterAgent alertRouterAgent() {
        log.warn("MOCK MODE: Creating MockAlertRouterAgent");
        return analysisSummary -> {
            if (analysisSummary.contains("Connection timeout error")) {
                return new FinalRoutingSlip("DB-Ops", "PagerDuty Triggered for DB Issue", "INC-MOCK-DB-1", "Database connection timeout detected", false);
            } else if (analysisSummary.contains("API key expired")) {
                return new FinalRoutingSlip("API-Team", "PagerDuty Triggered for API Issue", "INC-MOCK-API-1", "API key has expired", false);
            } else if (analysisSummary.contains("Invalid credentials")) {
                return new FinalRoutingSlip("Auth-Team", "PagerDuty Triggered for Auth Issue", "INC-MOCK-AUTH-1", "Invalid credentials detected", false);
            }
            return new FinalRoutingSlip("Unknown-Team", "PagerDuty Triggered for Unknown Issue", "INC-MOCK-UNKNOWN-1", "An unknown error has occurred", false);
        };
    }

    @Bean
    public TriageSupervisor triageSupervisor(
            LogAnalyzerAgent analyzer,
            AlertRouterAgent router,
            LogIncidentRepository repository) {

        log.warn("MOCK MODE: Creating MockTriageSupervisor with LogOrchestratorTool");
        log.info("[SYSTEM] --> BOOTSTRAPPING ISOLATED OFFLINE MOCK ORCHESTRATION PIPELINE");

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