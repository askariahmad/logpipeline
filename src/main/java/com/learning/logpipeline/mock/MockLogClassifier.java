package com.learning.logpipeline.mock;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learning.logpipeline.dto.DiagnosticReport;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

public class MockLogClassifier {

    private static final List<Map<String, Object>> scenarios;

    static {
        try (InputStream inputStream = MockLogClassifier.class.getClassLoader().getResourceAsStream("mock-scenarios.json")) {
            scenarios = new ObjectMapper().readValue(inputStream, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Failed to load mock scenarios", e);
        }
    }

    public static DiagnosticReport classify(String rawLogDump) {
        for (Map<String, Object> scenario : scenarios) {
            String keyword = (String) scenario.get("keyword");
            if (rawLogDump.contains(keyword)) {
                Map<String, Object> reportMap = (Map<String, Object>) scenario.get("report");
                return new DiagnosticReport(
                        (String) reportMap.get("rootCause"),
                        (String) reportMap.get("environment"),
                        (String) reportMap.get("component"),
                        (boolean) reportMap.getOrDefault("requiresImmediateEscalation", false)
                );
            }
        }
        return new DiagnosticReport("Unknown error", "prod-aws-node-06", "com.learning.logpipeline.service.UnknownService", true);
    }
}