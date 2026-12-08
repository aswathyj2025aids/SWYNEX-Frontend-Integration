package com.tripsplit.controller;

import com.tripsplit.dto.ApiResponse;
import com.tripsplit.dto.SettlementRequest;
import com.tripsplit.entity.Settlement;
import com.tripsplit.entity.Trip;
import com.tripsplit.entity.TripMember;
import com.tripsplit.entity.User;
import com.tripsplit.service.ExpenseCalculationService;
import com.tripsplit.service.SettlementService;
import com.tripsplit.service.TripService;
import com.tripsplit.service.UserService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Controller
public class SettlementController {

    private final SettlementService settlementService;
    private final TripService tripService;
    private final UserService userService;

    public SettlementController(SettlementService settlementService,
                               TripService tripService,
                               UserService userService) {
        this.settlementService = settlementService;
        this.tripService = tripService;
        this.userService = userService;
    }

    @GetMapping("/trips/{tripId}/settlements")
    public String settlementsPage(@PathVariable Long tripId, Model model) {
        User current = userService.getCurrentUser();
        Trip trip = tripService.getTripForMember(tripId, current);
        List<TripMember> members = tripService.getTripMembers(tripId, current);
        List<ExpenseCalculationService.SettlementSuggestion> suggestions = settlementService.getSuggestions(tripId, current);
        List<Settlement> settlements = settlementService.getSettlements(tripId, current);
        model.addAttribute("trip", trip);
        model.addAttribute("members", members);
        model.addAttribute("suggestions", suggestions);
        model.addAttribute("settlements", settlements);
        model.addAttribute("activePage", "trips");
        return "settlements";
    }

    @PostMapping("/trips/{tripId}/settlements")
    public String recordSettlementForm(@PathVariable Long tripId,
                                       @RequestParam Long paidByUserId,
                                       @RequestParam Long receivedByUserId,
                                       @RequestParam BigDecimal amount,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paymentDate,
                                       Model model) {
        User current = userService.getCurrentUser();
        try {
            SettlementRequest req = new SettlementRequest();
            req.setPaidByUserId(paidByUserId);
            req.setReceivedByUserId(receivedByUserId);
            req.setAmount(amount);
            req.setPaymentDate(paymentDate != null ? paymentDate : LocalDate.now());
            settlementService.recordSettlement(tripId, req, current);
            return "redirect:/trips/" + tripId + "/settlements";
        } catch (Exception ex) {
            model.addAttribute("trip", tripService.getTripForMember(tripId, current));
            model.addAttribute("members", tripService.getTripMembers(tripId, current));
            model.addAttribute("suggestions", settlementService.getSuggestions(tripId, current));
            model.addAttribute("settlements", settlementService.getSettlements(tripId, current));
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("activePage", "trips");
            return "settlements";
        }
    }

    @PostMapping("/settlements/{id}/complete")
    public String completeSettlementForm(@PathVariable Long id) {
        Settlement completed = settlementService.completeSettlement(id, userService.getCurrentUser());
        return "redirect:/trips/" + completed.getTrip().getId() + "/settlements";
    }

    @PostMapping("/settlements/{id}/cancel")
    public String cancelSettlementForm(@PathVariable Long id) {
        Settlement cancelled = settlementService.cancelSettlement(id, userService.getCurrentUser());
        return "redirect:/trips/" + cancelled.getTrip().getId() + "/settlements";
    }

    @GetMapping("/api/trips/{tripId}/settlements/suggestions")
    @ResponseBody
    public ResponseEntity<ApiResponse<List<ExpenseCalculationService.SettlementSuggestion>>> apiSuggestions(@PathVariable Long tripId) {
        return ResponseEntity.ok(ApiResponse.ok("Settlement suggestions generated", settlementService.getSuggestions(tripId, userService.getCurrentUser())));
    }

    @PostMapping("/api/trips/{tripId}/settlements")
    @ResponseBody
    public ResponseEntity<ApiResponse<Map<String, Object>>> apiRecordSettlement(@PathVariable Long tripId,
                                                                               @Valid @RequestBody SettlementRequest req) {
        Settlement s = settlementService.recordSettlement(tripId, req, userService.getCurrentUser());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Settlement recorded", Map.of("id", s.getId(), "amount", s.getAmount(), "status", s.getStatus().name())));
    }

    @GetMapping("/api/trips/{tripId}/settlements")
    @ResponseBody
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> apiGetSettlements(@PathVariable Long tripId) {
        List<Map<String, Object>> list = settlementService.getSettlements(tripId, userService.getCurrentUser()).stream()
                .map(s -> Map.<String, Object>of(
                        "id", s.getId(),
                        "paidById", s.getPaidBy().getId(),
                        "paidByName", s.getPaidBy().getFullName(),
                        "receivedById", s.getReceivedBy().getId(),
                        "receivedByName", s.getReceivedBy().getFullName(),
                        "amount", s.getAmount(),
                        "status", s.getStatus().name()
                )).toList();
        return ResponseEntity.ok(ApiResponse.ok("Settlements fetched", list));
    }

    @PatchMapping("/api/settlements/{id}/complete")
    @ResponseBody
    public ResponseEntity<ApiResponse<Map<String, Object>>> apiCompleteSettlement(@PathVariable Long id) {
        Settlement s = settlementService.completeSettlement(id, userService.getCurrentUser());
        return ResponseEntity.ok(ApiResponse.ok("Settlement marked completed", Map.of("id", s.getId(), "status", s.getStatus().name())));
    }
}
