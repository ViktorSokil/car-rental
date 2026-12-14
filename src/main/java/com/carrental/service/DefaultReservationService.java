package com.carrental.service;

import com.carrental.domain.CarType;
import com.carrental.domain.Fleet;
import com.carrental.domain.RentalPeriod;
import com.carrental.domain.Reservation;
import com.carrental.domain.ReservationStatus;
import com.carrental.exception.NoAvailabilityException;
import com.carrental.exception.ReservationNotFoundException;
import com.carrental.policy.BookingRule;
import com.carrental.policy.StartNotInPast;
import com.carrental.repository.ReservationRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Books cars by type, using per-type locks and the injected repository.
 *
 * <p><b>Availability:</b> a request fits if the maximum number of active reservations of that
 * type at any moment inside the requested period is below the fleet size
 * (see {@link AvailabilityCalculator}).
 *
 * <p><b>Concurrency:</b> checking availability and saving must be one atomic step, or two
 * threads could both see the last free car and both book it. Each car type has its own
 * {@link ReentrantLock}, so bookings of the same type are serialised while different
 * types never wait for each other. This only works inside one JVM.
 *
 * <p><b>Rules:</b> injected {@link BookingRule}s validate the request before the lock is taken,
 * because they do not depend on stored bookings.
 *
 * <p><b>Time:</b> "now" always comes from the injected {@link Clock}, so tests control it.
 */
public final class DefaultReservationService implements ReservationService {

    private final Fleet fleet;
    private final ReservationRepository repository;
    private final Clock clock;
    private final List<BookingRule> rules;
    private final AvailabilityCalculator calculator = new AvailabilityCalculator();
    private final Map<CarType, ReentrantLock> locks = new EnumMap<>(CarType.class);

    /** Uses the default rule set: only {@link StartNotInPast}. */
    public DefaultReservationService(Fleet fleet, ReservationRepository repository, Clock clock) {
        this(fleet, repository, clock, List.of(new StartNotInPast()));
    }

    /** @param rules business rules every request must meet, checked in order before availability */
    public DefaultReservationService(Fleet fleet, ReservationRepository repository, Clock clock,
                                     List<BookingRule> rules) {
        this.rules = List.copyOf(Objects.requireNonNull(rules, "rules"));
        this.fleet = Objects.requireNonNull(fleet, "fleet");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.clock = Objects.requireNonNull(clock, "clock");
        for (CarType type : CarType.values()) {
            locks.put(type, new ReentrantLock());
        }
    }

    @Override
    public Reservation reserve(String customerId, CarType carType, LocalDateTime start, int days) {
        Objects.requireNonNull(carType, "carType");
        RentalPeriod period = RentalPeriod.ofDays(start, days);
        LocalDateTime now = now();
        rules.forEach(rule -> rule.check(period, now));
        Reservation candidate = Reservation.newActive(customerId, carType, period);

        return withLock(carType, () -> {
            if (carsInUse(carType, period) >= fleet.sizeOf(carType)) {
                throw new NoAvailabilityException(carType, period);
            }
            return repository.save(candidate);
        });
    }

    @Override
    public Reservation cancel(UUID reservationId) {
        Objects.requireNonNull(reservationId, "reservationId");
        CarType type = find(reservationId).carType();
        return withLock(type, () -> {
            Reservation current = find(reservationId); // re-read under the lock
            if (!current.isActive()) {
                return current;
            }
            return repository.save(current.withStatus(ReservationStatus.CANCELLED));
        });
    }

    private int carsInUse(CarType carType, RentalPeriod period) {
        List<RentalPeriod> booked = repository.findActiveByCarType(carType).stream()
                .map(Reservation::period)
                .toList();
        return calculator.maxOverlap(period, booked);
    }

    private Reservation find(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ReservationNotFoundException(id));
    }

    private <T> T withLock(CarType type, Supplier<T> action) {
        ReentrantLock lock = locks.get(type);
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
