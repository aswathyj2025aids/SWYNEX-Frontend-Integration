package com.tripsplit.repository;

import com.tripsplit.entity.ExpenseSplit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface ExpenseSplitRepository extends JpaRepository<ExpenseSplit, Long> {
    List<ExpenseSplit> findByExpenseId(Long expenseId);
    List<ExpenseSplit> findByExpenseTripId(Long tripId);

    @Query("SELECT COALESCE(SUM(es.shareAmount), 0) FROM ExpenseSplit es WHERE es.expense.trip.id = :tripId AND es.user.id = :userId")
    BigDecimal sumShareByTripIdAndUserId(@Param("tripId") Long tripId, @Param("userId") Long userId);
    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM ExpenseSplit es WHERE es.expense.id = :expenseId")
    void deleteByExpenseIdInBulk(@Param("expenseId") Long expenseId);
}
