package com.carrental.domain;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A half-open time interval {@code [start, end)}.
 *
 * <p>Half-open means the end instant is not part of the period, so a car returned at 10:00
 * can be picked up again at 10:00 by the next customer without a conflict.
 */
public record RentalPeriod(LocalDateTime start, LocalDateTime end) {

    public RentalPeriod {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("end must be after start: " + start + " / " + end);
        }
    }

    public static RentalPeriod ofDays(LocalDateTime start, int days) {
        Objects.requireNonNull(start, "start");
        if (days < 1) {
            throw new IllegalArgumentException("days must be >= 1, was " + days);
        }
        return new RentalPeriod(start, start.plusDays(days));
    }

    public boolean overlaps(RentalPeriod other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    /** True if the moment is inside {@code [start, end)}: the start counts, the end does not. */
    public boolean contains(LocalDateTime moment) {
        return !moment.isBefore(start) && moment.isBefore(end);
    }
}
