package com.carrental.repository;

import com.carrental.domain.CarType;
import com.carrental.domain.Reservation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Storage port. The service depends only on this interface, so the in-memory
 * implementation can later be replaced by a database one.
 */
public interface ReservationRepository {

    /** Inserts, or replaces the reservation with the same id. */
    Reservation save(Reservation reservation);

    Optional<Reservation> findById(UUID id);

    List<Reservation> findActiveByCarType(CarType carType);
}
