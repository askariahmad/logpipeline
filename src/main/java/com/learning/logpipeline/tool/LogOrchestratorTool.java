package com.learning.logpipeline.tool;

import com.learning.logpipeline.agent.AlertRouterAgent;
import com.learning.logpipeline.agent.LogAnalyzerAgent;
import com.learning.logpipeline.domain.LogIncident;
import com.learning.logpipeline.dto.DiagnosticReport;
import com.learning.logpipeline.dto.FinalRoutingSlip;
import com.learning.logpipeline.repository.LogIncidentRepository;
import dev.langchain4j.agent.tool.Tool;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.util.Optional;

@Slf4j
@Builder
public class LogOrchestratorTool {

    private final LogAnalyzerAgent logAnalyzerAgent;
    private final AlertRouterAgent alertRouterAgent;
    private final LogIncidentRepository incidentRepository;

    private final ThreadLocal<DiagnosticReport> threadReport = new ThreadLocal<>();
    private final  ThreadLocal<String> threadRawLog = new ThreadLocal<>();

    public LogOrchestratorTool(LogAnalyzerAgent analyzer, AlertRouterAgent router, LogIncidentRepository incidentRepository) {
        this.logAnalyzerAgent = analyzer;
        this.alertRouterAgent = router;
        this.incidentRepository = incidentRepository;
    }

    @Tool("Analyzes raw logs to isolate failing code locations and component root causes")
    public DiagnosticReport analyzeLog(String rawLogDump) {
        log.info("[Orchestrator] Step 1: Analyzing raw log dump");
        threadRawLog.set(rawLogDump);
        DiagnosticReport report = logAnalyzerAgent.analyzeLog(rawLogDump);
        log.debug("[Orchestrator] Diagnostic report: {}", report);
        threadReport.set(report);
        return report;
    }

    @Tool("Evaluates diagnostic details to route tickets, automatically suppressing duplicates if an open tracking issue already exists")
    public FinalRoutingSlip route(String summaryMarkdown) {
        log.info("[Orchestrator] Step 2: Evaluating and routing diagnostic report");
        DiagnosticReport report = threadReport.get();
        String rawLog = threadRawLog.get();

        if (report == null) {
            log.warn("[Orchestrator] No diagnostic report found, routing based on summary markdown only");
            return alertRouterAgent.routeAlert(summaryMarkdown);
        }

        try{
            String fingerPrint = report.component() + " : " + report.rootCause();
            log.debug("[Orchestrator] Calculated fingerprint: {}", fingerPrint);
            Optional<LogIncident> activeTickets = incidentRepository.findByStructuralFingerprintAndTicketStatus(fingerPrint, "OPEN");
            if (activeTickets.isPresent()) {
                LogIncident existingIncident = activeTickets.get();
                existingIncident.setOccurrenceCount(existingIncident.getOccurrenceCount() + 1);
                existingIncident.setTimestamp(Instant.now());
                incidentRepository.save(existingIncident);

                log.info("[Orchestrator] Found open ticket {}. Incrementing occurrence count and bypassing routing.", existingIncident.getRoutingSlip().ticketId());
                return existingIncident.getRoutingSlip();
            }

            log.info("[Orchestrator] No open tickets found. Routing for new incident creation.");
            FinalRoutingSlip newSlip  = alertRouterAgent.routeAlert(summaryMarkdown);
            log.debug("[Orchestrator] New routing slip: {}", newSlip);

            LogIncident logIncident = LogIncident.builder()
                    .structuralFingerprint(fingerPrint)
                    .rawLogDump(rawLog)
                    .diagnostics(report)
                    .routingSlip(newSlip)
                    .build();
            incidentRepository.save(logIncident);
            log.info("[Orchestrator] New incident saved with fingerprint: {}", fingerPrint);
            return newSlip;
        }finally {
            threadReport.remove();
            threadRawLog.remove();
        }
    }
}