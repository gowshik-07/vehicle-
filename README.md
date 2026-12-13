# DRIVEON — Vehicle Rental & Fleet Management System

**Tagline:** *"Find Your Ride. Drive Your Journey."*

DRIVEON is a full-stack, object-oriented **Vehicle Rental & Fleet Management System** built as a college OOPS mini project using **Java 17, Spring Boot 3, Spring Security (JWT + BCrypt), Spring Data JPA, MySQL, Maven, HTML5, CSS3, Bootstrap 5, Chart.js, and Vanilla JavaScript**.

---

## 1. Project Overview

DRIVEON enables customers to browse, search, filter, and rent **Cars, Scooters, Motorcycles, and Electric Vehicles (EVs)** on flexible **Hourly** and **Daily** pricing plans, while giving fleet administrators a secure dashboard to manage vehicles, customers, bookings, category-wise tariffs, odometer mileage logs, maintenance records, and downloadable CSV reports.

### Key Highlights
- **Customer Portal:** Home hero search, multi-filter Vehicle Explorer, Vehicle Details with gallery & booked-slot availability calendar, 4-step Booking Wizard with live server-side price calculation, Academic Payment Simulation (UPI / Card / Cash), printable/downloadable receipts, Customer Dashboard, and Profile management.
- **Admin Console:** 7 KPI metrics, 4 interactive Chart.js visualizations (Monthly Revenue, Category Distribution, Booking Status, Vehicle Utilization), Vehicle CRUD + image upload, Customer management & account status control, Booking lifecycle actions (Confirm, Start, Complete with return odometer validation, Cancel), Fleet & Mileage servicing logs, Pricing Tariff manager, and CSV report exports.
- **Strict Business Rules:** Double-booking prevention, overlapping customer booking prevention, past-date rejection, server-side pricing engine, automatic vehicle availability lock/release, and return odometer >= pickup odometer enforcement.

---

## 2. Technologies Used

| Layer | Technology |
| :--- | :--- |
| **Backend** | Java 17, Spring Boot 3.3.5, Spring Web MVC, Spring Data JPA (Hibernate), Spring Security, Bean Validation |
| **Authentication** | Stateless JWT (`jjwt 0.12.6`) + BCrypt Password Hashing |
| **Database** | MySQL 8.4 (Normalized 10-table schema) |
| **Frontend** | HTML5, CSS3, Bootstrap 5.3, Bootstrap Icons, Chart.js 4.4, Vanilla JavaScript |
| **Build Tool** | Apache Maven |

---

## 3. OOPS Concepts Demonstrated (Integrated into Live Business Logic)

1. **Encapsulation**
   - All domain entities (`User`, `Customer`, `Admin`, `Vehicle`, `Booking`, `Payment`, `Pricing`, `MaintenanceRecord`) store state in `private` fields with domain validation inside setters (e.g., email regex checks, 10-digit phone checks, positive tariff checks, non-decreasing odometer validation).
2. **Inheritance**
   - `Customer extends User` and `Admin extends User` mapped via `@Inheritance(strategy = InheritanceType.JOINED)` across `users`, `customers`, and `admins` tables.
   - `Car`, `Scooter`, `Motorcycle`, and `ElectricVehicle` extend abstract `Vehicle` mapped via `@Inheritance(strategy = InheritanceType.SINGLE_TABLE)`.
3. **Abstraction**
   - `Vehicle` is an `abstract class` defining abstract contracts (`getVehicleCategory()`, `getCategoryDisplayName()`, `getSpecificationSummary()`, `getDefaultServiceIntervalKm()`).
   - `Rental` is a Java `interface` (`calculateRentalCost()`, `calculateDuration()`) implemented by `Booking`.
4. **Polymorphism**
   - **Method Overriding:** Subclasses override `getCategoryDisplayName()`, `getSpecificationSummary()`, `getMileageUnitLabel()` (`km/charge` for EVs vs `km/l` for fuel vehicles), and `User.getDisplayRoleLabel()`.
   - **Method Overloading:** `PricingEngine` overloads `calculateHourlyPrice(...)`, `calculateDailyPrice(...)`, and `calculateFinalAmount(...)`.
   - **Polymorphic Dispatch:** `FleetManager` and `RentalService` operate on base `Vehicle` references while instantiating and persisting concrete `Car`, `Scooter`, `Motorcycle`, and `ElectricVehicle` instances.

### Core Classes Implemented
- `com.driveon.entity.User` (Base Class)
- `com.driveon.entity.Customer` (extends `User`)
- `com.driveon.entity.Admin` (extends `User`)
- `com.driveon.entity.Vehicle` (Abstract Class)
- `com.driveon.entity.Car`, `Scooter`, `Motorcycle`, `ElectricVehicle` (extend `Vehicle`)
- `com.driveon.model.Rental` (Interface)
- `com.driveon.entity.Booking` (implements `Rental`)
- `com.driveon.entity.Payment`
- `com.driveon.entity.MaintenanceRecord`
- `com.driveon.service.FleetManager`
- `com.driveon.service.RentalService`
- `com.driveon.service.PricingEngine`

---

## 4. Database Configuration

MySQL database `driveon_db` contains 10 normalized tables (see [schema.sql](src/main/resources/schema.sql)):
`users`, `customers`, `admins`, `vehicles`, `bookings`, `payments`, `rental_history`, `maintenance_records`, `pricing`, `reviews`.

