# Chennai Ride App — Core Java OOPs assignment

An in-memory, deterministic ride-hailing engine for Bike, Auto, Economy Cab and Premium Cab rides in Chennai. This is an original implementation of the assignment's stated requirements, not a copied reference project. It models the business rules only; it does not use a web server, database, Spring, real payment network or live GPS.

## Run

Requires a full JDK 17 or later. JDK 21 works with the Java 17 target.

```bash
chmod +x build.sh
./build.sh
# Capture the complete demonstration and test output:
./build.sh | tee output.txt
```

The script uses `javac --release 17 -encoding UTF-8`, writes compiled classes to the ignored `out/` directory, runs `ChennaiRideApp`, then runs `SelfCheck`. There are no third-party libraries. A failed check causes a nonzero exit.

## Structure

```
Chennai_Ride_App/
  build.sh
  README.md
  output.txt
  src/com/ridehailing/
    app/             ChennaiRideApp, ChennaiWorld
    model/common/    Money, Location, ServiceArea, ChennaiPlaces
    model/user/      User, Customer, Captain, CaptainStatus
    model/vehicle/   Vehicle, Bike, Auto, Cab, CabEconomy, CabPremium, VehicleType
    model/ride/      Ride, RideRequest, RideStatus, FareEstimate, FareReceipt,
                     OutstandingFee, CancellationReason, TimelineEntry
    model/payment/   Payable, three payment implementations, payment enums
    notification/    Notifier, PushNotifier, SmsNotifier, WhatsAppNotifier,
                     NotificationLog, RideEvent
    service/         RideService, MatchingService, FareService, PaymentService,
                     EarningsService, RatingService, CaptainService, CustomerService
    time/            SimulatedClock
    exception/       Checked RideHailingException hierarchy
    check/           SelfCheck
```

## Map of the OOP concepts

| Concept | Where and why |
| --- | --- |
| Encapsulation | Private domain fields and controlled transitions in `Ride.assignCaptain`, `start`, `cancel`, `markPaymentPending` and `complete`; no status setter. `Customer.debitWallet` rejects insufficient funds without changing the balance. |
| Abstract classes | `User`, `Vehicle`, `Cab` hold shared identity, rate and vehicle behavior. |
| Interfaces | `Payable` defines a payment contract; `Notifier` defines a notification contract with a default event filter. |
| Hierarchical inheritance | `User → Customer / Captain`; `Vehicle → Bike / Auto / Cab`. |
| Multilevel inheritance | `Vehicle → Cab → CabEconomy / CabPremium`. The two cabs inherit shared peak speed and AC; Premium overrides average speed. |
| Runtime polymorphism | `Vehicle.calculateBaseFare` is final and invokes overridden rate methods in concrete vehicles. |
| Dynamic dispatch | `PaymentService.collect` calls `payable.pay(amount)`; `RideService.notify` calls each notifier's interface methods without checking class type. |
| Method overloading | `Money.of` has three factory overloads; `Vehicle` has two constructors; `Captain` has three chained constructors; `RideService.bookRide` has three overloads. |
| Composition | A `Captain` owns a required final `Vehicle`, set once by construction. |
| Aggregation | `Ride` links its `Customer` (via `RideRequest`) and assigned `Captain` without owning their lifetime. |
| Immutability | `Money`, `Location`, `FareReceipt` hold final fields; fare receipt copies the fee list; request and timeline entries are immutable records. |
| Enum fields and methods | `VehicleType.canCarry`, `RideStatus.canBeCancelled`, `CaptainStatus.canReceiveOffers`, `PaymentMethod.isDigital`, `CancellationReason.party`. |
| Static members | User and ride ID counters, `Money.ZERO`, landmark constants, `FareReceipt.GST_PERCENT` and `EarningsService.COMMISSION_PERCENT`. |
| Final keyword | Final value classes and concrete vehicles; final reference fields; final polymorphic fare algorithm and identity methods. |
| Equality and hashing | `User` and `Ride` by ID, vehicles by plate, `Money` by normalized value, `Location` by coordinates rather than label. |
| Custom exceptions | Checked `RideHailingException` subclasses represent booking, matching, lifecycle, OTP and wallet business outcomes. |

