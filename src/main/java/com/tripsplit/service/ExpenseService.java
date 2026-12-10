package com.tripsplit.service;

import com.tripsplit.dto.ExpenseRequest;
import com.tripsplit.dto.ExpenseResponse;
import com.tripsplit.entity.*;
import com.tripsplit.enums.ExpenseCategory;
import com.tripsplit.enums.SplitType;
import com.tripsplit.exception.BadRequestException;
import com.tripsplit.exception.ResourceNotFoundException;
import com.tripsplit.repository.ExpenseRepository;
import com.tripsplit.repository.ExpenseSplitRepository;
import com.tripsplit.repository.TripMemberRepository;
import com.tripsplit.util.ExpenseCalculationUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository expenseSplitRepository;
    private final TripMemberRepository tripMemberRepository;
    private final TripService tripService;
    private final UserService userService;
    private final ExpenseCalculationService calculationService;

    public ExpenseService(ExpenseRepository expenseRepository,
                          ExpenseSplitRepository expenseSplitRepository,
                          TripMemberRepository tripMemberRepository,
                          TripService tripService,
                          UserService userService,
                          ExpenseCalculationService calculationService) {
        this.expenseRepository = expenseRepository;
        this.expenseSplitRepository = expenseSplitRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.tripService = tripService;
        this.userService = userService;
        this.calculationService = calculationService;
    }

    @Transactional
    public ExpenseResponse createExpense(Long tripId, ExpenseRequest req, User currentUser) {
        Trip trip = tripService.getTripForMember(tripId, currentUser);
        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Expense amount must be greater than zero");
        }
        User payer = userService.getById(req.getPaidByUserId());
        if (!tripMemberRepository.existsByTripIdAndUserId(tripId, payer.getId())) {
            throw new BadRequestException("Payer must be a member of the trip");
        }

        List<TripMember> members = tripMemberRepository.findByTripId(tripId);
        List<Long> memberIds = members.stream().map(m -> m.getUser().getId()).toList();
        if (memberIds.isEmpty()) {
            throw new BadRequestException("Trip has no members");
        }

        Map<Long, BigDecimal> splitAmounts = calculationService.computeSplits(
                req.getSplitType(), req.getAmount(), memberIds, req.getSplits()
        );

        Expense expense = new Expense();
        expense.setTrip(trip);
        expense.setDescription(req.getDescription().trim());
        expense.setAmount(ExpenseCalculationUtil.money(req.getAmount()));
        expense.setCategory(req.getCategory());
        expense.setPaidBy(payer);
        expense.setExpenseDate(req.getExpenseDate());
        expense.setSplitType(req.getSplitType());
        Expense savedExpense = expenseRepository.save(expense);

        saveSplitsForExpense(savedExpense, splitAmounts, req.getSplitType(), req.getSplits());
        return toResponse(savedExpense);
    }


    private void saveSplitsForExpense(
            Expense expense,
            Map<Long, BigDecimal> splitAmounts,
            SplitType splitType,
            Map<Long, BigDecimal> rawInput) {

        // Remove existing splits through the Expense entity
        expense.getSplits().clear();

        // Ensure old split deletions happen before new inserts
        expenseRepository.flush();

        BigDecimal total = expense.getAmount();
        int count = splitAmounts.size();

        for (Map.Entry<Long, BigDecimal> entry : splitAmounts.entrySet()) {

            User u = userService.getById(entry.getKey());

            ExpenseSplit es = new ExpenseSplit();
            es.setExpense(expense);
            es.setUser(u);
            es.setShareAmount(
                    ExpenseCalculationUtil.money(entry.getValue())
            );

            if (splitType == SplitType.PERCENTAGE
                    && rawInput != null
                    && rawInput.containsKey(u.getId())) {

                es.setSharePercentage(
                        rawInput.get(u.getId()).setScale(2, RoundingMode.HALF_UP)
                );

            } else if (total.compareTo(BigDecimal.ZERO) > 0) {

                BigDecimal pct = es.getShareAmount()
                        .multiply(BigDecimal.valueOf(100))
                        .divide(total, 2, RoundingMode.HALF_UP);

                es.setSharePercentage(pct);

            } else {

                es.setSharePercentage(
                        BigDecimal.valueOf(100.0 / Math.max(1, count))
                                .setScale(2, RoundingMode.HALF_UP)
                );
            }

            // Add through the entity relationship
            expense.getSplits().add(es);
        }
    }


    public List<ExpenseResponse> getTripExpenses(Long tripId, User currentUser) {
        tripService.getTripForMember(tripId, currentUser);
        return expenseRepository.findByTripIdOrderByExpenseDateDescIdDesc(tripId)
                .stream().map(this::toResponse).toList();
    }

    public ExpenseResponse getExpenseById(Long expenseId, User currentUser) {
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found with ID: " + expenseId));
        tripService.getTripForMember(expense.getTrip().getId(), currentUser);
        return toResponse(expense);
    }

    @Transactional
    public ExpenseResponse updateExpense(Long expenseId, ExpenseRequest req, User currentUser) {
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found with ID: " + expenseId));
        Long tripId = expense.getTrip().getId();
        tripService.getTripForMember(tripId, currentUser);

        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Expense amount must be greater than zero");
        }
        User payer = userService.getById(req.getPaidByUserId());
        if (!tripMemberRepository.existsByTripIdAndUserId(tripId, payer.getId())) {
            throw new BadRequestException("Payer must be a member of the trip");
        }

        List<Long> memberIds = tripMemberRepository.findByTripId(tripId)
                .stream().map(m -> m.getUser().getId()).toList();
        Map<Long, BigDecimal> splitAmounts = calculationService.computeSplits(
                req.getSplitType(), req.getAmount(), memberIds, req.getSplits()
        );

        expense.setDescription(req.getDescription().trim());
        expense.setAmount(ExpenseCalculationUtil.money(req.getAmount()));
        expense.setCategory(req.getCategory());
        expense.setPaidBy(payer);
        expense.setExpenseDate(req.getExpenseDate());
        expense.setSplitType(req.getSplitType());
        Expense saved = expenseRepository.save(expense);
        saveSplitsForExpense(saved, splitAmounts, req.getSplitType(), req.getSplits());
        return toResponse(saved);
    }

    @Transactional
    public void deleteExpense(Long expenseId, User currentUser) {
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found with ID: " + expenseId));
        tripService.getTripForMember(expense.getTrip().getId(), currentUser);
        expenseRepository.delete(expense);
    }

    public Page<ExpenseResponse> searchExpenses(Long tripId, String keyword, ExpenseCategory category,
                                                Long paidById, LocalDate startDate, LocalDate endDate,
                                                Pageable pageable, User currentUser) {
        tripService.getTripForMember(tripId, currentUser);
        return expenseRepository.searchExpenses(tripId, keyword, category, paidById, startDate, endDate, pageable)
                .map(this::toResponse);
    }

    @Transactional
    public ExpenseResponse applySplit(Long expenseId, SplitType splitType, Map<Long, BigDecimal> splitInput, User currentUser) {
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found with ID: " + expenseId));
        Long tripId = expense.getTrip().getId();
        tripService.getTripForMember(tripId, currentUser);

        List<Long> memberIds = tripMemberRepository.findByTripId(tripId)
                .stream().map(m -> m.getUser().getId()).toList();
        Map<Long, BigDecimal> computed = calculationService.computeSplits(splitType, expense.getAmount(), memberIds, splitInput);
        expense.setSplitType(splitType);
        Expense saved = expenseRepository.save(expense);
        saveSplitsForExpense(saved, computed, splitType, splitInput);
        return toResponse(saved);
    }

    public ExpenseResponse toResponse(Expense e) {
        ExpenseResponse r = new ExpenseResponse();
        r.setId(e.getId());
        r.setTripId(e.getTrip().getId());
        r.setDescription(e.getDescription());
        r.setAmount(e.getAmount());
        r.setCategory(e.getCategory());
        r.setPaidById(e.getPaidBy().getId());
        r.setPaidByName(e.getPaidBy().getFullName());
        r.setExpenseDate(e.getExpenseDate());
        r.setSplitType(e.getSplitType());

        List<ExpenseSplit> splits = expenseSplitRepository.findByExpenseId(e.getId());
        List<ExpenseResponse.SplitDetail> details = new ArrayList<>();
        for (ExpenseSplit s : splits) {
            ExpenseResponse.SplitDetail sd = new ExpenseResponse.SplitDetail();
            sd.setUserId(s.getUser().getId());
            sd.setUserName(s.getUser().getFullName());
            sd.setShareAmount(s.getShareAmount());
            sd.setSharePercentage(s.getSharePercentage());
            details.add(sd);
        }
        r.setSplits(details);
        return r;
    }
}
