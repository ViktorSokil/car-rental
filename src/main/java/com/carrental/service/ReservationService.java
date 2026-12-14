package com.carrental.service;

import com.carrental.domain.CarType;
import com.carrental.domain.Reservation;
import com.carrental.exception.BookingRuleViolationException;
import com.carrental.exception.NoAvailabilityException;
import com.carrental.exception.ReservationNotFoundException;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Booking use cases. Callers depend on this interface, so the implementation
 * (in-memory locks today, a database transaction later) can be swapped.
 */
public interface ReservationService {

    /**
     * Reserves one car of {@code carType} from {@code start} for {@code days} days.
     *
     * @throws NoAvailabilityException  if all cars of the type are booked at some moment of the period
     * @throws BookingRuleViolationException if the request breaks a booking rule (e.g. start in the past)
     * @throws IllegalArgumentException if days &lt; 1 or the customer is blank
     */
    Reservation reserve(String customerId, CarType carType, LocalDateTime start, int days);

    /**
     * Cancels a reservation and frees its capacity at once. Cancelling an already
     * cancelled reservation is a no-op (safe for client retries).
     *
     * @throws ReservationNotFoundException if no reservation has this id
     */
    Reservation cancel(UUID reservationId);

}
