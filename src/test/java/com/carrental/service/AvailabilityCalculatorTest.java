package com.carrental.service;

import com.carrental.domain.RentalPeriod;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class AvailabilityCalculatorTest {

    private static final LocalDateTime DAY_0 = LocalDateTime.of(2027, 1, 1, 0, 0);

    private final AvailabilityCalculator calculator = new AvailabilityCalculator();

    /** Period from day {@code from} (inclusive) to day {@code to} (exclusive). */
    private static RentalPeriod days(int from, int to) {
        return new RentalPeriod(DAY_0.plusDays(from), DAY_0.plusDays(to));
    }

    @Test
    void twoReservationsThatOverlapTheRequestButNotEachOtherHaveMaxOverlapOne() {
        // The case a naive overlap count gets wrong: A=[1,3), B=[5,7), request=[2,6).
        // Both overlap the request, but never at the same moment.
        List<RentalPeriod> booked = List.of(days(1, 3), days(5, 7));

        assertThat(calculator.maxOverlap(days(2, 6), booked)).isEqualTo(1);
    }

    @Test
    void touchingEndAndStartAreNotConcurrent() {
        // [1,3) ends exactly when [3,5) starts: half-open, so they never share a moment.
        List<RentalPeriod> booked = List.of(days(1, 3), days(3, 5));

        assertThat(calculator.maxOverlap(days(0, 10), booked)).isEqualTo(1);
    }

    static Stream<Arguments> nestedCases() {
        return Stream.of(
                Arguments.of("single", List.of(days(1, 4)), 1),
                Arguments.of("identical x3", List.of(days(1, 4), days(1, 4), days(1, 4)), 3),
                Arguments.of("nested", List.of(days(0, 10), days(2, 8), days(4, 6)), 3),
                Arguments.of("staircase", List.of(days(0, 3), days(2, 5), days(4, 7), days(6, 9)), 2),
                Arguments.of("chain of touching", List.of(days(0, 2), days(2, 4), days(4, 6)), 1)
        );
    }

    @ParameterizedTest(name = "{0} -> max overlap {2}")
    @MethodSource("nestedCases")
    void computesMaxOverlap(String name, List<RentalPeriod> booked, int expectedMaxOverlap) {
        assertThat(calculator.maxOverlap(days(0, 10), booked)).isEqualTo(expectedMaxOverlap);
    }
}
