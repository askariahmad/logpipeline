package com.learning.logpipeline.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learning.logpipeline.repository.LogIncidentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.test.context.TestComponent;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@TestComponent
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.ai.mock.enabled", havingValue = "true")
public class LogSeedingService {

    private final LogIncidentRepository logIncidentRepository;
    private static final List<Map<String, Object>> scenarios;

    static {
        try (InputStream inputStream = LogSeedingService.class.getClassLoader().getResourceAsStream("mock-scenarios.json")) {
            scenarios = new ObjectMapper().readValue(inputStream, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Failed to load mock scenarios for seeding", e);
        }
    }

    public boolean seedAndVerify() throws InterruptedException {
        log.warn("LOG SEEDING ENABLED: Starting to generate test logs for all scenarios.");

        scenarios.stream()
                .map(scenario -> (String) scenario.get("keyword"))
                .filter(keyword -> !"default".equals(keyword))
                .forEach(keyword -> {
                    log.error("E2E TEST SCENARIO: A critical error occurred related to {}. Full details...", keyword);
                });

        log.warn("LOG SEEDING: All test logs have been generated. Waiting for pipeline processing...");

        // Wait for the SplunkPollingService to run and process the logs
        TimeUnit.SECONDS.sleep(45);

        log.warn("LOG SEEDING: Starting verification phase.");
        int successCount = 0;
        int failCount = 0;

        for (Map<String, Object> scenario : scenarios) {
            String keyword = (String) scenario.get("keyword");
            if ("default".equals(keyword)) continue;

            Map<String, Object> reportMap = (Map<String, Object>) scenario.get("report");
            String component = (String) reportMap.get("component");
            String rootCause = (String) reportMap.get("rootCause");
            String fingerprint = component + " : " + rootCause;

            if (logIncidentRepository.findByStructuralFingerprintAndTicketStatus(fingerprint, "NEW").isPresent()) {
                log.info("VERIFICATION SUCCESS: Incident found for scenario '{}'", keyword);
                successCount++;
            } else {
                log.error("VERIFICATION FAILED: Incident NOT found for scenario '{}' with fingerprint '{}'", keyword, fingerprint);
                failCount++;
            }
        }

        log.warn("LOG SEEDING VERIFICATION COMPLETE: {} successful, {} failed.", successCount, failCount);
        return failCount == 0;
    }
}