package com.airesponse.integration.model;

import com.airesponse.entity.Customer;

public interface AiModelClient {
    AiResponse analyze(Customer customer, String prompt);
    String generate(Customer customer, String prompt);
    Response respond(Customer customer, String conversationHistory, String latestMessage,
                     String businessContext, String language);

    record AiResponse(String modelName, String requirementSummary, String suggestedChannel,
                      double confidenceScore, String rawResponse) {}
    record Response(String intent, String requirements, String contextSummary,
                    String personalizedMessage, String spokenResponse) {}
}
