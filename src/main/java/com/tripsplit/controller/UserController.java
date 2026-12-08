package com.tripsplit.controller;

import com.tripsplit.dto.ApiResponse;
import com.tripsplit.entity.User;
import com.tripsplit.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public String profilePage(Model model) {
        User current = userService.getCurrentUser();
        model.addAttribute("user", current);
        model.addAttribute("activePage", "profile");
        return "profile";
    }

    @PostMapping("/profile")
    public String updateProfileForm(@RequestParam String fullName,
                                    @RequestParam(required = false) String phone,
                                    Model model) {
        User current = userService.getCurrentUser();
        User updated = userService.updateProfile(current.getId(), fullName, phone);
        model.addAttribute("user", updated);
        model.addAttribute("successMessage", "Profile updated successfully");
        model.addAttribute("activePage", "profile");
        return "profile";
    }

    @GetMapping("/api/users/profile")
    @ResponseBody
    public ResponseEntity<ApiResponse<Map<String, Object>>> getProfile() {
        User u = userService.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.ok("Profile fetched", Map.of(
                "id", u.getId(),
                "fullName", u.getFullName(),
                "email", u.getEmail(),
                "phone", u.getPhone() != null ? u.getPhone() : "",
                "role", u.getRole().name()
        )));
    }

    @PutMapping("/api/users/profile")
    @ResponseBody
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateProfile(@RequestBody Map<String, String> payload) {
        User current = userService.getCurrentUser();
        User updated = userService.updateProfile(current.getId(), payload.get("fullName"), payload.get("phone"));
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", Map.of(
                "id", updated.getId(),
                "fullName", updated.getFullName(),
                "email", updated.getEmail(),
                "phone", updated.getPhone() != null ? updated.getPhone() : ""
        )));
    }
}
