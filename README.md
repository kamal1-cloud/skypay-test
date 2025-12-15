# Skypay Technical Test — Project Structure & Running Scenarios

This repository contains a Spring Boot solution for the **Skypay Technical Tests**:
- **Test 1 — Banking Service**
- **Test 2 — Hotel Reservation System**

The project is organized to keep each test isolated (domain + runner + tests), while still living in a single Spring Boot application.

---

## Project Structure

```text
src/
├── main/
│   ├── java/
│   │   └── skypay/ma/technicaltest/
│   │       ├── SkypayTestApplication.java
│   │       │
│   │       ├── common/
│   │       │   └── DateService.java
│   │       │
│   │       ├── banking/
│   │       │   ├── domain/
│   │       │   │   ├── Account.java
│   │       │   │   ├── AccountService.java
│   │       │   │   └── Transaction.java
│   │       │   └── runner/
│   │       │       └── BankingScenarioRunner.java
│   │       │
│   │       └── hotel/
│   │           ├── model/
│   │           │   ├── Room.java
│   │           │   ├── User.java
│   │           │   ├── Booking.java
│   │           │   └── RoomType.java
│   │           ├── service/
│   │           │   └── HotelService.java
│   │           └── runner/
│   │               └── HotelScenarioRunner.java
│   │
│   └── resources/
│       └── application.properties
│
└── test/
    └── java/
        └── skypay/ma/technicaltest/
            ├── banking/
            │   └── AccountTest.java
            └── hotel/
                └── HotelServiceTest.java
```

### Notes
- `SkypayTestApplication.java` is the Spring Boot entry point. **It must call** `SpringApplication.run(...)` to start the application.
- Each scenario runner is a `CommandLineRunner` annotated with a Spring `@Profile` so you can run **one scenario at a time**:
    - `@Profile("banking")` → Banking scenario
    - `@Profile("hotel")` → Hotel scenario

---

## How CommandLineRunners Work

Both runners implement:

```java
public class SomeScenarioRunner implements CommandLineRunner {
    @Override
    public void run(String... args) { ... }
}
```

Spring Boot automatically executes all `CommandLineRunner` beans at startup **after the Spring context is ready**.

To avoid running both scenarios at the same time, each runner is guarded by a `@Profile`, e.g.:

```java
@Profile("hotel")
@Component
public class HotelScenarioRunner implements CommandLineRunner { ... }
```

Only the runner matching `spring.profiles.active` will run.

---

## Running the Application

### Prerequisites
- Java 17+ (the project may run on newer versions too)
- Maven (or use the included Maven wrapper: `./mvnw`)

### Run Banking Scenario
> Runs only the banking `CommandLineRunner`.

```bash
./mvnw -Dspring-boot.run.profiles=banking spring-boot:run
```

### Run Hotel Scenario
> Runs only the hotel `CommandLineRunner`.

```bash
./mvnw -Dspring-boot.run.profiles=hotel spring-boot:run
```

✅ **Important:** put `-Dspring-boot.run.profiles=...` **before** `spring-boot:run`.

---

## Alternative: Run Profile via Application Arguments

You can also run with:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=hotel"
```

---

## Running Unit Tests

Run all tests:

```bash
./mvnw test
```

Run only banking tests:

```bash
./mvnw -Dtest=AccountTest test
```

Run only hotel tests:

```bash
./mvnw -Dtest=HotelServiceTest test
```
## Bonus Design Questions

### Q1) Suppose we put all the functions inside the same service. Is this the recommended approach? Please explain.

**Answer: No, it is generally not recommended.**

Putting *Room management*, *User management*, and *Booking logic* in a single service tends to create a **“God Service”** and causes:

- **Single Responsibility Principle (SRP) violation**  
  One class ends up owning multiple domains (rooms, users, bookings), so it has many reasons to change.

- **Lower cohesion / higher coupling**  
  Any change (ex: pricing rules, cancellation rules, validation rules) increases the risk of regressions in unrelated features.

- **Harder testing and evolution**  
  Unit tests become bigger and more brittle, and future changes like seasonal pricing, promotions, refunds, or partial payments become harder to add safely.

**Recommended approach:** split responsibilities into smaller, focused components, for example:
- `RoomService` (room creation/update/query)
- `UserService` (user creation/balance management)
- `BookingService` (booking workflow + availability + charging)

`BookingService` can depend on the other services (or repositories) to retrieve the current room/user state and apply booking rules.

> For a technical test, a single service is acceptable for simplicity, but it’s not the best long-term design.

---

### Q2) In this design, we chose to have a function `setRoom(..)` that should not impact the previous bookings. What is another way? What is your recommendation? Please explain and justify.

**Answer:** The current solution uses **snapshotting** (copying room price/type into `Booking` at booking time). This is valid because historical bookings must remain correct even if the room changes later.

#### Another ways to achieve “no impact on previous bookings”

1) **Temporal versioning (effective dating / price history)**
- Keep a **history of room versions/prices**, e.g. `RoomPriceHistory` with entries like `(startDate, endDate, price, type)`.
- When booking, compute the price by asking: *“What was the room price for the booked period?”*

**Pros**
- Accurate pricing over time (seasonal pricing, future scheduled changes)
- Supports complex real-world scenarios cleanly

**Cons**
- More complex implementation (date ranges, overlaps, migrations, etc.)

2) **Immutability / “new version record” (versioned Room entities)**
- Instead of mutating a Room, create a **new Room version** when updating (same room number, new internal version/id).
- Old bookings reference the old version; new bookings reference the new one.

**Pros**
- Strong auditability (clear history of changes)
- Avoids accidental retroactive changes

**Cons**
- More data management (room version lookup, mapping room number → current version)

3) **Store only “pricePaid” in the Booking (minimal snapshot)**
- Bookings store the final computed values (`pricePaid`, `roomTypeAtBooking`) and reference the room by number/id for display.

**Pros**
- Very simple and robust for historical correctness
- Cheap to implement

**Cons**
- If you later want to recompute or explain pricing rules, you need extra audit fields (discounts, taxes, rule version, etc.)

#### Recommendation
- **For this technical test / small scope:** **Snapshotting** (current solution) is the best trade-off: simple, correct, and matches the requirement that `setRoom(..)` does not affect past bookings.
- **For a real hotel system:** **Temporal versioning** is typically the most scalable approach because pricing is naturally time-dependent (seasonality, special events, scheduled changes), and it keeps the model accurate without embedding too much history into each booking.

---
