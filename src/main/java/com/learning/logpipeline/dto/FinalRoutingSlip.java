package com.learning.logpipeline.dto;

public record FinalRoutingSlip(
        String targetTeam,
        String actionTaken,
        String ticketId,
        String summaryMarkdown,
        Boolean isDuplicate
) { }