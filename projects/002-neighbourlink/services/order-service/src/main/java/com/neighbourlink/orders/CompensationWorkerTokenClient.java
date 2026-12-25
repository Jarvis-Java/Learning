package com.neighbourlink.orders;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class CompensationWorkerTokenClient {
    private final RestClient http;
    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;

    public CompensationWorkerTokenClient(
            @Value("${app.saga.worker.token-uri:}") String tokenUri,
            @Value("${app.saga.worker.client-id:}") String clientId,
            @Value("${app.saga.worker.client-secret:}") String clientSecret) {
        this.http = RestClient.builder().build();
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public boolean configured() {
        return !tokenUri.isBlank() && !clientId.isBlank() && !clientSecret.isBlank();
    }

    public String accessToken() {
        if (!configured()) throw new IllegalStateException("Compensation worker client credentials are not configured");
        Map<?, ?> response = http.post().uri(tokenUri)
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body("grant_type=client_credentials&client_id=" + encode(clientId)
                + "&client_secret=" + encode(clientSecret))
            .retrieve().body(Map.class);
        Object token = response == null ? null : response.get("access_token");
        if (!(token instanceof String value) || value.isBlank())
            throw new IllegalStateException("Identity provider did not return a service access token");
        return value;
    }

    private static String encode(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8);
    }
}
