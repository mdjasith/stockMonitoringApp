package com.example.stockmonitor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class IndianApiProvider implements StockDataProvider {

    @Value("${indianapi.api.key}")
    private String apiKey;

    @Value("${indianapi.api.url}")
    private String apiUrl;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public StockQuote fetchQuote(String symbol) throws Exception {
        String url = apiUrl + "?name=" + symbol;
        
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Api-Key", apiKey);
        headers.set("Accept", "application/json");
        HttpEntity<String> entity = new HttpEntity<>(headers);

        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        
        if (response.getStatusCode().value() == 429) {
            throw new RuntimeException("IndianAPI Limit Reached");
        }

        JsonNode root = mapper.readTree(response.getBody());
        
        // Adjust these paths based on IndianAPI's actual response format
        // Assuming they return currentPrice.NSE.price and previousClose
        double livePrice = root.path("currentPrice").path("NSE").asDouble();
        double prevClose = root.path("previousClose").asDouble();
        
        if (livePrice == 0.0) {
            throw new RuntimeException("Data parse failed or invalid symbol");
        }

        return new StockQuote(livePrice, prevClose);
    }

    @Override
    public String getProviderName() { return "IndianAPI"; }
}
