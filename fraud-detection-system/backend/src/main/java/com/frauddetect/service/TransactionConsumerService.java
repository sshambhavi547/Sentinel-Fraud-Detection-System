package com.frauddetect.service;

import com.frauddetect.dto.TransactionEvent;
import com.frauddetect.model.Alert;
import com.frauddetect.model.AlertStatus;
import com.frauddetect.model.RiskScore;
import com.frauddetect.model.Transaction;
import com.frauddetect.repository.AlertRepository;
import com.frauddetect.repository.RiskScoreRepository;
import com.frauddetect.repository.TransactionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Consumes each transaction event from Kafka, extracts features, calls the ML
 * scoring service, applies the rule engine, persists everything, and pushes
 * live updates to the dashboard. This is the core streaming pipeline stage.
 */
@Slf4j
@Service
public class TransactionConsumerService {

    private final TransactionRepository transactionRepository;
    private final RiskScoreRepository riskScoreRepository;
    private final AlertRepository alertRepository;
    private final RiskScoringClient riskScoringClient;
    private final RuleEngineService ruleEngineService;
    private final AlertBroadcastService alertBroadcastService;
    private final FeatureEnrichmentService featureEnrichmentService;

    public TransactionConsumerService(TransactionRepository transactionRepository,
                                       RiskScoreRepository riskScoreRepository,
                                       AlertRepository alertRepository,
                                       RiskScoringClient riskScoringClient,
                                       RuleEngineService ruleEngineService,
                                       AlertBroadcastService alertBroadcastService,
                                       FeatureEnrichmentService featureEnrichmentService) {
        this.transactionRepository = transactionRepository;
        this.riskScoreRepository = riskScoreRepository;
        this.alertRepository = alertRepository;
        this.riskScoringClient = riskScoringClient;
        this.ruleEngineService = ruleEngineService;
        this.alertBroadcastService = alertBroadcastService;
        this.featureEnrichmentService = featureEnrichmentService;
    }

    @KafkaListener(topics = "${fraud-detection.kafka.transactions-topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(TransactionEvent event) {
        log.info("Consumed transaction {}", event.getTxnId());

        // Compute behavioural features from the user's stored history BEFORE saving this txn.
        featureEnrichmentService.enrich(event);

        Transaction txn = Transaction.builder()
                .txnId(event.getTxnId())
                .userId(event.getUserId())
                .amount(event.getAmount())
                .merchant(event.getMerchant())
                .merchantCategory(event.getMerchantCategory())
                .location(event.getLocation())
                .deviceId(event.getDeviceId())
                .isNewDevice(event.getIsNewDevice())
                .timestamp(event.getTimestamp())
                .userAvgAmount(event.getUserAvgAmount())
                .secondsSinceLastTxn(event.getSecondsSinceLastTxn())
                .build();
        transactionRepository.save(txn);

        double mlScore = riskScoringClient.getFraudProbability(event);
        RuleEngineService.RuleEngineResult result = ruleEngineService.evaluate(event, mlScore);

        RiskScore riskScore = RiskScore.builder()
                .txnId(event.getTxnId())
                .mlScore(mlScore)
                .ruleFlags(result.flags())
                .finalScore(result.finalScore())
                .riskLevel(result.riskLevel())
                .scoredAt(Instant.now())
                .build();
        riskScoreRepository.save(riskScore);

        alertBroadcastService.broadcastTransaction(txn, result.finalScore(), result.riskLevel().name(), result.flags());

        if (result.shouldAlert()) {
            Alert alert = Alert.builder()
                    .txnId(event.getTxnId())
                    .userId(event.getUserId())
                    .amount(event.getAmount())
                    .merchant(event.getMerchant())
                    .finalScore(result.finalScore())
                    .riskLevel(result.riskLevel())
                    .ruleFlags(result.flags())
                    .status(AlertStatus.PENDING_REVIEW)
                    .createdAt(Instant.now())
                    .build();
            alertRepository.save(alert);
            alertBroadcastService.broadcastAlert(alert);
            log.warn("ALERT raised for txn {} score={} level={}", event.getTxnId(), result.finalScore(), result.riskLevel());
        }
    }
}
