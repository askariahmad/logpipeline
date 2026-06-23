# LogPipeline: AI-Powered Multi-Agent Log Analysis System

## Overview

**LogPipeline** is a Spring Boot 4 application that implements a sophisticated multi-agent AI system for automated log analysis, diagnostics, and incident routing. It demonstrates LangChain4j integration with Google Gemini AI to create intelligent orchestrated agents that process critical system logs and automatically route alerts to appropriate teams.

## System Architecture

The system implements a **three-tier orchestrated agent model** powered by LangChain4j:

```
Raw Log Input
    ↓
[TriageSupervisor Agent] ← Master Orchestrator
    ↓
[LogAnalyzerAgent] ← Diagnostic Specialist
    ↓
[AlertRouterAgent] ← Operations Coordinator
    ↓
Output: FinalRoutingSlip (Ticket + Team Assignment)
```

## Key Components

### 1. **Agents** (`com.learning.logpipeline.agent`)

#### `TriageSupervisor` (Master Orchestrator)
- **Role**: Orchestrates the entire pipeline workflow
- **Responsibility**: Receives raw logs, coordinates with sub-agents, returns final routing slip
- **Tools Available**: 
  - `analyze()` - Delegates to LogAnalyzerAgent
  - `route()` - Forwards to AlertRouterAgent
- **Type**: LangChain4j AI Service (Interface-based)

#### `LogAnalyzerAgent` (Diagnostic Specialist)
- **Role**: Analyzes system logs and extracts diagnostic information
- **Responsibility**: Identifies root cause, environment details, affected components, and escalation requirements
- **Output**: `DiagnosticReport` object
- **Tools Available**: DevOpsTools (cluster metadata, API access)
- **Type**: LangChain4j AI Service (Interface-based)

#### `AlertRouterAgent` (Operations Coordinator)
- **Role**: Routes incidents to appropriate operational teams
- **Responsibility**: Chooses mitigation actions and creates tickets
- **Decision Logic**:
  - If `requiresImmediateEscalation` → Triggers PagerDuty alert
  - Otherwise → Creates Jira ticket
- **Team Assignment**:
  - `DB-Ops` for database issues
  - `Apps-Team` for code bugs
- **Output**: `FinalRoutingSlip` object
- **Type**: LangChain4j AI Service (Interface-based)

### 2. **Data Transfer Objects (DTOs)** (`com.learning.logpipeline.dto`)

#### `DiagnosticReport` (Record)
```java
public record DiagnosticReport(
    String rootCause,           // Root cause analysis
    String environment,         // Affected environment (prod, staging, etc.)
    String component,           // Affected system component
    boolean requiresImmediateEscalation  // Severity flag
)
```

#### `FinalRoutingSlip` (Record)
```java
public record FinalRoutingSlip(
    String targetTeam,          // Assigned team (DB-Ops or Apps-Team)
    String actionTaken,         // Action description
    String ticketId,            // Ticket ID (INC-* or OPS-*)
    String summaryMarkdown      // Executive summary in markdown format
)
```

### 3. **Tools** (`com.learning.logpipeline.tool`)

#### `DevOpsTools`
Native tool implementations available to all agents:
- `getEnvDetails()` - Retrieves cluster configurations and environment metadata from Kubernetes
- `triggerPagerDutyAlert(teamName, issueSummary)` - Sends emergency notifications (generates INC-* incident ID)
- `createJiraTicket(teamName, issueSummary)` - Creates standard operational tickets (generates OPS-* ticket ID)

#### `OrchestrationTools`
Wrapper tools for inter-agent communication (currently commented out, alternative architecture):
- `analyzeLog()` - Bridge to LogAnalyzerAgent
- `routeAlert()` - Bridge to AlertRouterAgent

### 4. **Configuration** (`com.learning.logpipeline.config`)

#### `LogPipelineConfig`
Spring configuration class that:
- Initializes Google Gemini ChatModel with API credentials
- Instantiates AI agents using AiServices builder pattern
- Wires tools and chat memory to each agent
- Configures TriageSupervisor with inter-agent orchestration tools

**Key Beans**:
- `ChatModel` - Google Gemini connection
- `LogAnalyzerAgent` - Diagnostic agent instance
- `AlertRouterAgent` - Routing agent instance
- `TriageSupervisor` - Master orchestrator instance

## Project Structure

