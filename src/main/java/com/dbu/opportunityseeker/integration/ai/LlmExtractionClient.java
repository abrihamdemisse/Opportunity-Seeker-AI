package com.dbu.opportunityseeker.integration.ai;

import com.dbu.opportunityseeker.config.AppProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Calls an OpenAI-compatible chat completions endpoint and requests JSON output.
 * Output is untrusted and is validated by ExtractionValidator before storage (SRS 10.3).
 */
@Component
public class LlmExtractionClient implements ExtractionClient {

    private static final Logger log = LoggerFactory.getLogger(LlmExtractionClient.class);

    private static final String SYSTEM_PROMPT = """
            You extract structured opportunity information from web page text.
            Return one JSON object only, with this exact shape:
            {"title": string|null, "organizationName": string|null, "opportunityType": string|null,
             "description": string|null, "requirements": string[], "mandatoryRequirements": string[],
             "skills": string[], "educationLevel": string|null, "fieldOfStudy": string|null,
             "minYearsExperience": number|null, "experienceLevel": string|null, "location": string|null,
             "mode": "REMOTE"|"ONSITE"|"HYBRID"|null, "deadline": "YYYY-MM-DD"|null,
             "applicationUrl": string|null, "weeklyHours": number|null, "eligibilitySummary": string|null}
            Allowed opportunityType values: INTERNSHIP, JOB, SCHOLARSHIP, FELLOWSHIP, COMPETITION,
            HACKATHON, TRAINING, GRANT, PARTNERSHIP, EVENT, RESEARCH, VOLUNTEER, OTHER.
            Allowed experienceLevel values: NONE, ENTRY, JUNIOR, MID, SENIOR.
            Rules:
            - Use null or an empty array when the page does not state a value. Never guess.
            - Put a requirement in mandatoryRequirements only when the page says it is required or must.
            - Copy deadlines and URLs exactly as they appear. Do not compute or invent dates.
            - Keep the description to at most 800 characters of plain text.
            """;

    private final RestClient client;
    private final AppProperties.Ai config;
    private final ObjectMapper objectMapper;

    public LlmExtractionClient(@Qualifier("aiRestClient") RestClient client, AppProperties properties,
                               ObjectMapper objectMapper) {
        this.client = client;
        this.config = properties.ai();
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean isConfigured() {
        return config.available();
    }

    @Override
    public String providerName() {
        return "llm:" + config.model();
    }

    @Override
    public ExtractedOpportunity extract(String title, String url, String pageText) {
        String userPrompt = "Page title: " + (title == null ? "unknown" : title)
                + "\nPage URL: " + url
                + "\nPage text:\n" + pageText;
        // Some free OpenAI-compatible providers do not support response_format.
        // Try with JSON mode first, then fall back to a plain request and parse the JSON.
        RuntimeException lastFailure = null;
        for (boolean useResponseFormat : new boolean[] { true, false }) {
            try {
                return doExtract(userPrompt, useResponseFormat);
            } catch (RuntimeException exception) {
                lastFailure = exception;
                if (useResponseFormat) {
                    log.warn("AI extraction with response_format failed ({}); retrying without it.",
                            exception.getMessage());
                }
            }
        }
        log.warn("AI extraction failed: {}", lastFailure == null ? "unknown" : lastFailure.getMessage());
        throw new AiExtractionException("The AI service could not extract this page.");
    }

    private ExtractedOpportunity doExtract(String userPrompt, boolean useResponseFormat) {
        Map<String, Object> body;
        if (useResponseFormat) {
            body = Map.of(
                    "model", config.model(),
                    "temperature", 0,
                    "response_format", Map.of("type", "json_object"),
                    "messages", List.of(
                            Map.of("role", "system", "content", SYSTEM_PROMPT),
                            Map.of("role", "user", "content", userPrompt)));
        } else {
            body = Map.of(
                    "model", config.model(),
                    "temperature", 0,
                    "messages", List.of(
                            Map.of("role", "system", "content", SYSTEM_PROMPT),
                            Map.of("role", "user", "content", userPrompt)));
        }
        ChatResponse response = client.post()
                .uri(config.baseUrl().replaceAll("/+$", "") + "/chat/completions")
                .header("Authorization", "Bearer " + config.apiKey())
                .body(body)
                .retrieve()
                .body(ChatResponse.class);
        String content = response == null ? null : response.firstContent();
        if (content == null || content.isBlank()) {
            throw new IllegalStateException("The AI service returned an empty response.");
        }
        try {
            return objectMapper.readValue(stripFences(content), ExtractedOpportunity.class);
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            throw new IllegalStateException("The AI service returned invalid JSON: " + exception.getMessage(), exception);
        }
    }

    private String stripFences(String content) {
        String cleaned = content.trim();
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceFirst("^```[a-zA-Z]*\\s*", "");
            cleaned = cleaned.replaceFirst("\\s*```$", "");
        }
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        return start >= 0 && end > start ? cleaned.substring(start, end + 1) : cleaned;
    }

    record ChatResponse(List<Choice> choices) {
        record Choice(Message message) {
        }
        record Message(String content) {
        }

        String firstContent() {
            if (choices == null || choices.isEmpty() || choices.get(0).message() == null) {
                return null;
            }
            return choices.get(0).message().content();
        }
    }
}
