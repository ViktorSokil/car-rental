package com.carrental.service;

import com.carrental.domain.RentalPeriod;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * Computes the maximum number of reservations that are in use at the same moment
 * inside a requested period.
 *
 * <p>Why not just count overlapping reservations? With a fleet of 2, reservations
 * {@code [1,3)} and {@code [5,7)} both overlap a request {@code [2,6)}, but they never
 * use a car at the same time, so only one car is in use at any moment and the request fits.
 * A plain count (2) would reject it wrongly.
 *
 * <p>Algorithm: the number of cars in use only goes up when a reservation starts. So the
 * maximum is reached at some reservation's start (clipped to the request start), and it is
 * enough to check those moments: for each one, count the reservations that contain it.
 * Periods are half-open, so a car returned at 10:00 is free for a pickup at 10:00.
 *
 * <p>O(k²) for k overlapping reservations, which is fine for the bookings of one car type.
 * At larger scale a sweep line (sorted +1/-1 events, O(k log k)) gives the same result.
 *
 * <p>Stateless and pure, so it is safe to share and easy to test on its own.
 */
public final class AvailabilityCalculator {

    public int maxOverlap(RentalPeriod requested, Collection<RentalPeriod> booked) {
        List<RentalPeriod> overlapping = booked.stream()
                .filter(period -> period.overlaps(requested))
                .toList();

        int maxOverlap = 0;
        for (RentalPeriod period : overlapping) {
            LocalDateTime moment = later(period.start(), requested.start());
            int inUse = (int) overlapping.stream().filter(other -> other.contains(moment)).count();
            maxOverlap = Math.max(maxOverlap, inUse);
        }
        return maxOverlap;
    }

    private static LocalDateTime later(LocalDateTime a, LocalDateTime b) {
        return a.isAfter(b) ? a : b;
    }
}
