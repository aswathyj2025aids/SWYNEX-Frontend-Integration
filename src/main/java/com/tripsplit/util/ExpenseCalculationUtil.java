package com.tripsplit.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public final class ExpenseCalculationUtil {

    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    private ExpenseCalculationUtil() {}

    public static BigDecimal money(BigDecimal value) {
        if (value == null) return BigDecimal.ZERO.setScale(SCALE, ROUNDING);
        return value.setScale(SCALE, ROUNDING);
    }

    public static Map<Long, BigDecimal> calculateEqualSplits(BigDecimal totalAmount, List<Long> memberIds) {
        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Total amount must be greater than zero");
        }
        if (memberIds == null || memberIds.isEmpty()) {
            throw new IllegalArgumentException("At least one member is required for splitting");
        }
        BigDecimal normalizedTotal = money(totalAmount);
        int count = memberIds.size();
        BigDecimal baseShare = normalizedTotal.divide(BigDecimal.valueOf(count), SCALE, ROUNDING);

        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        BigDecimal runningSum = BigDecimal.ZERO.setScale(SCALE, ROUNDING);
        for (int i = 0; i < count; i++) {
            Long memberId = memberIds.get(i);
            if (i == count - 1) {
                result.put(memberId, money(normalizedTotal.subtract(runningSum)));
            } else {
                result.put(memberId, baseShare);
                runningSum = runningSum.add(baseShare);
            }
        }
        return result;
    }

    public static Map<Long, BigDecimal> calculateUnequalSplits(BigDecimal totalAmount, Map<Long, BigDecimal> rawShares) {
        BigDecimal normalizedTotal = money(totalAmount);
        if (rawShares == null || rawShares.isEmpty()) {
            throw new IllegalArgumentException("Unequal split shares are required");
        }
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        BigDecimal sum = BigDecimal.ZERO.setScale(SCALE, ROUNDING);
        for (Map.Entry<Long, BigDecimal> entry : rawShares.entrySet()) {
            BigDecimal val = money(entry.getValue() == null ? BigDecimal.ZERO : entry.getValue());
            if (val.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Individual share cannot be negative");
            }
            result.put(entry.getKey(), val);
            sum = sum.add(val);
        }
        if (money(sum).compareTo(normalizedTotal) != 0) {
            throw new IllegalArgumentException("Unequal split amounts (" + sum + ") must equal total expense (" + normalizedTotal + ")");
        }
        return result;
    }

    public static Map<Long, BigDecimal> calculatePercentageSplits(BigDecimal totalAmount, Map<Long, BigDecimal> percentages) {
        BigDecimal normalizedTotal = money(totalAmount);
        if (percentages == null || percentages.isEmpty()) {
            throw new IllegalArgumentException("Percentage shares are required");
        }
        BigDecimal pctSum = BigDecimal.ZERO.setScale(SCALE, ROUNDING);
        for (BigDecimal pct : percentages.values()) {
            BigDecimal p = pct == null ? BigDecimal.ZERO : pct.setScale(SCALE, ROUNDING);
            if (p.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Percentage cannot be negative");
            }
            pctSum = pctSum.add(p);
        }
        if (pctSum.compareTo(BigDecimal.valueOf(100).setScale(SCALE, ROUNDING)) != 0) {
            throw new IllegalArgumentException("Percentages must sum to 100%, got " + pctSum + "%");
        }

        List<Map.Entry<Long, BigDecimal>> entries = new ArrayList<>(percentages.entrySet());
        Map<Long, BigDecimal> shares = new LinkedHashMap<>();
        BigDecimal runningAmount = BigDecimal.ZERO.setScale(SCALE, ROUNDING);
        for (int i = 0; i < entries.size(); i++) {
            Map.Entry<Long, BigDecimal> e = entries.get(i);
            if (i == entries.size() - 1) {
                shares.put(e.getKey(), money(normalizedTotal.subtract(runningAmount)));
            } else {
                BigDecimal share = normalizedTotal
                        .multiply(e.getValue().setScale(SCALE, ROUNDING))
                        .divide(BigDecimal.valueOf(100), SCALE, ROUNDING);
                shares.put(e.getKey(), share);
                runningAmount = runningAmount.add(share);
            }
        }
        return shares;
    }
}
