package com.frauddetect.controller;

import com.frauddetect.dto.TransactionView;
import com.frauddetect.repository.TransactionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionRepository transactionRepository;

    public TransactionController(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @GetMapping("/recent")
    public List<TransactionView> recent() {
        return transactionRepository.findRecentWithScores(PageRequest.of(0, 50));
    }
}