### Checked versus unchecked exceptions

Checked exceptions represent expected business outcomes that the application must respond to: invalid bookings, no available captains, a pending payment, invalid ride transitions, bad OTP and insufficient wallet funds. The scenario runner catches these outcomes and prints a friendly message. Malformed phone numbers, registration format, negative money and programming misuse instead use unchecked `IllegalArgumentException` or `IllegalStateException`, because they indicate invalid constructor inputs or a broken programmer contract. The two special exceptions expose attempts remaining and the required/current wallet balances.

## Fare and accounting

All rupee values use `BigDecimal` inside an immutable two-decimal `Money` class, using HALF_UP rounding. Distances and travel speeds use floating-point numbers; they are not currency amounts. The fare estimate locks surge before dispatch. Final billing uses actual trip legs and trip time, not the captain's drive to pickup. Cancellation and no-show fees are stored with the captain who lost time, added to the next paid ride, and split separately from that ride's earnings. GST is calculated from the subtotal and all commissions are calculated from individual charge amounts.

| Assignment worked example | Verified result |
| --- | ---: |
| Cab Economy, 10 km, 25 min, day fare | ₹238.88 |
| Auto, 8 km, 20 min, night, wait, surge, prior fee, coupon | ₹178.00 |
| Example 2 cash split: ride captain / previous captain | ₹115.62 / ₹20.00 |
| Example 2 commission / GST / ride captain cash dues | ₹33.90 / ₹8.48 / ₹62.38 |

## Demonstration and checks

`ChennaiRideApp` runs one simulated day with four customers and eight captains, including a KYC-pending captain, short-trip captain and high opening cash dues. It prints all 12 assignment scenarios in order. The fixed simulated clock and seeded random generators produce repeatable OTPs, references, and reports. The provided `output.txt` is an actual execution transcript. The last line of the checks is **SelfCheck: 43 PASS, 0 FAIL**; the accounting report includes **Books balanced: YES**.

### Optional extension: open/closed principle

`WhatsAppNotifier` implements the existing `Notifier` interface. It is registered in `ChennaiWorld` without modifying `RideService`, and verified by SelfCheck. It logs simulated messages rather than contacting a live messaging API.

### Class diagram

```mermaid
classDiagram
    User <|-- Customer
    User <|-- Captain
    Vehicle <|-- Bike
    Vehicle <|-- Auto
    Vehicle <|-- Cab
    Cab <|-- CabEconomy
    Cab <|-- CabPremium
    Captain *-- Vehicle
    Ride o-- Customer
    Ride o-- Captain
    Ride *-- RideRequest
    Ride *-- FareReceipt
    FareReceipt *-- Money
    Payable <|.. UpiPayment
    Payable <|.. CashPayment
    Payable <|.. WalletPayment
    Notifier <|.. PushNotifier
    Notifier <|.. SmsNotifier
    Notifier <|.. WhatsAppNotifier
    RideService --> MatchingService
    RideService --> FareService
    RideService --> PaymentService
    RideService --> EarningsService
    RideService --> Notifier
    RideService --> SimulatedClock
    PaymentService --> Payable
```

## Simulation assumptions and verification note

- Coordinates are approximate landmark positions. Distance is straight-line Haversine distance, not road-network distance. Interpolation approximates the current point; simulated idle repositioning between separate scenarios is not billed.
- Bank outages, notifications, and cash settlement are simulated, not live external services. A fare receipt snapshots the previous fees; fees and coupon use are cleared/recorded only after successful payment.
- Pickup ETA of zero in the estimate denotes no eligible captain, not instantaneous travel.
- The opening clock time and random seeds are fixed. The runner is a scripted console demonstration, not the optional interactive menu.
- The validation environment exposed the Java compiler module but not a full JDK release-symbol archive. Therefore the included transcript was compiled with Java 21's compiler using `-source 17 -target 17` and executed successfully. The supplied Mac build script uses the stricter required `--release 17`; run it on a complete local JDK to verify that flag before submission.
- For submission, regenerate `output.txt` locally after running the strict build; rename the source archive to `<RollNo>_ChennaiRideApp.zip` using your own roll number. Keep generated `.class` files and `out/` out of the archive and Git.

