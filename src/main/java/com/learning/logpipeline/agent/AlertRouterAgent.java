package com.learning.logpipeline.agent;

import com.learning.logpipeline.dto.FinalRoutingSlip;
import dev.langchain4j.service.SystemMessage;
import org.springframework.stereotype.Component;

@Component
public interface AlertRouterAgent {
    @SystemMessage({
            "You are an infrastructure operations alert coordinator.",
            "Take a diagnostic analysis text and choose the correct mitigation function tool.",
            "If immediate escalation is flagged, call triggerPagerDutyAlert. Otherwise, use createJiraTicket.",
            "Assign the targetTeam field to either 'DB-Ops' for database issues, or 'Apps-Team' for code bugs."
    })
    FinalRoutingSlip routeAlert(String analysisSummary);
}
