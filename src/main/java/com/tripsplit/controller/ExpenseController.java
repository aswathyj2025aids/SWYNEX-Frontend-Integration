package com.tripsplit.controller;

import com.tripsplit.dto.ApiResponse;
import com.tripsplit.dto.ExpenseRequest;
import com.tripsplit.dto.ExpenseResponse;
import com.tripsplit.entity.Trip;
import com.tripsplit.entity.User;
import com.tripsplit.enums.ExpenseCategory;
import com.tripsplit.enums.SplitType;
import com.tripsplit.service.ExpenseCalculationService;
import com.tripsplit.service.ExpenseService;
import com.tripsplit.service.SettlementService;
import com.tripsplit.service.TripService;
import com.tripsplit.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class ExpenseController {

    private final ExpenseService expenseService;
    private final TripService tripService;
    private final UserService userService;
    private final SettlementService settlementService;
    private final ExpenseCalculationService calculationService;

    public ExpenseController(ExpenseService expenseService,
                             TripService tripService,
                             UserService userService,
                             SettlementService settlementService,
                             ExpenseCalculationService calculationService) {
        this.expenseService = expenseService;
        this.tripService = tripService;
        this.userService = userService;
        this.settlementService = settlementService;
        this.calculationService = calculationService;
    }

    @GetMapping("/trips/{tripId}/expenses/add")
    public String addExpensePage(@PathVariable Long tripId, Model model) {
        User current = userService.getCurrentUser();
        Trip trip = tripService.getTripForMember(tripId, current);
        model.addAttribute("trip", trip);
        model.addAttribute("members", tripService.getTripMembers(tripId, current));
        model.addAttribute("categories", ExpenseCategory.values());
        model.addAttribute("splitTypes", SplitType.values());
        model.addAttribute("activePage", "trips");
        return "add-expense";
    }

    @PostMapping("/trips/{tripId}/expenses/add")
    public String addExpenseForm(@PathVariable Long tripId,
                                 @RequestParam String description,
                                 @RequestParam BigDecimal amount,
                                 @RequestParam ExpenseCategory category,
                                 @RequestParam Long paidByUserId,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expenseDate,
                                 @RequestParam SplitType splitType,
                                 @RequestParam Map<String, String> allParams,
                                 Model model) {
        User current = userService.getCurrentUser();
        try {
            ExpenseRequest req = new ExpenseRequest();
            req.setDescription(description);
            req.setAmount(amount);
            req.setCategory(category);
            req.setPaidByUserId(paidByUserId);
            req.setExpenseDate(expenseDate);
            req.setSplitType(splitType);

            Map<Long, BigDecimal> splitMap = new LinkedHashMap<>();
            for (Map.Entry<String, String> e : allParams.entrySet()) {
                if (e.getKey().startsWith("split_") && e.getValue() != null && !e.getValue().isBlank()) {
                    Long uid = Long.valueOf(e.getKey().substring("split_".length()));
                    splitMap.put(uid, new BigDecimal(e.getValue()));
                }
            }
            if (!splitMap.isEmpty()) {
                req.setSplits(splitMap);
            }

            expenseService.createExpense(tripId, req, current);
            return "redirect:/trips/" + tripId + "/expenses";
        } catch (Exception ex) {
            model.addAttribute("trip", tripService.getTripForMember(tripId, current));
            model.addAttribute("members", tripService.getTripMembers(tripId, current));
            model.addAttribute("categories", ExpenseCategory.values());
            model.addAttribute("splitTypes", SplitType.values());
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("activePage", "trips");
            return "add-expense";
        }
    }

    @GetMapping("/trips/{tripId}/expenses")
    public String expenseHistoryPage(@PathVariable Long tripId, Model model) {
        User current = userService.getCurrentUser();
        Trip trip = tripService.getTripForMember(tripId, current);
        List<ExpenseResponse> expenses = expenseService.getTripExpenses(tripId, current);
        model.addAttribute("trip", trip);
        model.addAttribute("expenses", expenses);
        model.addAttribute("activePage", "trips");
        return "expense-history";
    }

    @GetMapping("/expenses/{id}/split")
    public String splitExpensePage(@PathVariable Long id, Model model) {
        User current = userService.getCurrentUser();
        ExpenseResponse expense = expenseService.getExpenseById(id, current);
        Trip trip = tripService.getTripForMember(expense.getTripId(), current);
        model.addAttribute("expense", expense);
        model.addAttribute("trip", trip);
        model.addAttribute("members", tripService.getTripMembers(trip.getId(), current));
        model.addAttribute("splitTypes", SplitType.values());
        model.addAttribute("activePage", "trips");
        return "split-expense";
    }

    @PostMapping("/expenses/{id}/split")
    public String applySplitForm(@PathVariable Long id,
                                 @RequestParam SplitType splitType,
                                 @RequestParam Map<String, String> allParams,
                                 Model model) {
        User current = userService.getCurrentUser();
        ExpenseResponse expense = expenseService.getExpenseById(id, current);
        try {
            Map<Long, BigDecimal> splitMap = new LinkedHashMap<>();
            for (Map.Entry<String, String> e : allParams.entrySet()) {
                if (e.getKey().startsWith("split_") && e.getValue() != null && !e.getValue().isBlank()) {
                    Long uid = Long.valueOf(e.getKey().substring("split_".length()));
                    splitMap.put(uid, new BigDecimal(e.getValue()));
                }
            }
            expenseService.applySplit(id, splitType, splitMap, current);
            return "redirect:/trips/" + expense.getTripId() + "/expenses";
        } catch (Exception ex) {
            model.addAttribute("expense", expense);
            model.addAttribute("trip", tripService.getTripForMember(expense.getTripId(), current));
            model.addAttribute("members", tripService.getTripMembers(expense.getTripId(), current));
            model.addAttribute("splitTypes", SplitType.values());
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("activePage", "trips");
            return "split-expense";
        }
    }

    @GetMapping("/trips/{tripId}/balances")
    public String balancesPage(@PathVariable Long tripId, Model model) {
        User current = userService.getCurrentUser();
        Trip trip = tripService.getTripForMember(tripId, current);
        List<ExpenseCalculationService.MemberBalance> balances = settlementService.getBalances(tripId, current);
        List<ExpenseCalculationService.SettlementSuggestion> suggestions = calculationService.generateSuggestions(balances);
        model.addAttribute("trip", trip);
        model.addAttribute("balances", balances);
        model.addAttribute("suggestions", suggestions);
        model.addAttribute("activePage", "trips");
        return "balances";
    }

    @PostMapping("/api/trips/{tripId}/expenses")
    @ResponseBody
    public ResponseEntity<ApiResponse<ExpenseResponse>> apiCreateExpense(@PathVariable Long tripId,
                                                                        @Valid @RequestBody ExpenseRequest req) {
        ExpenseResponse resp = expenseService.createExpense(tripId, req, userService.getCurrentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Expense added", resp));
    }

    @GetMapping("/api/trips/{tripId}/expenses")
    @ResponseBody
    public ResponseEntity<ApiResponse<List<ExpenseResponse>>> apiGetExpenses(@PathVariable Long tripId) {
        return ResponseEntity.ok(ApiResponse.ok("Expenses fetched", expenseService.getTripExpenses(tripId, userService.getCurrentUser())));
    }

    @GetMapping("/api/expenses/{id}")
    @ResponseBody
    public ResponseEntity<ApiResponse<ExpenseResponse>> apiGetExpense(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Expense fetched", expenseService.getExpenseById(id, userService.getCurrentUser())));
    }

    @PutMapping("/api/expenses/{id}")
    @ResponseBody
    public ResponseEntity<ApiResponse<ExpenseResponse>> apiUpdateExpense(@PathVariable Long id,
                                                                        @Valid @RequestBody ExpenseRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Expense updated", expenseService.updateExpense(id, req, userService.getCurrentUser())));
    }

    @DeleteMapping("/api/expenses/{id}")
    @ResponseBody
    public ResponseEntity<ApiResponse<Void>> apiDeleteExpense(@PathVariable Long id) {
        expenseService.deleteExpense(id, userService.getCurrentUser());
        return ResponseEntity.ok(ApiResponse.ok("Expense deleted", null));
    }

    @GetMapping("/api/trips/{tripId}/expenses/search")
    @ResponseBody
    public ResponseEntity<ApiResponse<Page<ExpenseResponse>>> apiSearchExpenses(
            @PathVariable Long tripId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ExpenseCategory category,
            @RequestParam(required = false) Long paidById,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "expenseDate") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {
        Sort sort = direction.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Page<ExpenseResponse> result = expenseService.searchExpenses(
                tripId, keyword, category, paidById, startDate, endDate, PageRequest.of(page, size, sort), userService.getCurrentUser()
        );
        return ResponseEntity.ok(ApiResponse.ok("Expenses search completed", result));
    }

    @PostMapping("/api/expenses/{id}/split")
    @ResponseBody
    public ResponseEntity<ApiResponse<ExpenseResponse>> apiSplitExpense(@PathVariable Long id,
                                                                      @RequestBody Map<String, Object> payload) {
        SplitType splitType = SplitType.valueOf(payload.get("splitType").toString());
        Map<Long, BigDecimal> splitMap = new LinkedHashMap<>();
        if (payload.get("splits") instanceof Map<?, ?> rawMap) {
            for (Map.Entry<?, ?> e : rawMap.entrySet()) {
                splitMap.put(Long.valueOf(e.getKey().toString()), new BigDecimal(e.getValue().toString()));
            }
        }
        return ResponseEntity.ok(ApiResponse.ok("Expense split applied", expenseService.applySplit(id, splitType, splitMap, userService.getCurrentUser())));
    }

    @GetMapping("/api/trips/{tripId}/balances")
    @ResponseBody
    public ResponseEntity<ApiResponse<List<ExpenseCalculationService.MemberBalance>>> apiGetBalances(@PathVariable Long tripId) {
        return ResponseEntity.ok(ApiResponse.ok("Balances calculated", settlementService.getBalances(tripId, userService.getCurrentUser())));
    }

    @GetMapping("/api/trips/{tripId}/expense-summary")
    @ResponseBody
    public ResponseEntity<ApiResponse<Map<String, Object>>> apiExpenseSummary(@PathVariable Long tripId) {
        User current = userService.getCurrentUser();
        Trip trip = tripService.getTripForMember(tripId, current);
        List<ExpenseResponse> expenses = expenseService.getTripExpenses(tripId, current);
        BigDecimal total = expenses.stream().map(ExpenseResponse::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return ResponseEntity.ok(ApiResponse.ok("Expense summary", Map.of(
                "tripId", trip.getId(),
                "tripName", trip.getTripName(),
                "expenseCount", expenses.size(),
                "totalExpenses", total,
                "balances", settlementService.getBalances(tripId, current)
        )));
    }
}
