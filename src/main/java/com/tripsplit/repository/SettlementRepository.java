package com.tripsplit.repository;

import com.tripsplit.entity.Settlement;
import com.tripsplit.enums.SettlementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {
    List<Settlement> findByTripIdOrderByCreatedAtDesc(Long tripId);
    List<Settlement> findByTripIdAndStatus(Long tripId, SettlementStatus status);
    boolean existsByTripIdAndPaidByIdAndReceivedByIdAndStatus(Long tripId, Long paidById, Long receivedById, SettlementStatus status);
}
