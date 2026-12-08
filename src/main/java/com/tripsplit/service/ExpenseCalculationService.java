package com.tripsplit.service;

import com.tripsplit.entity.Expense;
import com.tripsplit.entity.ExpenseSplit;
import com.tripsplit.entity.Settlement;
import com.tripsplit.entity.TripMember;
import com.tripsplit.enums.SettlementStatus;
import com.tripsplit.enums.SplitType;
import com.tripsplit.exception.BadRequestException;
import com.tripsplit.util.ExpenseCalculationUtil;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Service
public class ExpenseCalculationService {

    public static class MemberBalance {
        private final Long userId;
        private final String userName;
        private BigDecimal totalPaid = BigDecimal.ZERO;
        private BigDecimal totalShare = BigDecimal.ZERO;
        private BigDecimal netBalance = BigDecimal.ZERO;

        public MemberBalance(Long userId, String userName) {
            this.userId = userId;
            this.userName = userName;
        }

        public Long getUserId() { return userId; }
        public String getUserName() { return userName; }
        public BigDecimal getTotalPaid() { return ExpenseCalculationUtil.money(totalPaid); }
        public void setTotalPaid(BigDecimal totalPaid) { this.totalPaid = totalPaid; }
        public BigDecimal getTotalShare() { return ExpenseCalculationUtil.money(totalShare); }
        public void setTotalShare(BigDecimal totalShare) { this.totalShare = totalShare; }
        public BigDecimal getNetBalance() { return ExpenseCalculationUtil.money(netBalance); }
        public void setNetBalance(BigDecimal netBalance) { this.netBalance = netBalance; }
    }

    public static class SettlementSuggestion {
        private final Long fromUserId;
        private final String fromUserName;
        private final Long toUserId;
        private final String toUserName;
        private final BigDecimal amount;

        public SettlementSuggestion(Long fromUserId, String fromUserName, Long toUserId, String toUserName, BigDecimal amount) {
            this.fromUserId = fromUserId;
            this.fromUserName = fromUserName;
            this.toUserId = toUserId;
            this.toUserName = toUserName;
            this.amount = ExpenseCalculationUtil.money(amount);
        }

        public Long getFromUserId() { return fromUserId; }
        public String getFromUserName() { return fromUserName; }
        public Long getToUserId() { return toUserId; }
        public String getToUserName() { return toUserName; }
        public BigDecimal getAmount() { return amount; }
    }

    public Map<Long, BigDecimal> computeSplits(SplitType splitType, BigDecimal amount, List<Long> memberIds, Map<Long, BigDecimal> inputMap) {
        try {
            return switch (splitType) {
                case EQUAL -> ExpenseCalculationUtil.calculateEqualSplits(amount, memberIds);
                case UNEQUAL -> ExpenseCalculationUtil.calculateUnequalSplits(amount, inputMap);
                case PERCENTAGE -> ExpenseCalculationUtil.calculatePercentageSplits(amount, inputMap);
            };
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(ex.getMessage());
        }
    }

    public List<MemberBalance> calculateBalances(List<TripMember> members, List<Expense> expenses, List<ExpenseSplit> splits, List<Settlement> settlements) {
        Map<Long, MemberBalance> map = new LinkedHashMap<>();
        for (TripMember m : members) {
            map.put(m.getUser().getId(), new MemberBalance(m.getUser().getId(), m.getUser().getFullName()));
        }
        for (Expense e : expenses) {
            MemberBalance payer = map.get(e.getPaidBy().getId());
            if (payer != null) {
                payer.setTotalPaid(payer.getTotalPaid().add(e.getAmount()));
            }
        }
        for (ExpenseSplit s : splits) {
            MemberBalance debtorOrMember = map.get(s.getUser().getId());
            if (debtorOrMember != null) {
                debtorOrMember.setTotalShare(debtorOrMember.getTotalShare().add(s.getShareAmount()));
            }
        }
        for (MemberBalance mb : map.values()) {
            mb.setNetBalance(ExpenseCalculationUtil.money(mb.getTotalPaid().subtract(mb.getTotalShare())));
        }
        if (settlements != null) {
            for (Settlement st : settlements) {
                if (st.getStatus() == SettlementStatus.COMPLETED) {
                    MemberBalance payer = map.get(st.getPaidBy().getId());
                    MemberBalance receiver = map.get(st.getReceivedBy().getId());
                    if (payer != null) {
                        payer.setNetBalance(ExpenseCalculationUtil.money(payer.getNetBalance().add(st.getAmount())));
                    }
                    if (receiver != null) {
                        receiver.setNetBalance(ExpenseCalculationUtil.money(receiver.getNetBalance().subtract(st.getAmount())));
                    }
                }
            }
        }
        return new ArrayList<>(map.values());
    }

    public List<SettlementSuggestion> generateSuggestions(List<MemberBalance> balances) {
        PriorityQueue<MemberBalance> creditors = new PriorityQueue<>(
                (a, b) -> b.getNetBalance().compareTo(a.getNetBalance())
        );
        PriorityQueue<MemberBalance> debtors = new PriorityQueue<>(
                (a, b) -> a.getNetBalance().compareTo(b.getNetBalance())
        );

        for (MemberBalance b : balances) {
            BigDecimal net = ExpenseCalculationUtil.money(b.getNetBalance());
            int cmp = net.compareTo(BigDecimal.ZERO);
            if (cmp > 0) {
                MemberBalance copy = new MemberBalance(b.getUserId(), b.getUserName());
                copy.setNetBalance(net);
                creditors.add(copy);
            } else if (cmp < 0) {
                MemberBalance copy = new MemberBalance(b.getUserId(), b.getUserName());
                copy.setNetBalance(net.abs());
                debtors.add(copy);
            }
        }

        List<SettlementSuggestion> suggestions = new ArrayList<>();
        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            MemberBalance cred = creditors.poll();
            MemberBalance debt = debtors.poll();
            BigDecimal settleAmount = ExpenseCalculationUtil.money(cred.getNetBalance().min(debt.getNetBalance()));

            if (settleAmount.compareTo(BigDecimal.ZERO) > 0) {
                suggestions.add(new SettlementSuggestion(
                        debt.getUserId(), debt.getUserName(),
                        cred.getUserId(), cred.getUserName(),
                        settleAmount
                ));
            }

            BigDecimal remCred = ExpenseCalculationUtil.money(cred.getNetBalance().subtract(settleAmount));
            BigDecimal remDebt = ExpenseCalculationUtil.money(debt.getNetBalance().subtract(settleAmount));
            if (remCred.compareTo(BigDecimal.ZERO) > 0) {
                cred.setNetBalance(remCred);
                creditors.add(cred);
            }
            if (remDebt.compareTo(BigDecimal.ZERO) > 0) {
                debt.setNetBalance(remDebt);
                debtors.add(debt);
            }
        }
        return suggestions;
    }
}
