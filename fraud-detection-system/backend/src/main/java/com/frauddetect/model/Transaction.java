package com.frauddetect.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_txn_user_time", columnList = "user_id, txn_timestamp"),
        @Index(name = "idx_txn_user_device", columnList = "user_id, device_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @Column(name = "txn_id", updatable = false, nullable = false)
    private String txnId;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(nullable = false)
    private Double amount;

    @Column(nullable = false)
    private String merchant;

    @Column(name = "merchant_category")
    private String merchantCategory;

    @Column(nullable = false)
    private String location;

    @Column(name = "device_id")
    private String deviceId;

    @Column(name = "is_new_device")
    private Boolean isNewDevice;

    @Column(name = "txn_timestamp", nullable = false)
    private Instant timestamp;

    @Column(name = "user_avg_amount")
    private Double userAvgAmount;

    @Column(name = "seconds_since_last_txn")
    private Long secondsSinceLastTxn;
}
