package com.learning.logpipeline.config;

import com.learning.logpipeline.agent.AlertRouterAgent;
import com.learning.logpipeline.agent.LogAnalyzerAgent;
import com.learning.logpipeline.agent.TriageSupervisor;
import com.learning.logpipeline.repository.LogIncidentRepository;
import com.learning.logpipeline.tool.DevOpsTools;
import com.learning.logpipeline.tool.LogOrchestratorTool;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
// This entire live configuration file only loads if mock mode is turned off
@ConditionalOnProperty(name = "app.ai.mock.enabled", havingValue = "false", matchIfMissing = true)
public class LogPipelineConfig {

    @Bean
    public ChatModel chatModel(@Value("${app.ai.gemini.api-key}") String apiKey,
                               @Value("${app.ai.gemini.model-name}") String modelName,
                               @Value("${app.ai.gemini.temperature}") Double temperature) {
        log.info("Initializing Google Gemini ChatModel with model: {}", modelName);
        return GoogleAiGeminiChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .temperature(temperature)
                .build();
    }

    @Bean
    public LogAnalyzerAgent logAnalyzerAgent(ChatModel chatModel){
        log.info("Creating LogAnalyzerAgent with DevOpsTools");
        return AiServices.builder(LogAnalyzerAgent.class)
                .chatModel(chatModel)
                .tools(new DevOpsTools())
                .build();
    }

    @Bean
    public AlertRouterAgent alertRouterAgent(ChatModel chatModel){
        log.info("Creating AlertRouterAgent with DevOpsTools");
        return AiServices.builder(AlertRouterAgent.class)
                .chatModel(chatModel)
                .tools(new DevOpsTools())
                .build();
    }

    @Bean
    public TriageSupervisor triageSupervisor(ChatModel chatModel, LogAnalyzerAgent logAnalyzerAgent, AlertRouterAgent alertRouterAgent, LogIncidentRepository logIncidentRepository)
    {
        log.info("Creating TriageSupervisor with LogOrchestratorTool");
        LogOrchestratorTool logOrchestratorTool = LogOrchestratorTool.builder()
                .logAnalyzerAgent(logAnalyzerAgent)
                .alertRouterAgent(alertRouterAgent)
                .incidentRepository(logIncidentRepository)
                .build();

        log.info("Wiring TriageSupervisor with inter-agent orchestration tools");
        return AiServices.builder(TriageSupervisor.class)
                .chatMemory(MessageWindowChatMemory.withMaxMessages(10))
                .chatModel(chatModel)
                .tools(new Object(){
                    @Tool("Delegates a raw log to the LogAnalyzerAgent for structured diagnostics")
                    public com.learning.logpipeline.dto.DiagnosticReport analyze(String log) {
                        return logAnalyzerAgent.analyzeLog(log);
                    }

                    @Tool("Forwards diagnostic reports to the AlertRouterAgent to handle ticketing")
                    public com.learning.logpipeline.dto.FinalRoutingSlip route(String summary) {
                        return alertRouterAgent.routeAlert(summary);
                    }
                })
                .build();
    }
}