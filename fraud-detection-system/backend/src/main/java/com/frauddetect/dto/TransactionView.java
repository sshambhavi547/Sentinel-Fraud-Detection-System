package com.frauddetect.dto;

import com.frauddetect.model.RiskScore;

import java.time.Instant;

/** A transaction joined with its stored risk score, for the dashboard ledger. */
public record TransactionView(
        String txnId,
        String userId,
        Double amount,
        String merchant,
        String location,
        Instant timestamp,
        Double finalScore,
        RiskScore.RiskLevel riskLevel,
        String flags
) {}