Default configuration in `src/main/resources/application.properties`:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/driveon_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:root}
```

---

## 5. How to Run the Application

### Option A: One-Command Launch (Windows PowerShell)
If MySQL and Java/Maven are installed (or placed in `%USERPROFILE%\.driveon-tools`), run:
```powershell
.\start-driveon.ps1
```

### Option B: Standard Maven + MySQL Setup
1. Ensure **Java 17+**, **Maven 3.8+**, and **MySQL 8.x** are installed and MySQL is running on port `3306`.
2. Update `DB_USERNAME` / `DB_PASSWORD` environment variables (or `application.properties`) if your MySQL credentials differ from `root` / `root`.
3. Run the application:
   ```bash
   mvn spring-boot:run
   ```
4. Open your browser at:
   **http://localhost:8080/index.html**

On first startup, `DataSeeder` automatically populates category pricing, 12 sample vehicles (3 Cars, 3 Scooters, 3 Motorcycles, 3 EVs), sample customers, an admin account, completed bookings, payment logs, maintenance records, and reviews.

---

## 6. Sample Login Credentials (Local Academic Demo Only)

> **Security Notice:** These credentials are seeded strictly for local college project demonstration. Always change default passwords and override `JWT_SECRET` before any non-local or production deployment.

| Role | Email | Password |
| :--- | :--- | :--- |
| **Admin** | `admin@driveon.com` | `Admin@123` |
| **Customer 1** | `aarav@driveon.com` | `Customer@123` |
| **Customer 2** | `priya@driveon.com` | `Customer@123` |

---

## 7. REST API Endpoints

### Authentication & Profile
- `POST /api/auth/register` — Register a new customer (BCrypt hashed password + JWT)
- `POST /api/auth/login` — Authenticate customer or admin
- `GET /api/profile` — Get current user profile (Authenticated)
- `PUT /api/profile` — Update customer profile (Authenticated)

### Vehicles & Pricing (Public Read)
- `GET /api/vehicles` — List & filter vehicles (`category`, `fuelType`, `brand`, `availability`, `minPrice`, `maxPrice`, `minHourly`, `maxHourly`, `search`)
- `GET /api/vehicles/{id}` — Vehicle details & masked registration
- `GET /api/vehicles/{id}/slots` — Upcoming booked slots for availability calendar
- `GET /api/vehicles/{id}/reviews` — Vehicle reviews
- `POST /api/vehicles/{id}/reviews` — Submit review (Authenticated Customer)
- `GET /api/pricing` — Category tariffs
- `POST /api/pricing/calculate` — Server-side rental price breakdown

### Bookings & Payments (Authenticated Customer)
- `POST /api/bookings` — Create booking (enforces double-booking & date rules)
- `GET /api/bookings/my` — Customer's bookings
- `GET /api/bookings/{id}` — Booking details (owner or admin only)
- `PUT /api/bookings/{id}/cancel` — Cancel booking & release vehicle
- `POST /api/payments` — Simulated payment (`UPI`, `CREDIT_CARD`, `DEBIT_CARD`, `CASH`)
- `GET /api/payments/my` — Customer payment history
- `GET /api/payments/{id}` — Payment receipt details

### Admin Console (`ROLE_ADMIN` Required)
- `GET /api/admin/dashboard` — KPIs & chart datasets
- `GET /api/admin/vehicles` — Full fleet list (unmasked registration numbers)
- `POST /api/admin/vehicles` — Add vehicle (`CAR`, `SCOOTER`, `MOTORCYCLE`, `ELECTRIC_VEHICLE`)
- `PUT /api/admin/vehicles/{id}` — Update vehicle
- `DELETE /api/admin/vehicles/{id}` — Safe delete vehicle
- `POST /api/admin/vehicles/{id}/image` — Upload vehicle image
- `GET /api/admin/bookings` — Filter/search all bookings
- `PUT /api/admin/bookings/{id}/confirm` | `start` | `cancel` — Manage booking lifecycle
- `POST /api/admin/rentals/{id}/return` — Complete rental, record return odometer & update mileage
- `GET /api/admin/vehicles/{id}/mileage` — Odometer, trip mileage & service history
- `PUT /api/admin/vehicles/{id}/odometer` — Update odometer reading
- `PUT /api/admin/vehicles/{id}/maintenance-status` — Set `OPERATIONAL` / `UNDER_MAINTENANCE`
- `POST /api/admin/vehicles/{id}/maintenance` — Record servicing log
- `GET /api/admin/customers` — Search & list customers
- `GET /api/admin/customers/{id}/bookings` — View customer booking history
- `PUT /api/admin/customers/{id}/status` — Activate/deactivate account
- `PUT /api/admin/pricing/{category}` — Update category tariffs & sync fleet
- `GET /api/admin/reports` — Revenue, monthly, category, utilization & customer reports
- `GET /api/admin/reports/csv?type=bookings|vehicles|customers|revenue` — Export CSV report

---

## 8. Project Screenshots & UI Pages

- **Home Page (`/index.html`):** Dark-navy & electric-cyan hero with date/category search bar, featured fleet cards, Why Choose Us, How It Works, and customer testimonials.
- **Vehicle Explorer (`/vehicles.html`):** Live search & multi-attribute filtering across Cars, Scooters, Motorcycles, and EVs.
- **Vehicle Details (`/vehicle-details.html`):** Gallery viewer, specifications, tariff cards, booked-slot availability calendar, and reviews.
- **Booking & Payment Simulation (`/booking.html`):** 4-step guided booking wizard with live server price breakdown, simulated gateway, and downloadable receipt.
- **Customer Dashboard (`/customer-dashboard.html`):** Upcoming/active/completed tabs, payment history, receipt downloads, and profile editor.
- **Admin Dashboard (`/admin-dashboard.html`):** 7 KPI cards, 4 interactive Chart.js analytics charts, and complete Fleet/Mileage/Booking/Customer/Pricing/CSV management.
