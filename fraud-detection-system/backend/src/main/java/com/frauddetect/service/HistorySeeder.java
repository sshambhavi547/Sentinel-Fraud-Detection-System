package com.frauddetect.service;

import com.frauddetect.model.Transaction;
import com.frauddetect.repository.TransactionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * On first start (empty database) back-fills a few days of normal past
 * transactions per user, so the very first live transactions already have a
 * behavioural baseline. Seeded rows are history only: they are not scored and
 * do not appear in the live ledger or the dashboard counters.
 */
@Slf4j
@Component
public class HistorySeeder implements ApplicationRunner {

    private final TransactionRepository transactionRepository;
    private final UserProfileRegistry registry;
    private final int perUser;
    private final Random random = new Random();

    public HistorySeeder(TransactionRepository transactionRepository,
                         UserProfileRegistry registry,
                         @Value("${fraud-detection.simulator.seed-history-per-user}") int perUser) {
        this.transactionRepository = transactionRepository;
        this.registry = registry;
        this.perUser = perUser;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (perUser <= 0 || transactionRepository.count() > 0) {
            return;
        }
        List<Transaction> batch = new ArrayList<>();
        Instant now = Instant.now();
        for (UserProfileRegistry.Profile p : registry.all()) {
            for (int i = 0; i < perUser; i++) {
                long hoursAgo = 6 + random.nextInt(14 * 24);
                String location = random.nextDouble() < 0.9
                        ? p.homeCity()
                        : UserProfileRegistry.DOMESTIC_CITIES.get(random.nextInt(UserProfileRegistry.DOMESTIC_CITIES.size()));
                batch.add(Transaction.builder()
                        .txnId("SEED-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                        .userId(p.userId())
                        .amount(Math.round(p.typicalAmount() * (0.5 + random.nextDouble() * 1.1) * 100.0) / 100.0)
                        .merchant(UserProfileRegistry.MERCHANTS.get(random.nextInt(UserProfileRegistry.MERCHANTS.size())))
                        .merchantCategory(UserProfileRegistry.CATEGORIES.get(random.nextInt(UserProfileRegistry.CATEGORIES.size())))
                        .location(location)
                        .deviceId(p.devices().get(random.nextInt(p.devices().size())))
                        .isNewDevice(false)
                        .timestamp(now.minusSeconds(hoursAgo * 3600))
                        .build());
            }
        }
        transactionRepository.saveAll(batch);
        log.info("Seeded {} historical transactions for {} users", batch.size(), registry.all().size());
    }
}
