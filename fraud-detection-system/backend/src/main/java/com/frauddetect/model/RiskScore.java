package com.frauddetect.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "risk_scores")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiskScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "txn_id", nullable = false)
    private String txnId;

    @Column(name = "ml_score", nullable = false)
    private Double mlScore;

    @Column(name = "rule_flags")
    private String ruleFlags;

    @Column(name = "final_score", nullable = false)
    private Double finalScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RiskLevel riskLevel;

    @Column(name = "scored_at", nullable = false)
    private Instant scoredAt;

    public enum RiskLevel {
        LOW, MEDIUM, HIGH, CRITICAL
    }
}
