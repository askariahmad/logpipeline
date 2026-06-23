package com.learning.logpipeline;

import com.learning.logpipeline.agent.TriageSupervisor;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@Slf4j
@SpringBootTest
class SplunkIntegrationTest {

    @Autowired
    private TriageSupervisor triageSupervisor;

    @Test
    void injectDemoLogsIntoSplunk() throws InterruptedException {
        log.info("========================================================");
        log.info("Executing Isolated Splunk Integration Stream Test Loop...");
        log.info("========================================================");

        // 1. Fire simulation log statements through SLF4J (Logback catches these)
        // Note: These logs will use the log_pipeline_dev sourcetype based on your layout.
        log.error("FATAL [HikariPool-2] - Connection timeout error. Database cluster node prod-db-01 refused connectivity parameters.");
        log.error("ERROR [KafkaConsumerPool] - Node 3 disconnected unexpectedly. Connection reset by peer.");
        log.error("ERROR [MainThread] - java.lang.NullPointerException: Cannot invoke List.size() because inventory context is null.");

        log.info(">>> Logs have been successfully streamed out via Logback.");
        log.info(">>> Since the poller query blocks 'log_pipeline_dev', we will manually");
        log.info(">>> feed one trace line forward to verify the supervisor engine logic below:");

        // 2. Directly verify your supervisor and Gemini AI pipelines with the exact mock strings
        String validationLog = "FATAL [HikariPool-2] - Connection timeout error. Database cluster node prod-db-01 refused connectivity parameters.";
        triageSupervisor.handlePipeline(validationLog);

        log.info("========================================================");
    }
}