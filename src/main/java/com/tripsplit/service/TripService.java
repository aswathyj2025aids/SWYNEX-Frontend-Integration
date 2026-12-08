package com.tripsplit.service;

import com.tripsplit.dto.TripRequest;
import com.tripsplit.entity.Trip;
import com.tripsplit.entity.TripMember;
import com.tripsplit.entity.User;
import com.tripsplit.enums.UserRole;
import com.tripsplit.exception.BadRequestException;
import com.tripsplit.exception.ResourceNotFoundException;
import com.tripsplit.repository.TripMemberRepository;
import com.tripsplit.repository.TripRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TripService {

    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final UserService userService;

    public TripService(TripRepository tripRepository,
                       TripMemberRepository tripMemberRepository,
                       UserService userService) {
        this.tripRepository = tripRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.userService = userService;
    }

    private void validateDates(TripRequest req) {
        if (req.getEndDate().isBefore(req.getStartDate())) {
            throw new BadRequestException("End date cannot be before start date");
        }
    }

    @Transactional
    public Trip createTrip(TripRequest req, User creator) {
        validateDates(req);
        Trip trip = new Trip();
        trip.setTripName(req.getTripName().trim());
        trip.setDestination(req.getDestination().trim());
        trip.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        trip.setStartDate(req.getStartDate());
        trip.setEndDate(req.getEndDate());
        trip.setCreatedBy(creator);
        Trip savedTrip = tripRepository.save(trip);

        TripMember ownerMember = new TripMember();
        ownerMember.setTrip(savedTrip);
        ownerMember.setUser(creator);
        tripMemberRepository.save(ownerMember);

        return savedTrip;
    }

    public List<Trip> getMyTrips(User currentUser) {
        return tripRepository.findAllAccessibleByUserId(currentUser.getId());
    }

    public List<Trip> searchTrips(User currentUser, String query) {
        if (query == null || query.isBlank()) {
            return getMyTrips(currentUser);
        }
        return tripRepository.searchAccessibleTrips(currentUser.getId(), query.trim());
    }

    public Trip getTripForMember(Long tripId, User currentUser) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with ID: " + tripId));
        if (!isMemberOrAdmin(trip, currentUser)) {
            throw new AccessDeniedException("You are not a member of this trip");
        }
        return trip;
    }

    public void assertOwnerOrAdmin(Trip trip, User currentUser) {
        boolean isOwner = trip.getCreatedBy().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("Only the trip owner can perform this action");
        }
    }

    public boolean isMemberOrAdmin(Trip trip, User currentUser) {
        if (currentUser.getRole() == UserRole.ADMIN) return true;
        if (trip.getCreatedBy().getId().equals(currentUser.getId())) return true;
        return tripMemberRepository.existsByTripIdAndUserId(trip.getId(), currentUser.getId());
    }

    @Transactional
    public Trip updateTrip(Long tripId, TripRequest req, User currentUser) {
        validateDates(req);
        Trip trip = getTripForMember(tripId, currentUser);
        assertOwnerOrAdmin(trip, currentUser);
        trip.setTripName(req.getTripName().trim());
        trip.setDestination(req.getDestination().trim());
        trip.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        trip.setStartDate(req.getStartDate());
        trip.setEndDate(req.getEndDate());
        return tripRepository.save(trip);
    }

    @Transactional
    public void deleteTrip(Long tripId, User currentUser) {
        Trip trip = getTripForMember(tripId, currentUser);
        assertOwnerOrAdmin(trip, currentUser);
        tripRepository.delete(trip);
    }

    @Transactional
    public TripMember addMemberByEmailOrId(Long tripId, Long memberUserId, String memberEmail, User currentUser) {
        Trip trip = getTripForMember(tripId, currentUser);
        assertOwnerOrAdmin(trip, currentUser);

        User targetUser;
        if (memberUserId != null) {
            targetUser = userService.getById(memberUserId);
        } else if (memberEmail != null && !memberEmail.isBlank()) {
            targetUser = userService.getByEmail(memberEmail);
        } else {
            throw new BadRequestException("Provide either userId or email to add a trip member");
        }

        if (tripMemberRepository.existsByTripIdAndUserId(tripId, targetUser.getId())) {
            throw new BadRequestException("User is already a member of this trip");
        }

        TripMember tm = new TripMember();
        tm.setTrip(trip);
        tm.setUser(targetUser);
        return tripMemberRepository.save(tm);
    }

    public List<TripMember> getTripMembers(Long tripId, User currentUser) {
        getTripForMember(tripId, currentUser);
        return tripMemberRepository.findByTripId(tripId);
    }

    @Transactional
    public void removeMember(Long tripId, Long memberUserId, User currentUser) {
        Trip trip = getTripForMember(tripId, currentUser);
        assertOwnerOrAdmin(trip, currentUser);
        if (trip.getCreatedBy().getId().equals(memberUserId)) {
            throw new BadRequestException("Trip owner cannot be removed from the trip");
        }
        TripMember member = tripMemberRepository.findByTripIdAndUserId(tripId, memberUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found in trip"));
        tripMemberRepository.delete(member);
    }
}
