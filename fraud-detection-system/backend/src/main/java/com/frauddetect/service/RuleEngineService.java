package com.frauddetect.service;

import com.frauddetect.dto.TransactionEvent;
import com.frauddetect.model.RiskScore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Combines the ML fraud probability with deterministic business rules,
 * mirroring how real-world fraud systems layer hard rules on top of a model
 * so that known high-risk patterns are always caught even if the model misses.
 */
@Service
public class RuleEngineService {

    @Value("${fraud-detection.risk.auto-flag-threshold}")
    private double autoFlagThreshold;

    @Value("${fraud-detection.risk.high-amount-threshold}")
    private double highAmountThreshold;

    public RuleEngineResult evaluate(TransactionEvent event, double mlScore) {
        List<String> flags = new ArrayList<>();
        double adjustedScore = mlScore;

        if (event.getAmount() != null && event.getAmount() > highAmountThreshold) {
            flags.add("HIGH_AMOUNT");
            adjustedScore = Math.min(1.0, adjustedScore + 0.15);
        }
        if (Boolean.TRUE.equals(event.getIsNewDevice())) {
            flags.add("NEW_DEVICE");
            adjustedScore = Math.min(1.0, adjustedScore + 0.10);
        }
        if (event.getSecondsSinceLastTxn() != null && event.getSecondsSinceLastTxn() < 30) {
            flags.add("RAPID_FREQUENCY");
            adjustedScore = Math.min(1.0, adjustedScore + 0.10);
        }
        if (event.getUserAvgAmount() != null && event.getAmount() != null
                && event.getAmount() > event.getUserAvgAmount() * 8) {
            flags.add("AMOUNT_OUTLIER_FOR_USER");
            adjustedScore = Math.min(1.0, adjustedScore + 0.10);
        }

        if (event.getRecentTxnCount() != null && event.getRecentTxnCount() >= 3) {
            flags.add("VELOCITY_BURST");
            adjustedScore = Math.min(1.0, adjustedScore + 0.10);
        }
        if (Boolean.TRUE.equals(event.getLocationMismatch())) {
            flags.add("UNFAMILIAR_COUNTRY");
            adjustedScore = Math.min(1.0, adjustedScore + 0.15);
        }

        RiskScore.RiskLevel level = classify(adjustedScore);
        boolean shouldAlert = adjustedScore >= autoFlagThreshold || !flags.isEmpty() && adjustedScore >= 0.5;

        return new RuleEngineResult(adjustedScore, level, String.join(",", flags), shouldAlert);
    }

    private RiskScore.RiskLevel classify(double score) {
        if (score >= 0.85) return RiskScore.RiskLevel.CRITICAL;
        if (score >= 0.65) return RiskScore.RiskLevel.HIGH;
        if (score >= 0.35) return RiskScore.RiskLevel.MEDIUM;
        return RiskScore.RiskLevel.LOW;
    }

    public record RuleEngineResult(double finalScore, RiskScore.RiskLevel riskLevel, String flags, boolean shouldAlert) {}
}
