package com.tripsplit;

import com.tripsplit.entity.Expense;
import com.tripsplit.entity.ExpenseSplit;
import com.tripsplit.entity.TripMember;
import com.tripsplit.entity.User;
import com.tripsplit.enums.SplitType;
import com.tripsplit.service.ExpenseCalculationService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ExpenseCalculationServiceTest {

    private final ExpenseCalculationService service = new ExpenseCalculationService();

    private User makeUser(Long id, String name) {
        User u = new User();
        u.setId(id);
        u.setFullName(name);
        u.setEmail(name.toLowerCase() + "@example.com");
        return u;
    }

    private TripMember makeMember(User u) {
        TripMember tm = new TripMember();
        tm.setUser(u);
        return tm;
    }

    @Test
    void equalSplitAndBalancesMatchExample() {
        User arun = makeUser(1L, "Arun");
        User kumar = makeUser(2L, "Kumar");
        User raj = makeUser(3L, "Raj");
        User durai = makeUser(4L, "Durai");

        List<TripMember> members = List.of(makeMember(arun), makeMember(kumar), makeMember(raj), makeMember(durai));

        Map<Long, BigDecimal> splits = service.computeSplits(
                SplitType.EQUAL, new BigDecimal("4000.00"), List.of(1L, 2L, 3L, 4L), null
        );
        assertEquals(new BigDecimal("1000.00"), splits.get(1L));

        Expense e1 = new Expense(); e1.setPaidBy(arun); e1.setAmount(new BigDecimal("2000.00"));
        Expense e2 = new Expense(); e2.setPaidBy(kumar); e2.setAmount(new BigDecimal("1000.00"));
        Expense e3 = new Expense(); e3.setPaidBy(raj); e3.setAmount(new BigDecimal("500.00"));
        Expense e4 = new Expense(); e4.setPaidBy(durai); e4.setAmount(new BigDecimal("500.00"));

        List<ExpenseSplit> allSplits = List.of(arun, kumar, raj, durai).stream().map(u -> {
            ExpenseSplit es = new ExpenseSplit();
            es.setUser(u);
            es.setShareAmount(new BigDecimal("1000.00"));
            return es;
        }).toList();

        List<ExpenseCalculationService.MemberBalance> balances =
                service.calculateBalances(members, List.of(e1, e2, e3, e4), allSplits, List.of());

        assertEquals(new BigDecimal("1000.00"), balances.get(0).getNetBalance());
        assertEquals(new BigDecimal("0.00"), balances.get(1).getNetBalance());
        assertEquals(new BigDecimal("-500.00"), balances.get(2).getNetBalance());
        assertEquals(new BigDecimal("-500.00"), balances.get(3).getNetBalance());

        List<ExpenseCalculationService.SettlementSuggestion> suggestions = service.generateSuggestions(balances);
        assertEquals(2, suggestions.size());
    }
}
