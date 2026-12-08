package com.tripsplit.dto;

import com.tripsplit.enums.ExpenseCategory;
import com.tripsplit.enums.SplitType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ExpenseResponse {
    private Long id;
    private Long tripId;
    private String description;
    private BigDecimal amount;
    private ExpenseCategory category;
    private Long paidById;
    private String paidByName;
    private LocalDate expenseDate;
    private SplitType splitType;
    private List<SplitDetail> splits;

    public static class SplitDetail {
        private Long userId;
        private String userName;
        private BigDecimal shareAmount;
        private BigDecimal sharePercentage;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getUserName() { return userName; }
        public void setUserName(String userName) { this.userName = userName; }
        public BigDecimal getShareAmount() { return shareAmount; }
        public void setShareAmount(BigDecimal shareAmount) { this.shareAmount = shareAmount; }
        public BigDecimal getSharePercentage() { return sharePercentage; }
        public void setSharePercentage(BigDecimal sharePercentage) { this.sharePercentage = sharePercentage; }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTripId() { return tripId; }
    public void setTripId(Long tripId) { this.tripId = tripId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public ExpenseCategory getCategory() { return category; }
    public void setCategory(ExpenseCategory category) { this.category = category; }
    public Long getPaidById() { return paidById; }
    public void setPaidById(Long paidById) { this.paidById = paidById; }
    public String getPaidByName() { return paidByName; }
    public void setPaidByName(String paidByName) { this.paidByName = paidByName; }
    public LocalDate getExpenseDate() { return expenseDate; }
    public void setExpenseDate(LocalDate expenseDate) { this.expenseDate = expenseDate; }
    public SplitType getSplitType() { return splitType; }
    public void setSplitType(SplitType splitType) { this.splitType = splitType; }
    public List<SplitDetail> getSplits() { return splits; }
    public void setSplits(List<SplitDetail> splits) { this.splits = splits; }
}
