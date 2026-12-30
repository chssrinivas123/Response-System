package com.airesponse.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import java.time.Duration;

@Configuration
public class IntegrationConfig {

    @Bean
    RestClient aiRestClient(@Value("${app.ai.base-url}") String baseUrl,
                            @Value("${app.ai.api-key:}") String apiKey,
                            @Value("${app.ai.connect-timeout-ms:5000}") int connectTimeoutMs,
                            @Value("${app.ai.read-timeout-ms:30000}") int readTimeoutMs) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        RestClient.Builder builder = RestClient.builder()
            .baseUrl(baseUrl)
            .requestFactory(requestFactory);
        if (!apiKey.isBlank()) {
            builder.defaultHeader("Authorization", "Bearer " + apiKey);
        }
        return builder.build();
    }
}
