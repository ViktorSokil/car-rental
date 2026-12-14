# Car Rental Simulation

## Purpose
A small Java 17 library that simulates a car rental system, written as a technical assessment. It shows object-oriented design and unit tests that prove the requirements.

## What it solves
- Reserve a car of a given **type** (Sedan, SUV, Van) at a **date and time** for a **number of days**.
- The number of cars of each type is **limited**: a booking is rejected when all cars of that type are taken at some moment of the requested period.
- Cancel a reservation, which frees the car at once.
- Safe under concurrent bookings: two callers can never both get the last car.

```bash
mvn test                                                    # the tests
mvn compile && java -cp target/classes com.carrental.Main   # a short simulation run
```

```java
Fleet fleet = new Fleet(Map.of(CarType.SEDAN, 10, CarType.SUV, 5, CarType.VAN, 2));
ReservationService service =
        new DefaultReservationService(fleet, new InMemoryReservationRepository(), Clock.systemDefaultZone());

Reservation r = service.reserve("alice", CarType.SUV, LocalDateTime.of(2027, 5, 1, 10, 0), 3);
service.cancel(r.id());
```

## Main design choices
- **Book by type, not by a specific car.** A concrete car is assigned at pickup, so the fleet does not fragment.
- **Half-open periods `[start, end)`.** A car returned at 10:00 can be booked again from 10:00.
- **Availability is the max overlap, not an overlap count.** `AvailabilityCalculator.maxOverlap` checks each overlapping booking's start moment and finds the most cars in use at any one moment. A booking fits when that number is below the fleet size.
- **One lock per car type.** The availability check and the save happen as one atomic step. Different types do not block each other.
- **Booking rules are pluggable.** Business rules implement `BookingRule` and are injected into the service; `StartNotInPast` is the default. A new rule is a new class, not an edit to `reserve()`.
- **Injected `Clock`.** Tests control "now".
- **Layers:** `domain`, `policy`, `repository` (interface plus in-memory implementation), `service` (`ReservationService` interface plus `DefaultReservationService`). Callers depend on interfaces.

## Tests
| Class | Proves |
|---|---|
| `RentalPeriodTest` | period maths, half-open overlap |
| `AvailabilityCalculatorTest` | the max overlap calculation, including the case a plain overlap count gets wrong |
| `DefaultReservationServiceTest` | each requirement end to end: each type, limited counts, types independent, cancel, injected rules |
| `DefaultReservationServiceMockTest` | nothing is saved when a booking is rejected |
| `DefaultReservationServiceConcurrencyTest` | no overbooking when 50 threads race for the same type |
| `StartNotInPastTest` | the default booking rule |

Only the essential tests are included. Input validation (nulls, blank ids), repository plumbing and fleet configuration are not tested separately.

## Persistence option (design only, not built)
- **Relational (PostgreSQL), not NoSQL.** The rule "ACTIVE bookings of a type ≤ `fleet_size` at every moment" spans many rows and needs a time-range query plus an insert in one transaction. Document and key-value stores are atomic only per item, which forces per-day counters (a fixed time granularity) or one hot document per type.
- **Model.** `car_type(id, name, fleet_size)` 1 → N `reservation(id, car_type_id FK, customer_id, start_at, end_at, status)`, with `CHECK (start_at < end_at)`. No car id: the car is chosen at pickup.
- **Write.** In one transaction: `SELECT ... FROM car_type WHERE id = :type FOR UPDATE` (the per-type lock), compute the max overlap of ACTIVE reservations in SQL, insert if below `fleet_size`, commit.
- **Access.** Index `(car_type_id, start_at) WHERE status = 'ACTIVE'`. Cancel updates `status` by primary key.
- **Lock scope.** Same-type bookings wait for each other for one short transaction, even for different dates. If that becomes a bottleneck, lock per type and day (`pg_advisory_xact_lock`, in date order) so only bookings that share a day wait.

## What it does not solve (limitations)
- **Reservations are never deleted from memory.** Ended and cancelled reservations stay in the in-memory store, so memory grows and each booking scans more data. They do not take capacity, because a new booking cannot start in the past.
- **Only two statuses (ACTIVE, CANCELLED).** A real lifecycle (pending, confirmed, picked up, returned, no-show) would replace `isActive()` with a status method saying which statuses occupy a car; the calculator would not change.
- **No persistence, single JVM.** Data is lost on restart, and the locks do not protect several instances.
- **One time zone.** It uses `LocalDateTime`; a real system would use `Instant` or a zone per branch.
- **Out of scope:** pricing, customers and authentication, pickup and return, assigning a concrete car, cleaning time between rentals.
