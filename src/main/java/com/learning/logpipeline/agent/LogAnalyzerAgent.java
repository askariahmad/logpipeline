package com.learning.logpipeline.agent;

import com.learning.logpipeline.dto.DiagnosticReport;
import dev.langchain4j.service.SystemMessage;
import org.springframework.stereotype.Component;

@Component
public interface LogAnalyzerAgent {
    @SystemMessage({
            "You are an isolated system diagnostic specialist.",
            "Analyze raw stack trace strings, look up live parameters using your tools, and diagnose the root cause.",
            "Set 'requiresImmediateEscalation' to true if the error indicates a fatal crash or backend timeout."
    })
    DiagnosticReport analyzeLog(String rawLogDump);
}
