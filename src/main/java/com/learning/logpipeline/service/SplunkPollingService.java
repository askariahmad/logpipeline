package com.learning.logpipeline.service;

import com.learning.logpipeline.agent.TriageSupervisor;
import com.learning.logpipeline.dto.FinalRoutingSlip;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;

import javax.net.ssl.*;
import java.security.cert.CertificateException;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@EnableScheduling
public class SplunkPollingService {

    private final TriageSupervisor supervisor;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OkHttpClient httpClient;

    @Value("${splunk.host}") private String host;
    @Value("${splunk.port}") private int port;
    @Value("${splunk.search.token}") private String searchToken;
    @Value("${splunk.hec.sourcetype}") private String sourcetype;
    @Value("${app.ai.mock.enabled}") private boolean isMockEnabled;

    /**
     * Constructor injection: Connects the global Triage Hub Supervisor
     * and sets up the relaxed SSL network client.
     */
    public SplunkPollingService(TriageSupervisor supervisor) {
        this.supervisor = supervisor;
        this.httpClient = createUnsafeOkHttpClient();
    }

    /**
     * Wakes up every 30 seconds to fetch anomalies using raw Token REST mapping endpoints,
     * completely bypassing the brittle Splunk SDK version checks.
     */
    @Scheduled(fixedRate = 30000)
    public void pollAndTriageSplunkErrors() {
        log.info("POLLER_STATUS: Background execution cycle triggered via direct REST Token Authentication.");

        try {
            // 1. Build the clean Base REST URL (Without query parameters in the URL line)
            HttpUrl url = new HttpUrl.Builder()
                    .scheme("https") // Splunk Management endpoint 8089 is SSL secured by default
                    .host(host)
                    .port(port)
                    .addPathSegments("services/search/jobs/export")
                    .build();

            // 2. Define your production-safe Search Query criteria
            String searchQuery;
            if(isMockEnabled) {
                searchQuery = "search index=main \"ERROR\" OR \"FATAL\" earliest=-30s";
            }else{
                searchQuery = "search index=main NOT sourcetype=" + sourcetype + " \"ERROR\" OR \"FATAL\" earliest=-30s";
            }
            // 3. Encode the search payload as a Form Body (Bypasses HTTP 400 Bad Request constraints)
            RequestBody formBody = new FormBody.Builder()
                    .add("search", searchQuery)
                    .add("output_mode", "json")
                    .build();

            // 4. Assemble the final execution request frame with Bearer Token Headers
            Request request = new Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer " + searchToken)
                    .post(formBody)
                    .build();

            // 5. Dispatch the transaction over our custom permissive secure pipe
            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    log.error("SPLUNK_REST_ERROR: Server returned unexpected status code: {}", response.code());
                    return;
                }

                String responseBody = response.body() != null ? response.body().string() : "";
                if (responseBody.isBlank()) return;

                // 6. Splunk returns individual rows as newline-separated JSON values. Parse them sequentially.
                String[] jsonLines = responseBody.split("\n");
                int matchCount = 0;

                for (String line : jsonLines) {
                    if (line.trim().isEmpty()) continue;

                    JsonNode rootNode = objectMapper.readTree(line);
                    if (rootNode.has("result") && rootNode.get("result").has("_raw")) {
                        String extractedRawLog = rootNode.get("result").get("_raw").asText();
                        matchCount++;

                        log.info("PROCESSING_TRACE: Ingested live anomaly from Splunk. Routing to Supervisor...");

                        // 7. DATA PIPELINE INTEGRATION Handoff point
                        FinalRoutingSlip slip = supervisor.handlePipeline(extractedRawLog);

                        log.info("TRIAGE_COMPLETED: Ticket: {} | Routed To: {} | Duplicate: {}",
                                slip.ticketId(), slip.targetTeam(), slip.isDuplicate());
                    }
                }

                if (matchCount > 0) {
                    log.info("SPLUNK_INGEST: Successfully extracted and routed {} log signatures down the pipeline.", matchCount);
                }
            }

        } catch (Exception e) {
            log.error("SPLUNK_POLLER_ERROR: REST data pipeline processing failure: {}", e.getMessage());
        }
    }

    /**
     * Configures a custom, permissive OkHttpClient instance that intentionally ignores
     * certificate paths to trust local self-signed Docker Splunk profiles gracefully.
     */
    private OkHttpClient createUnsafeOkHttpClient() {
        try {
            // Build a trust manager that bypasses standard chain checks
            final TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        @Override public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {}
                        @Override public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {}
                        @Override public java.security.cert.X509Certificate[] getAcceptedIssuers() { return new java.security.cert.X509Certificate[]{}; }
                    }
            };

            // Install the relaxed trust manager into the SSL engine matrix
            final SSLContext sslContext = SSLContext.getInstance("SSL");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());

            return new OkHttpClient.Builder()
                    .sslSocketFactory(sslContext.getSocketFactory(), (X509TrustManager) trustAllCerts[0])
                    .hostnameVerifier((hostname, session) -> true) // Suppresses local container host mismatch alerts
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("CRITICAL: Failed configuring permissive SSL client context for the Splunk pipeline", e);
        }
    }
}