package com.learning.logpipeline.config;

import com.learning.logpipeline.agent.AlertRouterAgent;
import com.learning.logpipeline.agent.LogAnalyzerAgent;
import com.learning.logpipeline.agent.TriageSupervisor;
import com.learning.logpipeline.tool.DevOpsTools;
import com.learning.logpipeline.tool.OrchestrationTools;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LogPipelineConfig {

    @Bean
    public ChatModel chatModel(@Value("${app.ai.gemini.api-key}") String apiKey,
                               @Value("${app.ai.gemini.model-name}") String modelName,
                               @Value("${app.ai.gemini.temperature}") Double temperature) {
        return GoogleAiGeminiChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .temperature(temperature)
                .build();
    }

    @Bean
    public LogAnalyzerAgent logAnalyzerAgent(ChatModel chatModel){
        return AiServices.builder(LogAnalyzerAgent.class)
                .chatModel(chatModel)
                .tools(new DevOpsTools())
                .build();
    }

    @Bean
    public AlertRouterAgent alertRouterAgent(ChatModel chatModel){
        return AiServices.builder(AlertRouterAgent.class)
                .chatModel(chatModel)
                .tools(new DevOpsTools())
                .build();
    }

    @Bean
    public TriageSupervisor triageSupervisor(ChatModel chatModel, LogAnalyzerAgent logAnalyzerAgent, AlertRouterAgent alertRouterAgent)
    {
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
//        if(apiKey == null || apiKey.isEmpty() || apiKey.isBlank() || modelName == null){
//            throw new IllegalStateException("CRITICAL CONFIGURATION ERROR: The 'GEMINI_API_KEY' variable is completely missing.");
//        }
//
//        // Initialize the raw stable model client instance
//        ChatModel model = GoogleAiGeminiChatModel.builder()
//                .apiKey(apiKey)
//                .modelName(modelName)
//                .temperature(temperature)
//                .build();
//
//        // Instantiate sub-agents with infrastructure tool boundaries
//        LogAnalyzerAgent analyzer = AiServices.builder(LogAnalyzerAgent.class)
//                .chatModel(model)
//                .tools(new DevOpsTools())
//                .build();
//
//        AlertRouterAgent routerAgent = AiServices.builder(AlertRouterAgent.class)
//                .chatModel(model)
//                .tools(new DevOpsTools())
//                .build();
//
//        OrchestrationTools orchestrationTools = new OrchestrationTools(analyzer, routerAgent);
//
//        //Assemble the supervisor
//        return AiServices.builder(TriageSupervisor.class)
//                .chatModel(model)
//                .chatMemory(MessageWindowChatMemory.withMaxMessages(10))
//                .tools(orchestrationTools)
//                .build();
    }
}
