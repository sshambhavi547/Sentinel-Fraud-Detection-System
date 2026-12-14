package com.frauddetect.service;

import com.frauddetect.dto.TransactionEvent;
import com.frauddetect.service.UserProfileRegistry.Profile;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Simulates a live payments feed. Normal transactions follow each user's own
 * profile (typical amount, home city, known devices). About 12% are fraud
 * patterns, defined relative to that profile: an amount spike, a new device in
 * a foreign country, a rapid-fire burst (card testing), or a high-value
 * purchase on a new device. The simulator sends only the raw event; every
 * behavioural feature is computed downstream from the database.
 */
@Slf4j
@Service
public class TransactionSimulatorService {

    private final KafkaTemplate<String, TransactionEvent> kafkaTemplate;
    private final UserProfileRegistry registry;
    private final Random random = new Random();

    @Value("${fraud-detection.kafka.transactions-topic}")
    private String transactionsTopic;

    @Value("${fraud-detection.simulator.enabled}")
    private boolean enabled;

    public TransactionSimulatorService(KafkaTemplate<String, TransactionEvent> kafkaTemplate,
                                       UserProfileRegistry registry) {
        this.kafkaTemplate = kafkaTemplate;
        this.registry = registry;
    }

    @Scheduled(fixedDelayString = "${fraud-detection.simulator.interval-ms}")
    public void generateTransaction() {
        if (!enabled) return;

        Profile profile = registry.random(random);
        if (random.nextDouble() >= 0.12) {
            publish(normal(profile));
            return;
        }
        switch (random.nextInt(4)) {
            case 0 -> publish(amountSpike(profile));
            case 1 -> publish(newDeviceAbroad(profile));
            case 2 -> publishBurst(profile);
            default -> publish(highValueNewDevice(profile));
        }
    }

    private TransactionEvent normal(Profile p) {
        String city = random.nextDouble() < 0.92 ? p.homeCity() : pick(UserProfileRegistry.DOMESTIC_CITIES);
        return base(p, amountAround(p, 0.5, 1.6), city, pick(p.devices())).build();
    }

    private TransactionEvent amountSpike(Profile p) {
        return base(p, amountAround(p, 10, 25), p.homeCity(), pick(p.devices())).build();
    }

    private TransactionEvent newDeviceAbroad(Profile p) {
        return base(p, amountAround(p, 1.5, 6), pick(UserProfileRegistry.FOREIGN_CITIES), newDeviceId()).build();
    }

    private TransactionEvent highValueNewDevice(Profile p) {
        return base(p, amountAround(p, 8, 15), p.homeCity(), newDeviceId()).build();
    }

    /** Card-testing pattern: four small purchases within about half a second. */
    private void publishBurst(Profile p) {
        Instant now = Instant.now();
        for (int i = 3; i >= 0; i--) {
            double amount = Math.round((50 + random.nextDouble() * 350) * 100.0) / 100.0;
            TransactionEvent e = base(p, amount, p.homeCity(), pick(p.devices()))
                    .timestamp(now.minusMillis(i * 200L))
                    .build();
            publish(e);
        }
    }

    private TransactionEvent.TransactionEventBuilder base(Profile p, double amount, String location, String deviceId) {
        return TransactionEvent.builder()
                .txnId("TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .userId(p.userId())
                .amount(amount)
                .merchant(pick(UserProfileRegistry.MERCHANTS))
                .merchantCategory(pick(UserProfileRegistry.CATEGORIES))
                .location(location)
                .deviceId(deviceId)
                .timestamp(Instant.now());
    }

    private void publish(TransactionEvent event) {
        kafkaTemplate.send(transactionsTopic, event.getUserId(), event);
        log.info("Published transaction {} for {} amount={} location={}",
                event.getTxnId(), event.getUserId(), event.getAmount(), event.getLocation());
    }

    private double amountAround(Profile p, double minFactor, double maxFactor) {
        double factor = minFactor + random.nextDouble() * (maxFactor - minFactor);
        return Math.round(p.typicalAmount() * factor * 100.0) / 100.0;
    }

    private String newDeviceId() {
        return "DEV-NEW-" + (1000 + random.nextInt(9000));
    }

    private String pick(List<String> list) {
        return list.get(random.nextInt(list.size()));
    }
}
