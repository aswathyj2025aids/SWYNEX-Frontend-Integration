package com.tripsplit.controller;

import com.tripsplit.dto.ApiResponse;
import com.tripsplit.dto.LoginRequest;
import com.tripsplit.dto.LoginResponse;
import com.tripsplit.dto.RegisterRequest;
import com.tripsplit.entity.User;
import com.tripsplit.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error,
                            @RequestParam(required = false) String logout,
                            Model model) {
        model.addAttribute("error", error != null);
        model.addAttribute("logout", logout != null);
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("registerRequest", new RegisterRequest());
        return "register";
    }

    @PostMapping("/register")
    public String registerForm(@Valid @ModelAttribute("registerRequest") RegisterRequest req,
                               BindingResult result, Model model) {
        if (result.hasErrors()) {
            return "register";
        }
        try {
            authService.register(req);
            return "redirect:/login?registered=true";
        } catch (Exception ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "register";
        }
    }

    @PostMapping("/api/auth/register")
    @ResponseBody
    public ResponseEntity<ApiResponse<LoginResponse>> apiRegister(@Valid @RequestBody RegisterRequest req) {
        User created = authService.register(req);
        LoginResponse resp = new LoginResponse(created.getId(), created.getFullName(), created.getEmail(),
                created.getRole().name(), "Registration successful");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("User registered", resp));
    }

    @PostMapping("/api/auth/login")
    @ResponseBody
    public ResponseEntity<ApiResponse<LoginResponse>> apiLogin(@Valid @RequestBody LoginRequest req,
                                                              HttpServletRequest request) {
        LoginResponse resp = authService.login(req, request);
        return ResponseEntity.ok(ApiResponse.ok("Login successful", resp));
    }

    @PostMapping("/api/auth/logout")
    @ResponseBody
    public ResponseEntity<ApiResponse<Void>> apiLogout(HttpServletRequest request) {
        authService.logout(request);
        return ResponseEntity.ok(ApiResponse.ok("Logged out successfully", null));
    }
}
