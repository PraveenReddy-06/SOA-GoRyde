package com.goryde.ride.service;

import com.goryde.ride.model.RideStatus;
import com.goryde.ride.repository.RideRepository;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@Slf4j
public class ScheduledRideDispatcher {
    private final RideRepository repository;
    private final DriverMatchingService matching;
    private final TransactionTemplate transactions;

    public ScheduledRideDispatcher(RideRepository repository, DriverMatchingService matching,
                                   TransactionTemplate transactions) {
        this.repository = repository;
        this.matching = matching;
        this.transactions = transactions;
    }

    @Scheduled(fixedDelayString = "${ride.dispatch-interval-ms:30000}")
    public void dispatchDueRides() {
        Instant now = Instant.now();
        for (Long id : repository.findDueIds(RideStatus.REQUESTED, now)) {
            try {
                transactions.executeWithoutResult(transaction -> repository.findForUpdate(id)
                        .filter(ride -> ride.getStatus() == RideStatus.REQUESTED)
                        .filter(ride -> ride.getScheduledPickupAt() != null && !ride.getScheduledPickupAt().isAfter(now))
                        .ifPresent(ride -> {
                            if (matching.matchAndAssign(ride).status() == RideStatus.SEARCHING_DRIVER) {
                                // Keep the reservation eligible for the next matching attempt.
                                ride.setStatus(RideStatus.REQUESTED);
                            }
                        }));
            } catch (RuntimeException failure) {
                log.warn("Dispatch failed for scheduled ride {}", id, failure);
            }
        }
    }
}
