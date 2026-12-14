package com.carrental.policy;

import com.carrental.domain.RentalPeriod;
import com.carrental.exception.BookingRuleViolationException;

import java.time.LocalDateTime;

/** A booking cannot start before now. A start exactly at now is allowed. */
public final class StartNotInPast implements BookingRule {

    @Override
    public void check(RentalPeriod requested, LocalDateTime now) {
        if (requested.start().isBefore(now)) {
            throw new BookingRuleViolationException(
                    "Start " + requested.start() + " is in the past (now " + now + ")");
        }
    }
}
