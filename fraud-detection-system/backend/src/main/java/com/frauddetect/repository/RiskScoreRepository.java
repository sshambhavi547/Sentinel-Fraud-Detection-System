package com.frauddetect.repository;

import com.frauddetect.model.RiskScore;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RiskScoreRepository extends JpaRepository<RiskScore, Long> {

    Optional<RiskScore> findByTxnId(String txnId);

    List<RiskScore> findTop100ByOrderByScoredAtDesc();

    long countByRiskLevel(RiskScore.RiskLevel riskLevel);
}
