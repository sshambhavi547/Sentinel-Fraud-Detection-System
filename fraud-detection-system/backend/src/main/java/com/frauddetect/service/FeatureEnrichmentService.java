package com.frauddetect.service;

import com.frauddetect.dto.TransactionEvent;
import com.frauddetect.model.Transaction;
import com.frauddetect.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;

/**
 * Computes the behavioural features of a transaction from the user's real
 * history in PostgreSQL (rather than trusting values sent by the producer):
 * typical amount, time since last transaction, velocity, new device, and
 * unfamiliar country. Must run BEFORE the current transaction is saved.
 */
@Service
public class FeatureEnrichmentService {

    private static final long NO_HISTORY_GAP_SECONDS = 86_400;
    private static final long MAX_GAP_SECONDS = 604_800;

    private final TransactionRepository transactionRepository;
    private final int minHistory;
    private final double timeScale;
    private final long velocityWindowSeconds;

    public FeatureEnrichmentService(TransactionRepository transactionRepository,
                                    @Value("${fraud-detection.features.min-history}") int minHistory,
                                    @Value("${fraud-detection.features.time-scale}") double timeScale,
                                    @Value("${fraud-detection.features.velocity-window-seconds}") long velocityWindowSeconds) {
        this.transactionRepository = transactionRepository;
        this.minHistory = minHistory;
        this.timeScale = timeScale;
        this.velocityWindowSeconds = velocityWindowSeconds;
    }

    public void enrich(TransactionEvent event) {
        String userId = event.getUserId();
        List<Transaction> recent = transactionRepository.findTop20ByUserIdOrderByTimestampDesc(userId);
        boolean hasBaseline = recent.size() >= minHistory;

        // Median is robust to the occasional fraudulent spike in the history.
        double typical = hasBaseline ? medianAmount(recent) : event.getAmount();

        long gapSeconds = NO_HISTORY_GAP_SECONDS;
        if (!recent.isEmpty()) {
            double realSeconds = Math.max(0, Duration.between(recent.get(0).getTimestamp(), event.getTimestamp()).toMillis()) / 1000.0;
            gapSeconds = Math.min(MAX_GAP_SECONDS, Math.round(realSeconds * timeScale));
        }

        boolean newDevice = hasBaseline
                && event.getDeviceId() != null
                && !transactionRepository.existsByUserIdAndDeviceId(userId, event.getDeviceId());

        long windowRealSeconds = Math.max(1, Math.round(velocityWindowSeconds / timeScale));
        int recentCount = (int) transactionRepository.countByUserIdAndTimestampAfter(
                userId, event.getTimestamp().minusSeconds(windowRealSeconds));

        boolean unfamiliarCountry = hasBaseline
                && recent.stream().noneMatch(t -> country(t.getLocation()).equals(country(event.getLocation())));

        event.setUserAvgAmount(typical);
        event.setSecondsSinceLastTxn(gapSeconds);
        event.setIsNewDevice(newDevice);
        event.setRecentTxnCount(recentCount);
        event.setLocationMismatch(unfamiliarCountry);
    }

    private double medianAmount(List<Transaction> txns) {
        List<Double> amounts = txns.stream().map(Transaction::getAmount).sorted(Comparator.naturalOrder()).toList();
        int n = amounts.size();
        return n % 2 == 1 ? amounts.get(n / 2) : (amounts.get(n / 2 - 1) + amounts.get(n / 2)) / 2.0;
    }

    private String country(String location) {
        if (location == null) return "";
        int idx = location.lastIndexOf(',');
        return (idx >= 0 ? location.substring(idx + 1) : location).trim();
    }
}
