package com.frauddetect.repository;

import com.frauddetect.model.Alert;
import com.frauddetect.model.AlertStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    List<Alert> findByStatusOrderByCreatedAtDesc(AlertStatus status);

    List<Alert> findTop100ByOrderByCreatedAtDesc();

    long countByStatus(AlertStatus status);
}
