package com.tripsplit.repository;

import com.tripsplit.entity.Trip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface TripRepository extends JpaRepository<Trip, Long> {

    @Query("SELECT DISTINCT t FROM Trip t LEFT JOIN t.members m WHERE t.createdBy.id = :userId OR m.user.id = :userId ORDER BY t.createdAt DESC")
    List<Trip> findAllAccessibleByUserId(@Param("userId") Long userId);

    @Query("SELECT DISTINCT t FROM Trip t LEFT JOIN t.members m WHERE (t.createdBy.id = :userId OR m.user.id = :userId) " +
           "AND (LOWER(t.tripName) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(t.destination) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY t.createdAt DESC")
    List<Trip> searchAccessibleTrips(@Param("userId") Long userId, @Param("q") String query);
}
