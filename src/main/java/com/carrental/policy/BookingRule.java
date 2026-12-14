package com.carrental.policy;

import com.carrental.domain.RentalPeriod;
import com.carrental.exception.BookingRuleViolationException;

import java.time.LocalDateTime;

/**
 * One business rule a booking request must meet before availability is checked.
 *
 * <p>Rules are separate classes injected into the service, so a new rule is a new
 * class, not an edit to {@code reserve()} (open/closed). Checks that make an object
 * valid at all (not null, days &gt;= 1) stay in the domain constructors instead.
 */
public interface BookingRule {

    /** @throws BookingRuleViolationException if the request breaks this rule */
    void check(RentalPeriod requested, LocalDateTime now);
}
