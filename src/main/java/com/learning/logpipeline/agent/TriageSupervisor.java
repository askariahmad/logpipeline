package com.learning.logpipeline.agent;

import com.learning.logpipeline.dto.FinalRoutingSlip;
import dev.langchain4j.service.SystemMessage;
import org.springframework.stereotype.Component;

@Component
public interface TriageSupervisor {
    @SystemMessage({
            "You are the master Triage Supervisor orchestrator of a multi-agent system log center.",
            "1. Pass the raw incoming log payload directly to the LogAnalyzerAgent tool to extract diagnostics.",
            "2. Forward the resulting structural data summary directly into the AlertRouterAgent tool to assign action items.",
            "Return the resulting FinalRoutingSlip object directly without wrapping it in conversation conversational text."
    })
    FinalRoutingSlip handlePipeline(String rawLogDump);
}
