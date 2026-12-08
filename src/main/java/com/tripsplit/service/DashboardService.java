package com.tripsplit.service;

import com.tripsplit.entity.*;
import com.tripsplit.enums.SettlementStatus;
import com.tripsplit.repository.*;
import com.tripsplit.util.ExpenseCalculationUtil;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Service
public class DashboardService {

    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository expenseSplitRepository;
    private final SettlementRepository settlementRepository;
    private final ExpenseCalculationService calculationService;

    public DashboardService(TripRepository tripRepository,
                            TripMemberRepository tripMemberRepository,
                            ExpenseRepository expenseRepository,
                            ExpenseSplitRepository expenseSplitRepository,
                            SettlementRepository settlementRepository,
                            ExpenseCalculationService calculationService) {
        this.tripRepository = tripRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.expenseRepository = expenseRepository;
        this.expenseSplitRepository = expenseSplitRepository;
        this.settlementRepository = settlementRepository;
        this.calculationService = calculationService;
    }

    public Map<String, Object> getDashboardSummary(User currentUser) {
        List<Trip> trips = tripRepository.findAllAccessibleByUserId(currentUser.getId());

        BigDecimal totalExpenses = BigDecimal.ZERO;
        BigDecimal totalPaidByUser = BigDecimal.ZERO;
        BigDecimal totalOwedByUser = BigDecimal.ZERO;
        BigDecimal totalToReceiveByUser = BigDecimal.ZERO;

        List<Expense> allUserExpenses = new ArrayList<>();
        List<Settlement> pendingSettlements = new ArrayList<>();
        List<Settlement> completedSettlements = new ArrayList<>();
        List<Map<String, Object>> tripSummaries = new ArrayList<>();

        for (Trip t : trips) {
            BigDecimal tripTotal = ExpenseCalculationUtil.money(expenseRepository.sumAmountByTripId(t.getId()));
            totalExpenses = totalExpenses.add(tripTotal);

            BigDecimal paidInTrip = ExpenseCalculationUtil.money(expenseRepository.sumPaidByTripIdAndUserId(t.getId(), currentUser.getId()));
            totalPaidByUser = totalPaidByUser.add(paidInTrip);

            List<TripMember> members = tripMemberRepository.findByTripId(t.getId());
            List<Expense> expenses = expenseRepository.findByTripIdOrderByExpenseDateDescIdDesc(t.getId());
            List<ExpenseSplit> splits = expenseSplitRepository.findByExpenseTripId(t.getId());
            List<Settlement> settlements = settlementRepository.findByTripIdOrderByCreatedAtDesc(t.getId());

            allUserExpenses.addAll(expenses);

            for (Settlement s : settlements) {
                if (s.getStatus() == SettlementStatus.PENDING) {
                    pendingSettlements.add(s);
                } else if (s.getStatus() == SettlementStatus.COMPLETED) {
                    completedSettlements.add(s);
                }
            }

            List<ExpenseCalculationService.MemberBalance> balances = calculationService.calculateBalances(members, expenses, splits, settlements);
            for (ExpenseCalculationService.MemberBalance mb : balances) {
                if (mb.getUserId().equals(currentUser.getId())) {
                    BigDecimal net = mb.getNetBalance();
                    if (net.compareTo(BigDecimal.ZERO) < 0) {
                        totalOwedByUser = totalOwedByUser.add(net.abs());
                    } else if (net.compareTo(BigDecimal.ZERO) > 0) {
                        totalToReceiveByUser = totalToReceiveByUser.add(net);
                    }
                }
            }

            Map<String, Object> ts = new LinkedHashMap<>();
            ts.put("id", t.getId());
            ts.put("tripName", t.getTripName());
            ts.put("destination", t.getDestination());
            ts.put("startDate", t.getStartDate());
            ts.put("endDate", t.getEndDate());
            ts.put("totalExpenses", tripTotal);
            ts.put("memberCount", members.size());
            tripSummaries.add(ts);
        }

        allUserExpenses.sort(Comparator.comparing(Expense::getExpenseDate).reversed().thenComparing(Expense::getId, Comparator.reverseOrder()));

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalTrips", trips.size());
        summary.put("totalExpenses", ExpenseCalculationUtil.money(totalExpenses));
        summary.put("totalAmountPaid", ExpenseCalculationUtil.money(totalPaidByUser));
        summary.put("totalAmountOwed", ExpenseCalculationUtil.money(totalOwedByUser));
        summary.put("totalAmountToReceive", ExpenseCalculationUtil.money(totalToReceiveByUser));
        summary.put("recentTrips", trips.stream().limit(5).toList());
        summary.put("recentExpenses", allUserExpenses.stream().limit(8).toList());
        summary.put("pendingSettlementsCount", pendingSettlements.size());
        summary.put("completedSettlementsCount", completedSettlements.size());
        summary.put("pendingSettlements", pendingSettlements);
        summary.put("completedSettlements", completedSettlements);
        summary.put("tripSummaries", tripSummaries);
        return summary;
    }
}
