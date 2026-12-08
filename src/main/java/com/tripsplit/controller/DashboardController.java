package com.tripsplit.controller;

import com.tripsplit.dto.ApiResponse;
import com.tripsplit.entity.User;
import com.tripsplit.service.DashboardService;
import com.tripsplit.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
public class DashboardController {

    private final DashboardService dashboardService;
    private final UserService userService;

    public DashboardController(DashboardService dashboardService, UserService userService) {
        this.dashboardService = dashboardService;
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public String dashboardPage(Model model) {
        User current = userService.getCurrentUser();
        Map<String, Object> summary = dashboardService.getDashboardSummary(current);
        model.addAllAttributes(summary);
        model.addAttribute("currentUser", current);
        model.addAttribute("activePage", "dashboard");
        return "dashboard";
    }

    @GetMapping("/api/dashboard")
    @ResponseBody
    public ResponseEntity<ApiResponse<Map<String, Object>>> apiDashboard() {
        return ResponseEntity.ok(ApiResponse.ok("Dashboard summary", dashboardService.getDashboardSummary(userService.getCurrentUser())));
    }

    @GetMapping("/api/dashboard/trips")
    @ResponseBody
    public ResponseEntity<ApiResponse<Object>> apiDashboardTrips() {
        Map<String, Object> summary = dashboardService.getDashboardSummary(userService.getCurrentUser());
        return ResponseEntity.ok(ApiResponse.ok("Dashboard trips", summary.get("tripSummaries")));
    }

    @GetMapping("/api/dashboard/expenses")
    @ResponseBody
    public ResponseEntity<ApiResponse<Object>> apiDashboardExpenses() {
        Map<String, Object> summary = dashboardService.getDashboardSummary(userService.getCurrentUser());
        return ResponseEntity.ok(ApiResponse.ok("Dashboard expenses", summary.get("recentExpenses")));
    }
}
