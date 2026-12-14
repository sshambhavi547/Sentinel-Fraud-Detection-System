package com.frauddetect.controller;

import com.frauddetect.model.Alert;
import com.frauddetect.model.AlertStatus;
import com.frauddetect.repository.AlertRepository;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertRepository alertRepository;

    public AlertController(AlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    @GetMapping
    public List<Alert> all() {
        return alertRepository.findTop100ByOrderByCreatedAtDesc();
    }

    @GetMapping("/pending")
    public List<Alert> pending() {
        return alertRepository.findByStatusOrderByCreatedAtDesc(AlertStatus.PENDING_REVIEW);
    }

    @PutMapping("/{id}/review")
    public Alert review(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Alert alert = alertRepository.findById(id).orElseThrow(NoSuchElementException::new);
        AlertStatus status = AlertStatus.valueOf(body.get("status"));
        alert.setStatus(status);
        alert.setReviewedBy(body.getOrDefault("reviewedBy", "analyst"));
        alert.setReviewedAt(Instant.now());
        return alertRepository.save(alert);
    }
}