```
logpipeline/
├── src/
│   ├── main/
│   │   ├── java/com/learning/logpipeline/
│   │   │   ├── LogpipelineApplication.java      # Spring Boot entry point
│   │   │   ├── agent/                            # AI agents
│   │   │   │   ├── TriageSupervisor.java
│   │   │   │   ├── LogAnalyzerAgent.java
│   │   │   │   └── AlertRouterAgent.java
│   │   │   ├── config/
│   │   │   │   └── LogPipelineConfig.java        # Spring beans configuration
│   │   │   ├── dto/                              # Data transfer objects
│   │   │   │   ├── DiagnosticReport.java
│   │   │   │   └── FinalRoutingSlip.java
│   │   │   └── tool/                             # Native tools
│   │   │       ├── DevOpsTools.java
│   │   │       └── OrchestrationTools.java
│   │   └── resources/
│   │       ├── application.properties             # Default profile config
│   │       ├── application-dev.properties         # Development config
│   │       └── application-prod.properties        # Production config
│   └── test/
│       └── java/com/learning/logpipeline/
│           └── LogpipelineApplicationTests.java   # Unit tests
├── pom.xml                                        # Maven build configuration
└── README.md                                      # This file
```

## Technology Stack

| Technology | Version | Purpose |
|-----------|---------|---------|
| **Spring Boot** | 4.1.0 | Web framework & dependency injection |
| **Java** | 26 | JDK version |
| **LangChain4j** | 1.16.3 | AI service orchestration |
| **Google Gemini AI** | Latest | LLM (Large Language Model) provider |
| **Byte Buddy** | 1.14.12 | Runtime code generation |
| **Project Lombok** | Latest | Boilerplate reduction |
| **Maven** | Latest | Build tool |

## Dependencies

Core dependencies (see `pom.xml`):
- `spring-boot-starter` - Spring core
- `spring-boot-starter-test` - Testing framework
- `langchain4j-core` - Core LangChain4j functionality
- `langchain4j` - Full LangChain4j library
- `langchain4j-google-ai-gemini` - Gemini AI integration
- `byte-buddy` - Runtime bytecode manipulation

## Setup & Configuration

