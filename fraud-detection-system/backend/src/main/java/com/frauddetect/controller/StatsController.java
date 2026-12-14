package com.frauddetect.controller;

import com.frauddetect.model.AlertStatus;
import com.frauddetect.model.RiskScore;
import com.frauddetect.repository.AlertRepository;
import com.frauddetect.repository.RiskScoreRepository;
import com.frauddetect.repository.TransactionRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final TransactionRepository transactionRepository;
    private final RiskScoreRepository riskScoreRepository;
    private final AlertRepository alertRepository;

    public StatsController(TransactionRepository transactionRepository,
                            RiskScoreRepository riskScoreRepository,
                            AlertRepository alertRepository) {
        this.transactionRepository = transactionRepository;
        this.riskScoreRepository = riskScoreRepository;
        this.alertRepository = alertRepository;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalTransactions", riskScoreRepository.count()); // scored transactions only (excludes seeded history)
        stats.put("totalAlerts", alertRepository.count());
        stats.put("pendingReview", alertRepository.countByStatus(AlertStatus.PENDING_REVIEW));
        stats.put("confirmedFraud", alertRepository.countByStatus(AlertStatus.CONFIRMED_FRAUD));
        stats.put("falsePositive", alertRepository.countByStatus(AlertStatus.FALSE_POSITIVE));

        Map<String, Long> riskDistribution = new LinkedHashMap<>();
        riskDistribution.put("LOW", riskScoreRepository.countByRiskLevel(RiskScore.RiskLevel.LOW));
        riskDistribution.put("MEDIUM", riskScoreRepository.countByRiskLevel(RiskScore.RiskLevel.MEDIUM));
        riskDistribution.put("HIGH", riskScoreRepository.countByRiskLevel(RiskScore.RiskLevel.HIGH));
        riskDistribution.put("CRITICAL", riskScoreRepository.countByRiskLevel(RiskScore.RiskLevel.CRITICAL));
        stats.put("riskDistribution", riskDistribution);

        return stats;
    }
}
