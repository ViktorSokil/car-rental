package com.carrental.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * A booking of one car of a given {@link CarType} for a {@link RentalPeriod}.
 *
 * <p>It holds a type, not a specific car: a concrete car is assigned at pickup.
 * Pinning a car at booking time fragments the fleet and can reject a booking even
 * when a car of that type is free at every moment of the request.
 *
 * <p>Immutable; a status change returns a new instance.
 */
public record Reservation(UUID id, String customerId, CarType carType, RentalPeriod period,
                          ReservationStatus status) {

    public Reservation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(carType, "carType");
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(status, "status");
        if (customerId.isBlank()) {
            throw new IllegalArgumentException("customerId must not be blank");
        }
    }

    public static Reservation newActive(String customerId, CarType carType, RentalPeriod period) {
        return new Reservation(UUID.randomUUID(), customerId, carType, period, ReservationStatus.ACTIVE);
    }

    public Reservation withStatus(ReservationStatus newStatus) {
        return new Reservation(id, customerId, carType, period, newStatus);
    }

    public boolean isActive() {
        return status == ReservationStatus.ACTIVE;
    }
}
