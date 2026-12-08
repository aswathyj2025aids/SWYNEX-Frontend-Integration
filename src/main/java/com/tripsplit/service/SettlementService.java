package com.tripsplit.service;

import com.tripsplit.dto.SettlementRequest;
import com.tripsplit.entity.*;
import com.tripsplit.enums.SettlementStatus;
import com.tripsplit.exception.BadRequestException;
import com.tripsplit.exception.ResourceNotFoundException;
import com.tripsplit.repository.*;
import com.tripsplit.util.ExpenseCalculationUtil;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class SettlementService {

    private final SettlementRepository settlementRepository;
    private final TripMemberRepository tripMemberRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository expenseSplitRepository;
    private final TripService tripService;
    private final UserService userService;
    private final ExpenseCalculationService calculationService;

    public SettlementService(SettlementRepository settlementRepository,
                             TripMemberRepository tripMemberRepository,
                             ExpenseRepository expenseRepository,
                             ExpenseSplitRepository expenseSplitRepository,
                             TripService tripService,
                             UserService userService,
                             ExpenseCalculationService calculationService) {
        this.settlementRepository = settlementRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.expenseRepository = expenseRepository;
        this.expenseSplitRepository = expenseSplitRepository;
        this.tripService = tripService;
        this.userService = userService;
        this.calculationService = calculationService;
    }

    public List<ExpenseCalculationService.MemberBalance> getBalances(Long tripId, User currentUser) {
        tripService.getTripForMember(tripId, currentUser);
        List<TripMember> members = tripMemberRepository.findByTripId(tripId);
        List<Expense> expenses = expenseRepository.findByTripIdOrderByExpenseDateDescIdDesc(tripId);
        List<ExpenseSplit> splits = expenseSplitRepository.findByExpenseTripId(tripId);
        List<Settlement> settlements = settlementRepository.findByTripIdOrderByCreatedAtDesc(tripId);
        return calculationService.calculateBalances(members, expenses, splits, settlements);
    }

    public List<ExpenseCalculationService.SettlementSuggestion> getSuggestions(Long tripId, User currentUser) {
        List<ExpenseCalculationService.MemberBalance> balances = getBalances(tripId, currentUser);
        return calculationService.generateSuggestions(balances);
    }

    @Transactional
    public Settlement recordSettlement(Long tripId, SettlementRequest req, User currentUser) {
        Trip trip = tripService.getTripForMember(tripId, currentUser);
        if (req.getPaidByUserId().equals(req.getReceivedByUserId())) {
            throw new BadRequestException("Payer and receiver cannot be the same user");
        }
        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Settlement amount must be greater than zero");
        }
        User paidBy = userService.getById(req.getPaidByUserId());
        User receivedBy = userService.getById(req.getReceivedByUserId());

        if (!tripMemberRepository.existsByTripIdAndUserId(tripId, paidBy.getId())
                || !tripMemberRepository.existsByTripIdAndUserId(tripId, receivedBy.getId())) {
            throw new BadRequestException("Both payer and receiver must be trip members");
        }

        if (settlementRepository.existsByTripIdAndPaidByIdAndReceivedByIdAndStatus(
                tripId, paidBy.getId(), receivedBy.getId(), SettlementStatus.PENDING)) {
            throw new BadRequestException("A pending settlement already exists between these members for this trip");
        }

        Settlement s = new Settlement();
        s.setTrip(trip);
        s.setPaidBy(paidBy);
        s.setReceivedBy(receivedBy);
        s.setAmount(ExpenseCalculationUtil.money(req.getAmount()));
        s.setPaymentDate(req.getPaymentDate() != null ? req.getPaymentDate() : LocalDate.now());
        s.setStatus(SettlementStatus.PENDING);
        return settlementRepository.save(s);
    }

    @Transactional
    public Settlement completeSettlement(Long settlementId, User currentUser) {
        Settlement s = settlementRepository.findById(settlementId)
                .orElseThrow(() -> new ResourceNotFoundException("Settlement not found with ID: " + settlementId));
        tripService.getTripForMember(s.getTrip().getId(), currentUser);

        boolean involved = s.getPaidBy().getId().equals(currentUser.getId())
                || s.getReceivedBy().getId().equals(currentUser.getId())
                || s.getTrip().getCreatedBy().getId().equals(currentUser.getId());
        if (!involved) {
            throw new AccessDeniedException("You are not authorized to complete this settlement");
        }

        s.setStatus(SettlementStatus.COMPLETED);
        if (s.getPaymentDate() == null) {
            s.setPaymentDate(LocalDate.now());
        }
        return settlementRepository.save(s);
    }

    @Transactional
    public Settlement cancelSettlement(Long settlementId, User currentUser) {
        Settlement s = settlementRepository.findById(settlementId)
                .orElseThrow(() -> new ResourceNotFoundException("Settlement not found with ID: " + settlementId));
        tripService.getTripForMember(s.getTrip().getId(), currentUser);

        boolean involved = s.getPaidBy().getId().equals(currentUser.getId())
                || s.getReceivedBy().getId().equals(currentUser.getId())
                || s.getTrip().getCreatedBy().getId().equals(currentUser.getId());
        if (!involved) {
            throw new AccessDeniedException("You are not authorized to cancel this settlement");
        }
        if (s.getStatus() == SettlementStatus.COMPLETED) {
            throw new BadRequestException("Completed settlements cannot be cancelled");
        }
        s.setStatus(SettlementStatus.CANCELLED);
        return settlementRepository.save(s);
    }

    public List<Settlement> getSettlements(Long tripId, User currentUser) {
        tripService.getTripForMember(tripId, currentUser);
        return settlementRepository.findByTripIdOrderByCreatedAtDesc(tripId);
    }
}
