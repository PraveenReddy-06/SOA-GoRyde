package com.goryde.ride.repository;

import com.goryde.ride.model.Ride;
import com.goryde.ride.model.RideStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RideRepository extends JpaRepository<Ride, Long> {
    @Query("select r.id from Ride r where r.status = :status and r.scheduledPickupAt <= :now order by r.scheduledPickupAt, r.id")
    List<Long> findDueIds(@Param("status") RideStatus status, @Param("now") Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Ride r where r.id = :id")
    Optional<Ride> findForUpdate(@Param("id") Long id);

    List<Ride> findByPassengerIdOrderByCreatedAtDesc(Long passengerId);
    List<Ride> findByDriverIdOrderByCreatedAtDesc(Long driverId);
    List<Ride> findByStatus(RideStatus status);
}
