package com.carrental.service;

import com.carrental.domain.CarType;
import com.carrental.domain.Fleet;
import com.carrental.domain.Reservation;
import com.carrental.domain.ReservationStatus;
import com.carrental.exception.BookingRuleViolationException;
import com.carrental.exception.NoAvailabilityException;
import com.carrental.policy.BookingRule;
import com.carrental.policy.StartNotInPast;
import com.carrental.repository.InMemoryReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Behaviour tests against the real in-memory repository. */
class DefaultReservationServiceTest {

    /** "Now" for every test: 2027-01-01 08:00. */
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 1, 8, 0);
    private static final Clock FIXED = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private static LocalDateTime day(int n) {
        return NOW.plusDays(n).withHour(10);
    }

    private InMemoryReservationRepository repository;
    private ReservationService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryReservationRepository();
        service = new DefaultReservationService(
                new Fleet(Map.of(CarType.SEDAN, 2, CarType.SUV, 1, CarType.VAN, 1)), repository, FIXED);
    }

    @Nested
    class Reserving {

        @ParameterizedTest
        @EnumSource(CarType.class)
        void reservesEveryCarTypeWhenThereIsCapacity(CarType type) {
            Reservation reservation = service.reserve("alice", type, day(1), 3);

            assertThat(reservation.carType()).isEqualTo(type);
            assertThat(reservation.customerId()).isEqualTo("alice");
            assertThat(reservation.period().start()).isEqualTo(day(1));
            assertThat(reservation.period().end()).isEqualTo(day(4));
            assertThat(reservation.status()).isEqualTo(ReservationStatus.ACTIVE);
            assertThat(repository.findById(reservation.id())).contains(reservation);
        }

        @Test
        void rejectsWhenFleetForTypeIsFull() {
            service.reserve("a", CarType.SEDAN, day(1), 3);
            service.reserve("b", CarType.SEDAN, day(2), 3);

            assertThatThrownBy(() -> service.reserve("c", CarType.SEDAN, day(3), 1))
                    .isInstanceOf(NoAvailabilityException.class)
                    .hasMessageContaining("SEDAN");
        }

        @Test
        void fullTypeDoesNotAffectOtherTypes() {
            service.reserve("a", CarType.SUV, day(1), 5);

            assertThat(service.reserve("b", CarType.VAN, day(1), 5)).isNotNull();
            assertThat(service.reserve("c", CarType.SEDAN, day(1), 5)).isNotNull();
        }

        @Test
        void succeedsWhenExistingBookingsOverlapRequestButNotEachOther() {
            // Fleet 2: A=[1,3), B=[5,7), request=[2,6) has at most 1 car in use, so it fits.
            service.reserve("a", CarType.SEDAN, day(1), 2);
            service.reserve("b", CarType.SEDAN, day(5), 2);

            assertThat(service.reserve("c", CarType.SEDAN, day(2), 4)).isNotNull();
        }

        @Test
        void backToBackBookingIsAllowedOnSingleCar() {
            Reservation first = service.reserve("a", CarType.VAN, day(1), 2);

            Reservation second = service.reserve("b", CarType.VAN, first.period().end(), 2);

            assertThat(second.period().start()).isEqualTo(first.period().end());
        }

        @Test
        void appliesInjectedRulesAndSavesNothingOnViolation() {
            BookingRule maxOneWeek = (period, now) -> {
                if (period.end().isAfter(period.start().plusDays(7))) {
                    throw new BookingRuleViolationException("max 7 days");
                }
            };
            ReservationService strict = new DefaultReservationService(
                    new Fleet(Map.of(CarType.SEDAN, 1, CarType.SUV, 1, CarType.VAN, 1)), repository, FIXED,
                    List.of(new StartNotInPast(), maxOneWeek));

            assertThatThrownBy(() -> strict.reserve("a", CarType.SEDAN, day(1), 8))
                    .isInstanceOf(BookingRuleViolationException.class);
            assertThat(repository.findActiveByCarType(CarType.SEDAN)).isEmpty();
            assertThat(strict.reserve("a", CarType.SEDAN, day(1), 7)).isNotNull();
        }
    }

    @Nested
    class Cancelling {

        @Test
        void cancelFreesCapacity() {
            Reservation suv = service.reserve("a", CarType.SUV, day(1), 3);
            assertThatThrownBy(() -> service.reserve("b", CarType.SUV, day(1), 3))
                    .isInstanceOf(NoAvailabilityException.class);

            Reservation cancelled = service.cancel(suv.id());

            assertThat(cancelled.status()).isEqualTo(ReservationStatus.CANCELLED);
            assertThat(service.reserve("b", CarType.SUV, day(1), 3)).isNotNull();
        }
    }
}
