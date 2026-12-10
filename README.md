# AI Service Test

A Spring Boot application that uses **LangChain4j as the core integration layer** for remote and local LLMs, MCP servers, and Java tools.

## Architecture

```text
HTTP API
  |
  +-- AiChatServiceFactory ------> AiChatService implementations
  |                                 |-- OpenAI-compatible
  |                                 |-- Gemini
  |                                 |-- Ollama
  |                                 |-- llama.cpp (local ChatModel adapter)
  |
  +-- ToolCallOrchestrator ------> LangChain4j AiServices
                                    |
                                    +-- ToolRegistry
                                    |     +-- Java @Tool beans
                                    |     +-- MCP ToolProvider
                                    |
                                    +-- model -> tool calls -> tool results -> final model response
```

### LLM contract

- `LlmRequest`: normalized system prompt and user message.
- `LlmResponse`: normalized content and provider metadata.
- `AiChatService`: provider adapter contract; `ChatModel` remains the LangChain4j SPI.
- `AiChatServiceFactory`: single provider registry and default-provider resolver.

### Tools

Implement `JavaTool` and expose LangChain4j `@Tool` methods. Spring discovers these beans and `ToolRegistry` registers them.

MCP tools are supplied by LangChain4j's `McpToolProvider` and are exposed through the same `ToolRegistry`. The current Freehire MCP client uses STDIO transport and starts `npx -y freehire-mcp`; it is not a direct HTTP connection from this Java application to a remote MCP endpoint.

`ToolCallOrchestrator` delegates the protocol-level tool execution loop to LangChain4j `AiServices`. The maximum number of tool-calling round trips is controlled by `ai.tools.max-sequential-calls`.

## API

### Normal chat

`POST /ai/chat`

```json
{
  "provider": "ollama",
  "systemPrompt": "You are a concise Java assistant.",
  "message": "Explain Java records.",
  "enableTools": false
}
```

### Chat with Java and MCP tools

`POST /ai/chat`

```json
{
  "provider": "open-ai",
  "message": "Use the calculator to multiply 12 by 8.",
  "enableTools": true
}
```

### Freehire MCP tool test

`POST /mcp/job?provider=open-ai`

```json
{
  "q": "Find Java backend roles in Singapore."
}
```

## Configuration

No API keys are committed. Configure credentials and model settings through environment variables:

| Variable | Purpose |
|---|---|
| `AI_PROVIDER` | Default provider |
| `MODELSCOPE_API_KEY` | API key for the configured OpenAI-compatible endpoint |
| `OPENAI_BASE_URL` / `OPENAI_MODEL_NAME` | OpenAI-compatible endpoint and model |
| `GEMINI_API_KEY` | Gemini API key |
| `OLLAMA_BASE_URL` / `OLLAMA_MODEL_NAME` | Ollama endpoint and model |
| `LLAMA_CPP_MODEL_PATH` | Local GGUF model path |
| `FREEHIRE_API_KEY` | Freehire MCP token |
| `AI_TOOLS_MAX_SEQUENTIAL_CALLS` | Maximum tool-call round trips (default 8) |

The application YAML contains safe defaults and environment-variable placeholders. Never commit real credentials or local model paths.

## Important limitations

- Tool calling depends on the selected model/provider and the model's tool-calling support. A model that only emits ordinary text cannot execute tools.
- The current llama.cpp adapter formats prompts and returns plain text. It does not parse native tool-call payloads. For tool-calling tests, start with a tool-capable OpenAI-compatible model, Gemini, or an Ollama model/template that supports tool calling.
- The current MCP configuration filters Freehire tools to names beginning with `job` or containing `search`.
- The example calculator is deliberately simple. Apply authorization, argument validation, execution timeouts, audit logging, and approval policies before registering side-effecting tools.

## Run

Use Java 21 and Maven:

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```


## Opt-in Tool Calling startup self-test

The application includes an isolated Java test tool that validates the end-to-end LangChain4j tool loop:
- the model emits a tool call (proven by the test tool being invoked);
- LangChain4j parses and binds the generated arguments to Java parameters;
- the parsed values match the expected keyword, location, and page;
- the tool result is returned to the model and its marker appears in the final response.

The test is disabled by default. Enable it for one startup:

```bash
# Linux / macOS
AI_TOOLS_STARTUP_TEST_ENABLED=true AI_TOOLS_STARTUP_TEST_PROVIDER=open-ai mvn spring-boot:run

# PowerShell
$env:AI_TOOLS_STARTUP_TEST_ENABLED="true"
$env:AI_TOOLS_STARTUP_TEST_PROVIDER="open-ai"
mvn spring-boot:run
```

Set the provider to an installed provider ID, for example `open-ai`, `gemini`, or `ollama`.
The selected provider must be configured and reachable. A failed assertion or model call aborts startup;
disable the test by setting `AI_TOOLS_STARTUP_TEST_ENABLED=false` (or removing the variable).

This startup self-test exercises a Java `@Tool` through the same `ToolCallOrchestrator` used by the application.
It does not validate the external Freehire MCP server. MCP parameter testing requires a dedicated echo MCP server
or a controlled MCP test fixture; do not use a real production tool with side effects as a test target.
