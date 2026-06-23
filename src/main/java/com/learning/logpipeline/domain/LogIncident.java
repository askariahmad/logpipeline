package com.learning.logpipeline.domain;

import com.learning.logpipeline.dto.DiagnosticReport;
import com.learning.logpipeline.dto.FinalRoutingSlip;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document
public class LogIncident {
    @Id
    private String id;
    private String structuralFingerprint;

    @Builder.Default
    private Instant timestamp = Instant.now();

    private String rawLogDump;
    private DiagnosticReport diagnostics;
    private FinalRoutingSlip routingSlip;

    @Builder.Default
    private String ticketStatus = "OPEN";

    @Builder.Default
    private int occurrenceCount = 1;

}
