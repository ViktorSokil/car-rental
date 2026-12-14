package com.carrental.repository;

import com.carrental.domain.CarType;
import com.carrental.domain.Reservation;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe map-backed store. Queries are linear scans, which is fine for the
 * small volumes this simulation assumes. Nothing is ever deleted (see README limitations).
 *
 * <p>The map being concurrent only makes single calls safe. Atomic check-then-save
 * is the service's job (lock per car type).
 */
public final class InMemoryReservationRepository implements ReservationRepository {

    private final Map<UUID, Reservation> reservations = new ConcurrentHashMap<>();

    @Override
    public Reservation save(Reservation reservation) {
        reservations.put(reservation.id(), reservation);
        return reservation;
    }

    @Override
    public Optional<Reservation> findById(UUID id) {
        return Optional.ofNullable(reservations.get(id));
    }

    @Override
    public List<Reservation> findActiveByCarType(CarType carType) {
        return reservations.values().stream()
                .filter(r -> r.carType() == carType && r.isActive())
                .toList();
    }
}
