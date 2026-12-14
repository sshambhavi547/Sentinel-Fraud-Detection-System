package com.frauddetect.repository;

import com.frauddetect.dto.TransactionView;
import com.frauddetect.model.Transaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, String> {

    List<Transaction> findByUserIdOrderByTimestampDesc(String userId, Pageable pageable);

    /** The user's 20 most recent transactions, newest first (behavioural baseline). */
    List<Transaction> findTop20ByUserIdOrderByTimestampDesc(String userId);

    boolean existsByUserIdAndDeviceId(String userId, String deviceId);

    long countByUserIdAndTimestampAfter(String userId, Instant since);

    /** Recent transactions joined with their risk scores (fixes LOW/0% on first load). */
    @Query("""
            select new com.frauddetect.dto.TransactionView(
                t.txnId, t.userId, t.amount, t.merchant, t.location, t.timestamp,
                r.finalScore, r.riskLevel, r.ruleFlags)
            from Transaction t, RiskScore r
            where r.txnId = t.txnId
            order by t.timestamp desc
            """)
    List<TransactionView> findRecentWithScores(Pageable pageable);
}
