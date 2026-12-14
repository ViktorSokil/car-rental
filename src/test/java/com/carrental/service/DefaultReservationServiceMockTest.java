package com.carrental.service;

import com.carrental.domain.CarType;
import com.carrental.domain.Fleet;
import com.carrental.domain.RentalPeriod;
import com.carrental.domain.Reservation;
import com.carrental.exception.NoAvailabilityException;
import com.carrental.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Interaction test: something a real repository cannot show, that nothing is saved
 * when a booking is rejected.
 */
@ExtendWith(MockitoExtension.class)
class DefaultReservationServiceMockTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 1, 8, 0);
    private static final Clock FIXED = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Mock
    private ReservationRepository repository;

    private ReservationService service;

    @BeforeEach
    void setUp() {
        Fleet fleet = new Fleet(Map.of(CarType.SEDAN, 1, CarType.SUV, 1, CarType.VAN, 1));
        service = new DefaultReservationService(fleet, repository, FIXED);
    }

    @Test
    void doesNotSaveWhenBookingIsRejected() {
        Reservation existing = Reservation.newActive("a", CarType.SEDAN, RentalPeriod.ofDays(NOW.plusDays(1), 3));
        when(repository.findActiveByCarType(CarType.SEDAN)).thenReturn(List.of(existing));

        assertThatThrownBy(() -> service.reserve("b", CarType.SEDAN, NOW.plusDays(2), 1))
                .isInstanceOf(NoAvailabilityException.class);

        verify(repository, never()).save(any());
    }
}
