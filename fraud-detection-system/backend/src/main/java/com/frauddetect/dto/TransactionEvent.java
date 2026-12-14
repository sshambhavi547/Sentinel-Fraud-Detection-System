package com.frauddetect.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionEvent {
    private String txnId;
    private String userId;
    private Double amount;
    private String merchant;
    private String merchantCategory;
    private String location;
    private String deviceId;
    private Boolean isNewDevice;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant timestamp;

    // Behavioural features. The simulator leaves these null; the consumer
    // computes them from the user's real history in PostgreSQL.
    private Double userAvgAmount;        // median of the user's recent amounts
    private Long secondsSinceLastTxn;    // gap since previous txn (simulated seconds)
    private Integer recentTxnCount;      // txns by this user inside the velocity window
    private Boolean locationMismatch;    // country never seen in the user's recent history
}
