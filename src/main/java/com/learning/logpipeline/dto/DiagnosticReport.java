package com.learning.logpipeline.dto;

public record DiagnosticReport(
        String rootCause,
        String environment,
        String component,
        boolean requiresImmediateEscalation
) { }
