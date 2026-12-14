package com.frauddetect.service;

import com.frauddetect.model.Alert;
import com.frauddetect.model.Transaction;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Broadcasts live pipeline events to connected dashboard clients over STOMP/WebSocket.
 * Two channels: every scored transaction (for the live ledger) and confirmed alerts
 * (for the alert queue), so the UI can update instantly without polling.
 */
@Service
public class AlertBroadcastService {

    private final SimpMessagingTemplate messagingTemplate;

    public AlertBroadcastService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void broadcastTransaction(Transaction txn, double finalScore, String riskLevel, String flags) {
        messagingTemplate.convertAndSend("/topic/transactions", Map.of(
                "txnId", txn.getTxnId(),
                "userId", txn.getUserId(),
                "amount", txn.getAmount(),
                "merchant", txn.getMerchant(),
                "location", txn.getLocation(),
                "timestamp", txn.getTimestamp().toString(),
                "finalScore", finalScore,
                "riskLevel", riskLevel,
                "flags", flags
        ));
    }

    public void broadcastAlert(Alert alert) {
        messagingTemplate.convertAndSend("/topic/alerts", alert);
    }
}
