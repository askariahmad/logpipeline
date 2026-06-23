package com.learning.logpipeline.tool;

import com.learning.logpipeline.agent.AlertRouterAgent;
import com.learning.logpipeline.agent.LogAnalyzerAgent;
import com.learning.logpipeline.dto.DiagnosticReport;
import com.learning.logpipeline.dto.FinalRoutingSlip;
import dev.langchain4j.agent.tool.Tool;

public class OrchestrationTools {

    private final LogAnalyzerAgent analyzer;
    private final AlertRouterAgent router;

    public OrchestrationTools(LogAnalyzerAgent analyzer, AlertRouterAgent router) {
        this.analyzer = analyzer;
        this.router = router;
    }

    @Tool("Delegates a raw log stack trace string to the specialist LogAnalyzerAgent to extract diagnostics")
    public DiagnosticReport analyzeLog(String rawLogDump) {
        System.out.println("[ORCHESTRATOR] -> Invoking LogAnalyzerAgent...");
        return analyzer.analyzeLog(rawLogDump);
    }

    @Tool("Forwards a diagnostic analysis summary string to the AlertRouterAgent to choose mitigation tools and assign tickets")
    public FinalRoutingSlip routeAlert(String analysisSummary) {
        System.out.println("[ORCHESTRATOR] -> Invoking AlertRouterAgent...");
        return router.routeAlert(analysisSummary);
    }
}