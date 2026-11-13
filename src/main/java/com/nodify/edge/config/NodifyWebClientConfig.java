package com.nodify.edge.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class NodifyWebClientConfig {

    @Value("${nodify.url:http://localhost:8080}")
    private String nodifyUrl;

    @Value("${nodify.auth-token:#{null}}")
    private String authToken;

    @Bean
    public WebClient nodifyWebClient() {
        if (nodifyUrl == null || nodifyUrl.isBlank() || nodifyUrl.contains("placeholder")) {
            nodifyUrl = "http://localhost:8080"; // Fallback de sécurité
        }
        
        var clientBuilder = WebClient.builder().baseUrl(nodifyUrl);
        
        if (authToken != null && !authToken.isBlank()) {
            clientBuilder.defaultHeader("Authorization", "Bearer " + authToken);
        }
        
        return clientBuilder.build();
    }
}