### Prerequisites
- Java 26 or later
- Maven 3.8.9 or later
- Google Gemini API key (free tier available at [Google AI Studio](https://aistudio.google.com/app/apikey))

### Environment Setup

#### 1. Obtain API Key
Get your free Gemini API key from [Google AI Studio](https://aistudio.google.com/app/apikey)

#### 2. Configure for Development

Edit `src/main/resources/application-dev.properties`:
```ini
app.ai.gemini.model-name=gemini-2.5-flash
app.ai.gemini.temperature=0.0
app.ai.gemini.api-key=YOUR_API_KEY_HERE
```

**Important**: Replace `YOUR_API_KEY_HERE` with your actual Gemini API key.

#### 3. Configure for Production

Edit `src/main/resources/application-prod.properties`:
```ini
app.ai.gemini.model-name=gemini-2.5-flash
ai.gemini.temperature=0.0
app.ai.gemini.api-key=${GEMINI_API_KEY}
```

Set environment variable:
```bash
# Windows
set GEMINI_API_KEY=your_api_key_here

# Linux/Mac
export GEMINI_API_KEY=your_api_key_here
```

**Note**: The production config uses environment variables instead of hardcoding credentials (best practice for security).

### Property Configuration Reference

| Property | Example | Description |
|----------|---------|-------------|
| `app.ai.gemini.model-name` | `gemini-2.5-flash` | Google Gemini model to use |
| `app.ai.gemini.temperature` | `0.0` | Model creativity/randomness (0.0=deterministic, 1.0=creative) |
| `app.ai.gemini.api-key` | - | Gemini API authentication key |
| `spring.profiles.active` | `dev` | Active Spring profile (dev/prod) |
| `spring.application.name` | `logpipeline` | Application name |

## Building & Running

### Build the Project
```bash
# Using Maven wrapper
./mvnw clean package

# Or with installed Maven
mvn clean package
```

### Run the Application

#### Development Mode
```bash
# Using Maven wrapper
./mvnw spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=dev"

# Or with Java
java -Dspring.profiles.active=dev -jar target/logpipeline-0.0.1-SNAPSHOT.jar
```

#### Production Mode
```bash
# Set environment variable first
set GEMINI_API_KEY=your_api_key_here

# Then run
java -Dspring.profiles.active=prod -jar target/logpipeline-0.0.1-SNAPSHOT.jar
```

### Example Output

When the application runs, it processes a sample critical database connection timeout log:

```
=== Spring Boot 4 AI Multi-Agent Environment Online ===
Processing System Log Stream event...

=== PIPELINE WORKFLOW OUTPUT RECIEVED ===
Responsible Team:   DB-Ops
Operational Action: Initiated emergency database cluster failover
Tracking reference: INC-A7F2K9
Executive Summary:  **Database Connection Timeout**
                    Root Cause: HikariCP connection pool exhaustion
                    Environment: prod
                    Component: database-pool
                    Action: PagerDuty alert triggered to DB-Ops team
=========================================
```

## How It Works

### Workflow Execution Flow

1. **Input**: Raw system log string (e.g., database connection timeout error)

2. **TriageSupervisor Processing**:
   - Receives raw log
   - Uses its tools to orchestrate sub-agents
   - Maintains chat memory context (up to 10 messages)

3. **LogAnalyzerAgent Processing**:
   - Analyzes log using Gemini AI with system prompt
   - Extracts: root cause, environment, component, severity
   - Has access to DevOpsTools for environment queries
   - Returns `DiagnosticReport`

4. **AlertRouterAgent Processing**:
   - Takes diagnostic analysis as input
   - Uses Gemini AI to decide:
     - Team assignment (DB-Ops vs Apps-Team)
     - Escalation level (PagerDuty vs Jira)
   - Calls appropriate DevOpsTools
   - Returns `FinalRoutingSlip`

5. **Output**: Complete routing slip with ticket ID, team, action, and summary

## API & Service Model

All agents are **LangChain4j AI Services**, which means:
- **Interface-based**: Agents are Java interfaces with `@SystemMessage` annotations
- **AI-Powered**: Methods are executed by the LLM (Google Gemini)
- **Tool-Enabled**: Agents have access to Java methods marked with `@Tool`
- **Stateful**: Chat memory maintains context across interactions

### Agent Method Signatures

```java
// TriageSupervisor
FinalRoutingSlip handlePipeline(String rawLogDump);

// LogAnalyzerAgent
DiagnosticReport analyzeLog(String rawLogDump);

// AlertRouterAgent
FinalRoutingSlip routeAlert(String analysisSummary);
```

## System Prompts

### TriageSupervisor
*Master Triage Supervisor orchestrator of a multi-agent system log center*
- Pass raw logs to LogAnalyzerAgent
- Forward diagnostic data to AlertRouterAgent
- Return FinalRoutingSlip without additional conversational text

### LogAnalyzerAgent
*Isolated system diagnostic specialist*
- Analyze stack traces and logs
- Use tools for live parameter lookup
- Flag fatal crashes or backend timeouts for escalation

### AlertRouterAgent
*Infrastructure operations alert coordinator*
- Choose correct mitigation function (PagerDuty vs Jira)
- Assign targetTeam (DB-Ops or Apps-Team)
- Handle ticket creation

## Troubleshooting

### Issue: Application fails to start with configuration error
**Solution**: Verify property keys in `application-prod.properties`:
- Correct: `app.ai.gemini.model-name=...`
- Incorrect: `ai.gemini.model-name=...`

### Issue: API Key not recognized
**Solution**: 
- Development: Verify `app.ai.gemini.api-key` in `application-dev.properties`
- Production: Set `GEMINI_API_KEY` environment variable:
  ```bash
  set GEMINI_API_KEY=your_key_here
  ```

### Issue: Build fails with Java version error
**Solution**: Ensure Java 26 is installed and set as default:
```bash
java -version
```

### Issue: Agents return generic responses
**Solution**: 
- Verify Gemini API key is valid
- Check internet connectivity
- Review system prompts in agent interfaces

## Performance Considerations

- **Chat Memory**: Limited to 10 messages window (configurable in `LogPipelineConfig`)
- **API Rate Limiting**: Google Gemini free tier has rate limits
- **Temperature**: Set to 0.0 for deterministic, consistent responses
- **Model**: Using `gemini-2.5-flash` for fast inference

## Security Best Practices

✅ **Implemented**:
- Environment variable for API key in production
- No hardcoded credentials in repository

⚠️ **Recommended**:
- Store API keys in a secure vault (HashiCorp Vault, Azure Key Vault)
- Use API key rotation regularly
- Implement request signing for additional security
- Add authentication/authorization to application endpoints

## Testing

Run the test suite:
```bash
./mvnw test

# With coverage
./mvnw test jacoco:report
```

## Development Notes

### LangChain4j Pattern
This project demonstrates the **Agent + Tools** pattern:
```
Agent (with System Prompt)
    ↓
Receives Input
    ↓
Uses LLM to decide which Tool(s) to call
    ↓
Takes Tool results
    ↓
Produces Output
```

### Future Enhancements
- [ ] Add REST API endpoints for log submission
- [ ] Implement persistent audit logging
- [ ] Add multi-LLM support (OpenAI, Claude, etc.)
- [ ] Create dashboard for ticket tracking
- [ ] Add real Kubernetes integration
- [ ] Implement custom embedding search for historical logs

## Contributing

To extend the system:

1. **Add new tool**: Create method in `DevOpsTools` or new tool class, mark with `@Tool`
2. **Add new agent**: Create interface extending function, add to `LogPipelineConfig`
3. **Modify routing logic**: Update system prompts in agent interfaces
4. **Add new DTOs**: Create record classes in `dto/` package

## License

This project is provided as-is for educational purposes.

## References

- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [LangChain4j Documentation](https://docs.langchain4j.dev/)
- [Google Gemini API](https://ai.google.dev/)
- [Maven Documentation](https://maven.apache.org/)

---

**Last Updated**: June 23, 2026  
**Version**: 0.0.1-SNAPSHOT  
**Java Version**: 26

