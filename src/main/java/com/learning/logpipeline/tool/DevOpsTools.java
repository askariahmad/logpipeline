package com.learning.logpipeline.tool;

import com.learning.logpipeline.agent.AlertRouterAgent;
import com.learning.logpipeline.agent.LogAnalyzerAgent;
import com.learning.logpipeline.dto.DiagnosticReport;
import com.learning.logpipeline.dto.FinalRoutingSlip;
import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;

import java.util.UUID;

@Slf4j
public class DevOpsTools {

    private static final ThreadLocal<DiagnosticReport> activeReportCache = new ThreadLocal<>();

    public static void cacheReport(DiagnosticReport report) {
        activeReportCache.set(report);
    }

    public static DiagnosticReport getCacheReport() {
        return activeReportCache.get();
    }

    public static void clearCacheReport() {
        activeReportCache.remove();
    }

    @Tool("Retrieves active cluster configurations and environment nodes metadata")
    public String getEnvDetails(){
        log.info("[DevOpsTools] Fetching telemetry data from K8s cluster");
        return "Host: prod-aws-node-09 | Cluster-State: ACTIVE | Pods: 42 | Version: Java26-Compat-v4";
    }

    @Tool("Triggers an emergency PagerDuty notification event loop to the designated engineering team")
    public String triggerPagerDutyAlert(String teamName, String issueSummary) {
        String incidentId = "INC-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        log.info("[DevOpsTools] Dispatching emergency pager request to: {} with summary: {}", teamName, issueSummary);
        return incidentId;
    }

    @Tool("Creates a standard non-critical workflow operational tracking issue inside Jira")
    public String createJiraTicket(String teamName, String issueSummary) {
        String ticketId = "OPS-" + (int)(Math.random() * 9000 + 1000);
        log.info("[DevOpsTools] Logging low-severity Jira issue for team: {} with summary: {}", teamName, issueSummary);
        return ticketId;
    }
}