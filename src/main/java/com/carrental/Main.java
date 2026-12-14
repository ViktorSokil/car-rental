package com.carrental;

import com.carrental.domain.CarType;
import com.carrental.domain.Fleet;
import com.carrental.domain.Reservation;
import com.carrental.exception.NoAvailabilityException;
import com.carrental.repository.InMemoryReservationRepository;
import com.carrental.service.DefaultReservationService;
import com.carrental.service.ReservationService;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/** A short simulation run: books at exact times, hits the limit, cancels and books again. */
public final class Main {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static void main(String[] args) {
        Fleet fleet = new Fleet(Map.of(CarType.SEDAN, 2, CarType.SUV, 1, CarType.VAN, 1));
        // A fixed "now" (2027-01-01 08:00), so the run gives the same output whenever it is started.
        Clock clock = Clock.fixed(LocalDateTime.of(2027, 1, 1, 8, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        ReservationService service = new DefaultReservationService(fleet, new InMemoryReservationRepository(), clock);
        System.out.println("Fleet: 2 sedans, 1 SUV, 1 van. Each booking: start date and time + N days.");

        reserve(service, "alice", CarType.SEDAN, jan(10, 14), 2);
        reserve(service, "bob", CarType.SEDAN, jan(14, 9), 2);
        // Overlaps both bookings above, but they never overlap each other: max overlap is 1, so it fits.
        // A plain overlap count (2) would wrongly reject it.
        Reservation carol = reserve(service, "carol", CarType.SEDAN, jan(11, 18), 4);
        reserve(service, "dave", CarType.SEDAN, jan(12, 8), 1);    // alice and carol hold both sedans
        reserve(service, "erin", CarType.SUV, jan(12, 8), 1);      // other types are not affected

        service.cancel(carol.id());
        System.out.println("Cancelled carol's booking");
        reserve(service, "dave", CarType.SEDAN, jan(12, 8), 1);    // fits now

        System.out.println("Hours matter: both sedans are out until 2027-01-22 10:00");
        reserve(service, "frank", CarType.SEDAN, jan(20, 10), 2);
        reserve(service, "gina", CarType.SEDAN, jan(20, 10), 2);
        reserve(service, "henry", CarType.SEDAN, jan(22, 9), 1);   // one hour too early
        reserve(service, "henry", CarType.SEDAN, jan(22, 10), 1);  // half-open: free from 10:00
    }

    private static LocalDateTime jan(int day, int hour) {
        return LocalDateTime.of(2027, 1, day, hour, 0);
    }

    private static Reservation reserve(ReservationService service, String customer, CarType type,
                                       LocalDateTime start, int days) {
        String what = String.format("%-6s %-5s %s -> %s (%d day%s)", customer, type, FMT.format(start),
                FMT.format(start.plusDays(days)), days, days == 1 ? "" : "s");
        try {
            Reservation r = service.reserve(customer, type, start, days);
            System.out.println("BOOKED    " + what);
            return r;
        } catch (NoAvailabilityException e) {
            System.out.println("REJECTED  " + what + ": " + e.getMessage());
            return null;
        }
    }
}
