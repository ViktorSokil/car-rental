package com.carrental.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RentalPeriodTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2027, 1, 10, 10, 0);

    @Test
    void endIsStartPlusDays() {
        RentalPeriod period = RentalPeriod.ofDays(T0, 3);

        assertThat(period.start()).isEqualTo(T0);
        assertThat(period.end()).isEqualTo(T0.plusDays(3));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -10})
    void rejectsNonPositiveDays(int days) {
        assertThatThrownBy(() -> RentalPeriod.ofDays(T0, days))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void backToBackPeriodsDoNotOverlap() {
        RentalPeriod first = RentalPeriod.ofDays(T0, 2);
        RentalPeriod second = RentalPeriod.ofDays(first.end(), 2);

        assertThat(first.overlaps(second)).isFalse();
        assertThat(second.overlaps(first)).isFalse();
    }

    @Test
    void partiallyOverlappingPeriodsOverlap() {
        RentalPeriod first = RentalPeriod.ofDays(T0, 3);
        RentalPeriod second = RentalPeriod.ofDays(T0.plusDays(2), 3);

        assertThat(first.overlaps(second)).isTrue();
        assertThat(second.overlaps(first)).isTrue();
    }

    @Test
    void containsStartButNotEnd() {
        RentalPeriod period = RentalPeriod.ofDays(T0, 2);

        assertThat(period.contains(T0)).isTrue();
        assertThat(period.contains(T0.plusDays(1))).isTrue();
        assertThat(period.contains(period.end())).isFalse();
        assertThat(period.contains(T0.minusMinutes(1))).isFalse();
    }
}
