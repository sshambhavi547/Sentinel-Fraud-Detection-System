package com.frauddetect.service;

import com.frauddetect.dto.ScoreRequest;
import com.frauddetect.dto.ScoreResponse;
import com.frauddetect.dto.TransactionEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.ZoneId;

/**
 * Talks to the Python Flask ML microservice which serves a trained
 * anomaly-detection model. If the ML service is unreachable, falls back
 * to a conservative heuristic score so the pipeline degrades gracefully
 * instead of failing outright.
 */
@Slf4j
@Service
public class RiskScoringClient {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${fraud-detection.ml-service.url}")
    private String mlServiceUrl;

    public double getFraudProbability(TransactionEvent event) {
        try {
            ScoreRequest request = ScoreRequest.builder()
                    .amount(event.getAmount())
                    .userAvgAmount(event.getUserAvgAmount())
                    .secondsSinceLastTxn(event.getSecondsSinceLastTxn())
                    .isNewDevice(Boolean.TRUE.equals(event.getIsNewDevice()))
                    .merchantCategory(event.getMerchantCategory())
                    .hourOfDay(event.getTimestamp().atZone(ZoneId.systemDefault()).getHour())
                    .build();

            ScoreResponse response = restTemplate.postForObject(mlServiceUrl, request, ScoreResponse.class);
            if (response != null && response.getFraudProbability() != null) {
                return response.getFraudProbability();
            }
        } catch (RestClientException ex) {
            log.warn("ML scoring service unreachable, falling back to heuristic score: {}", ex.getMessage());
        }
        return fallbackHeuristic(event);
    }

    private double fallbackHeuristic(TransactionEvent event) {
        double score = 0.1;
        if (event.getUserAvgAmount() != null && event.getAmount() > event.getUserAvgAmount() * 5) score += 0.3;
        if (Boolean.TRUE.equals(event.getIsNewDevice())) score += 0.25;
        if (event.getSecondsSinceLastTxn() != null && event.getSecondsSinceLastTxn() < 30) score += 0.25;
        if (event.getAmount() > 100000) score += 0.2;
        return Math.min(score, 0.99);
    }
}
