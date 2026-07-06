package com.enterprise.platform.infrastructure.adapter.llm;

import com.enterprise.platform.core.domain.exception.InfrastructureAdapterException;
import com.enterprise.platform.core.domain.model.FilterInstruction;
import com.enterprise.platform.core.domain.valueobject.FilterOperator;
import com.enterprise.platform.core.ports.outbound.LanguageModelClient;
import com.enterprise.platform.infrastructure.adapter.llm.dto.LlmFilterResponseDto;
import com.enterprise.platform.infrastructure.adapter.llm.json.JsonSchemaValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Concrete Infrastructure Outbound Interface Adapter mapping user criteria text 
 * into validated logical domain filter rules using Azure OpenAI models (REQ-LL-001).
 */
@Component
public class AzureOpenAiLlmAdapter implements LanguageModelClient {

    private static final Logger log = LoggerFactory.getLogger(AzureOpenAiLlmAdapter.class);

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final JsonSchemaValidator schemaValidator;

    @Value("${platform.llm.endpoint}") private String llmEndpoint;
    @Value("${platform.llm.api-key}") private String apiKey;
    @Value("${platform.llm.model-name:gpt-4o}") private String modelName;

    public AzureOpenAiLlmAdapter(ObjectMapper objectMapper, JsonSchemaValidator schemaValidator) {
        this.objectMapper = objectMapper;
        this.schemaValidator = schemaValidator;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public List<FilterInstruction> parseFilterCriteria(String naturalLanguageInstructions, String correlationId) {
        log.info("[CID: {}] Requesting semantic text translation for instructions: [{}]", correlationId, naturalLanguageInstructions);
        
        String systemPrompt = """
            You are a strict enterprise relational data query processing engine.
            Your task is to transform unstructured user filter instructions into a validated, structured JSON layout.
            
            The user instructions follow this format constraint pattern: Column A = 5000 Column D = Test Column E is True.
            
            You must output ONLY a valid raw JSON object matching the following structural specification schema:
            {
              "targetSheetName": "The targeted worksheet name string, default to 'Sheet1' if unspecified",
              "logicalOperator": "AND or OR",
              "conditions": [
                {
                  "columnName": "The matching technical column name string",
                  "operator": "EQUALS, NOT_EQUALS, LESS_THAN, GREATER_THAN, LESS_THAN_OR_EQUALS, GREATER_THAN_OR_EQUALS, CONTAINS, STARTS_WITH, ENDS_WITH, BETWEEN",
                  "values": ["The criteria values to filter by as strings"]
                }
              ]
            }
            
            Rules:
            1. Output ONLY the raw JSON string. Do NOT wrap it in markdown block characters.
            2. Map terms like 'is', '=', 'equals' to EQUALS. Map 'greater than', '>' to GREATER_THAN.
            3. Ensure compliance with the required format constraints.
            """;

        try {
            // Build out standard chat-completion request bodies
            ObjectNode rootNode = objectMapper.createObjectNode();
            rootNode.put("model", modelName);
            rootNode.put("temperature", 0.0); // Enforce deterministic execution outputs
            
            ArrayNode messagesArray = objectMapper.createArrayNode();
            messagesArray.add(objectMapper.createObjectNode().put("role", "system").put("content", systemPrompt));
            messagesArray.add(objectMapper.createObjectNode().put("role", "user").put("content", naturalLanguageInstructions));
            rootNode.set("messages", messagesArray);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(llmEndpoint))
                    .header("Content-Type", "application/json")
                    .header("api-key", apiKey)
                    .timeout(Duration.ofSeconds(30))
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(rootNode)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new InfrastructureAdapterException("ERR_LLM_GATEWAY_REJECTED", 
                        "The LLM gateway rejected the request with HTTP Status: " + response.statusCode() + " Body: " + response.body());
            }

            // Parse response content nodes
            String rawOutput = objectMapper.readTree(response.body())
                    .path("choices").get(0)
                    .path("message").path("content").asText();

            // Run programmatic validation checks over schema boundaries (REQ-LL-002)
            LlmFilterResponseDto responseDto = schemaValidator.validateAndDeSerialize(rawOutput);

            // Map valid infrastructure transfer data models into pure core domain entity listings
            return responseDto.conditions().stream()
                    .map(dto -> new FilterInstruction(
                            dto.columnName(),
                            FilterOperator.valueOf(dto.operator().toUpperCase()),
                            dto.values()
                    ))
                    .collect(Collectors.toList());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InfrastructureAdapterException("ERR_LLM_EXECUTION_INTERRUPTED", "The remote LLM invocation task loop was interrupted.", e);
        } catch (Exception e) {
            log.error("[CID: {}] An issue occurred during the semantic parsing lifecycle.", correlationId, e);
            if (e instanceof com.enterprise.platform.core.domain.exception.PlatformBaseException pbe) {
                throw pbe;
            }
            throw new InfrastructureAdapterException("ERR_LLM_ADAPTER_FAULT", "Failed to finalize structural processing via remote AI engines.", e);
        }
    }
}