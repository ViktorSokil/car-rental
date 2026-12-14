package com.carrental.policy;

import com.carrental.domain.RentalPeriod;
import com.carrental.exception.BookingRuleViolationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StartNotInPastTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 1, 8, 0);

    private final BookingRule rule = new StartNotInPast();

    @Test
    void rejectsStartBeforeNow() {
        assertThatThrownBy(() -> rule.check(RentalPeriod.ofDays(NOW.minusMinutes(1), 1), NOW))
                .isInstanceOf(BookingRuleViolationException.class)
                .hasMessageContaining("past");
    }

    @Test
    void acceptsStartExactlyNow() {
        assertThatCode(() -> rule.check(RentalPeriod.ofDays(NOW, 1), NOW)).doesNotThrowAnyException();
    }
}
