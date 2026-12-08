package com.tripsplit.controller;

import com.tripsplit.dto.ApiResponse;
import com.tripsplit.dto.TripRequest;
import com.tripsplit.entity.Trip;
import com.tripsplit.entity.TripMember;
import com.tripsplit.entity.User;
import com.tripsplit.service.TripService;
import com.tripsplit.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
public class TripController {

    private final TripService tripService;
    private final UserService userService;

    public TripController(TripService tripService, UserService userService) {
        this.tripService = tripService;
        this.userService = userService;
    }

    @GetMapping("/trips")
    public String tripsPage(@RequestParam(required = false) String q, Model model) {
        User current = userService.getCurrentUser();
        model.addAttribute("trips", tripService.searchTrips(current, q));
        model.addAttribute("q", q);
        model.addAttribute("activePage", "trips");
        return "trips";
    }

    @GetMapping("/trips/create")
    public String createTripPage(Model model) {
        model.addAttribute("tripRequest", new TripRequest());
        model.addAttribute("activePage", "create-trip");
        return "create-trip";
    }

    @PostMapping("/trips/create")
    public String createTripForm(@ModelAttribute TripRequest req, Model model) {
        try {
            Trip created = tripService.createTrip(req, userService.getCurrentUser());
            return "redirect:/trips/" + created.getId();
        } catch (Exception ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("tripRequest", req);
            model.addAttribute("activePage", "create-trip");
            return "create-trip";
        }
    }

    @GetMapping("/trips/{id}")
    public String tripDetailsPage(@PathVariable Long id, Model model) {
        User current = userService.getCurrentUser();
        Trip trip = tripService.getTripForMember(id, current);
        List<TripMember> members = tripService.getTripMembers(id, current);
        model.addAttribute("trip", trip);
        model.addAttribute("members", members);
        model.addAttribute("currentUser", current);
        model.addAttribute("activePage", "trips");
        return "trip-details";
    }

    @GetMapping("/trips/{id}/add-friends")
    public String addFriendsPage(@PathVariable Long id, Model model) {
        User current = userService.getCurrentUser();
        Trip trip = tripService.getTripForMember(id, current);
        model.addAttribute("trip", trip);
        model.addAttribute("members", tripService.getTripMembers(id, current));
        model.addAttribute("activePage", "trips");
        return "add-friends";
    }

    @PostMapping("/trips/{id}/add-friends")
    public String addFriendForm(@PathVariable Long id,
                                @RequestParam(required = false) String email,
                                @RequestParam(required = false) Long userId,
                                Model model) {
        User current = userService.getCurrentUser();
        try {
            tripService.addMemberByEmailOrId(id, userId, email, current);
            return "redirect:/trips/" + id + "/add-friends?added=true";
        } catch (Exception ex) {
            model.addAttribute("trip", tripService.getTripForMember(id, current));
            model.addAttribute("members", tripService.getTripMembers(id, current));
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("activePage", "trips");
            return "add-friends";
        }
    }

    @PostMapping("/api/trips")
    @ResponseBody
    public ResponseEntity<ApiResponse<Map<String, Object>>> apiCreateTrip(@Valid @RequestBody TripRequest req) {
        Trip t = tripService.createTrip(req, userService.getCurrentUser());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Trip created", Map.of("id", t.getId(), "tripName", t.getTripName(), "destination", t.getDestination())));
    }

    @GetMapping("/api/trips")
    @ResponseBody
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> apiGetTrips(@RequestParam(required = false) String q) {
        List<Map<String, Object>> list = tripService.searchTrips(userService.getCurrentUser(), q).stream()
                .map(t -> Map.<String, Object>of(
                        "id", t.getId(),
                        "tripName", t.getTripName(),
                        "destination", t.getDestination(),
                        "startDate", t.getStartDate().toString(),
                        "endDate", t.getEndDate().toString()
                )).toList();
        return ResponseEntity.ok(ApiResponse.ok("Trips fetched", list));
    }

    @GetMapping("/api/trips/{id}")
    @ResponseBody
    public ResponseEntity<ApiResponse<Map<String, Object>>> apiGetTrip(@PathVariable Long id) {
        Trip t = tripService.getTripForMember(id, userService.getCurrentUser());
        return ResponseEntity.ok(ApiResponse.ok("Trip fetched", Map.of(
                "id", t.getId(),
                "tripName", t.getTripName(),
                "destination", t.getDestination(),
                "description", t.getDescription() != null ? t.getDescription() : "",
                "startDate", t.getStartDate().toString(),
                "endDate", t.getEndDate().toString(),
                "createdById", t.getCreatedBy().getId()
        )));
    }

    @PutMapping("/api/trips/{id}")
    @ResponseBody
    public ResponseEntity<ApiResponse<Map<String, Object>>> apiUpdateTrip(@PathVariable Long id, @Valid @RequestBody TripRequest req) {
        Trip t = tripService.updateTrip(id, req, userService.getCurrentUser());
        return ResponseEntity.ok(ApiResponse.ok("Trip updated", Map.of("id", t.getId(), "tripName", t.getTripName())));
    }

    @DeleteMapping("/api/trips/{id}")
    @ResponseBody
    public ResponseEntity<ApiResponse<Void>> apiDeleteTrip(@PathVariable Long id) {
        tripService.deleteTrip(id, userService.getCurrentUser());
        return ResponseEntity.ok(ApiResponse.ok("Trip deleted", null));
    }

    @PostMapping("/api/trips/{id}/members")
    @ResponseBody
    public ResponseEntity<ApiResponse<Map<String, Object>>> apiAddMember(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        Long userId = payload.get("userId") != null ? Long.valueOf(payload.get("userId").toString()) : null;
        String email = payload.get("email") != null ? payload.get("email").toString() : null;
        TripMember tm = tripService.addMemberByEmailOrId(id, userId, email, userService.getCurrentUser());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Member added", Map.of("memberId", tm.getId(), "userId", tm.getUser().getId(), "fullName", tm.getUser().getFullName())));
    }

    @GetMapping("/api/trips/{id}/members")
    @ResponseBody
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> apiGetMembers(@PathVariable Long id) {
        List<Map<String, Object>> members = tripService.getTripMembers(id, userService.getCurrentUser()).stream()
                .map(m -> Map.<String, Object>of("userId", m.getUser().getId(), "fullName", m.getUser().getFullName(), "email", m.getUser().getEmail()))
                .toList();
        return ResponseEntity.ok(ApiResponse.ok("Members fetched", members));
    }

    @DeleteMapping("/api/trips/{id}/members/{userId}")
    @ResponseBody
    public ResponseEntity<ApiResponse<Void>> apiRemoveMember(@PathVariable Long id, @PathVariable Long userId) {
        tripService.removeMember(id, userId, userService.getCurrentUser());
        return ResponseEntity.ok(ApiResponse.ok("Member removed", null));
    }
}
