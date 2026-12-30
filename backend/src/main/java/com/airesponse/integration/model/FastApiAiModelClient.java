package com.airesponse.integration.model;

import com.airesponse.entity.Customer;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class FastApiAiModelClient implements AiModelClient {
    private final RestClient restClient;
    private static final org.slf4j.Logger log =
        org.slf4j.LoggerFactory.getLogger(FastApiAiModelClient.class);

    public FastApiAiModelClient(@Qualifier("aiRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public AiResponse analyze(Customer customer, String prompt) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("customer_id", customer.getId());
        request.put("first_name", customer.getFirstName());
        request.put("last_name", customer.getLastName());
        request.put("tags", customer.getTags());
        request.put("notes", customer.getNotes());
        request.put("prompt", prompt);

        JsonNode response = restClient.post().uri("/analyze")
            .body(request)
            .retrieve()
            .body(JsonNode.class);

        if (response == null) return new AiResponse("unknown", null, null, 0, "{}");
        return new AiResponse(
            response.path("model_name").asText("unknown"),
            response.path("requirement_summary").asText(null),
            response.path("suggested_channel").asText(null),
            response.path("confidence_score").asDouble(0),
            response.toString());
    }

    @Override
    public String generate(Customer customer, String prompt) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("customer_id", customer.getId());
        request.put("first_name", customer.getFirstName());
        request.put("last_name", customer.getLastName());
        request.put("tags", customer.getTags());
        request.put("prompt", prompt);
        JsonNode response = restClient.post().uri("/generate")
            .body(request)
            .retrieve()
            .body(JsonNode.class);
        return response == null ? prompt : response.path("content").asText(prompt);
    }

    @Override
    public Response respond(Customer customer, String conversationHistory, String latestMessage,
                            String businessContext, String language) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("customerId", customer.getId());
        request.put("customer", Map.of(
            "firstName", customer.getFirstName() == null ? "" : customer.getFirstName(),
            "lastName", customer.getLastName() == null ? "" : customer.getLastName(),
            "preferredChannel", customer.getPreferredChannel() == null
                ? "" : customer.getPreferredChannel().name(),
            "language", language == null ? "" : language
        ));
        request.put("conversationHistory", conversationHistory == null ? "" : conversationHistory);
        request.put("latestMessage", latestMessage);
        request.put("businessContext", businessContext == null ? "" : businessContext);
        request.put("language", language == null ? "en" : language);

        try {
            JsonNode response = restClient.post().uri("/v1/respond")
                .body(request)
                .retrieve()
                .body(JsonNode.class);
            if (response == null || !response.isObject()) {
                throw new IllegalStateException("AI service returned an empty or malformed response");
            }
            return new Response(
                response.path("intent").asText(""),
                response.path("requirements").asText(""),
                response.path("contextSummary").asText(""),
                response.path("personalizedMessage").asText(""),
                response.path("spokenResponse").asText("")
            );
        } catch (RestClientResponseException exception) {
            log.warn("AI service returned HTTP {} for customer {}", exception.getStatusCode().value(),
                customer.getId());
            throw new IllegalStateException("AI service request failed with HTTP "
                + exception.getStatusCode().value(), exception);
        } catch (RestClientException exception) {
            log.warn("AI service unavailable for customer {}", customer.getId());
            throw new IllegalStateException("AI service is unavailable", exception);
        }
    }
}
