package com.learning.logpipeline;

import com.learning.logpipeline.service.LogSeedingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("dev")
@Import(LogSeedingService.class)
@DisplayName("End-to-End Pipeline Verification Test")
public class EndToEndPipelineTest {

    @Autowired
    private LogSeedingService logSeedingService;

    @Test
    @DisplayName("Should seed logs and verify incident creation for all scenarios")
    void shouldSeedLogsAndVerifyIncidentCreation() throws InterruptedException {
        // Act
        boolean wasSuccessful = logSeedingService.seedAndVerify();

        // Assert
        assertThat(wasSuccessful).isTrue();
    }
}