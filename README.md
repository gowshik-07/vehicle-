# DRIVEON – Vehicle Rental & Fleet Management System

> **"Find Your Ride. Drive Your Journey."**

A full-stack, object-oriented **Vehicle Rental & Fleet Management System** built with **Java 17, Spring Boot, Spring Security, Spring Data JPA, MySQL, Maven, HTML5, CSS3, Bootstrap 5, Chart.js, and JavaScript**.

---

## 1. Project Overview

**DRIVEON** is a real working web platform that lets customers browse, search, filter, and rent **Cars, Scooters, Motorcycles, and Electric Vehicles (EVs)** on flexible **hourly** and **daily** pricing tariffs. It also equips fleet administrators with a dedicated management console featuring real-time KPIs, interactive Chart.js analytics, booking lifecycle controls, odometer-based mileage tracking, maintenance logging, pricing rules, and CSV report exports.

---

## 2. Problem Statement

Traditional vehicle rental operations rely on manual ledgers or disconnected spreadsheets, resulting in:
- Double-booked vehicles and overlapping customer reservations.
- Inconsistent manual fare calculations and unclear security deposit tracking.
- Lack of odometer verification and missed periodic vehicle servicing.
- Limited visibility into fleet utilization, category performance, and monthly revenue.

---

## 3. Project Objectives

- Build a real, database-persisted multi-category vehicle rental web application using **Java Spring Boot** and **MySQL**.
- Apply the **four pillars of Object-Oriented Programming (Encapsulation, Inheritance, Polymorphism, Abstraction)** directly inside production business logic rather than as isolated examples.
- Enforce server-side pricing calculations and strict booking rules (no past-date bookings, no double booking, automatic availability updates).
- Provide role-based access control (`CUSTOMER` and `ADMIN`) with BCrypt password hashing and JWT authentication.
- Track vehicle odometer distance travelled and maintenance status upon rental completion.

---

## 4. Features

### Customer-Facing Platform
- **Home Page (`index.html`):** Navigation bar, hero search (category + pickup/return date & time), featured fleet cards, Why Choose Us, How It Works, testimonials, and footer.
- **Vehicle Explorer (`vehicles.html`):** Search by brand/model and filter by category (`CAR`, `SCOOTER`, `MOTORCYCLE`, `ELECTRIC_VEHICLE`), fuel type, rental mode (`HOURLY` / `DAILY`), price range, availability, and brand. Displays partially masked registration numbers (`KA01****521`) for privacy.
- **Vehicle Details (`vehicle-details.html`):** Image gallery switcher, specifications, mileage (`km/l` or `km/charge`), hourly/daily tariffs, refundable security deposit, upcoming booked-slot availability calendar, rental conditions, and customer reviews.
- **Booking & Server-Side Pricing (`booking.html`):** Guided 4-step booking flow with live server-calculated breakdown (`POST /api/pricing/calculate`), academic payment simulation (`UPI`, `CREDIT_CARD`, `DEBIT_CARD`, `CASH`), and downloadable/printable confirmation receipt.
- **Customer Dashboard (`customer-dashboard.html`):** View/edit profile, manage upcoming/active/completed/cancelled bookings, cancel eligible bookings with confirmation dialog, pay pending bookings, view payment history, and download receipts.

### Admin Console (`admin-dashboard.html`)
- **Overview & Charts:** 7 KPI cards (Total Vehicles, Available, Rented, Customers, Bookings, Active Rentals, Total Revenue) and 4 Chart.js visualizations (Monthly Revenue, Category Distribution, Booking Statistics, Vehicle Utilization).
- **Vehicle Management:** Add, edit, safely delete vehicles, upload vehicle images, and update tariffs/availability.
- **Booking Management:** Search by booking code, filter by status, confirm pending bookings, start rentals, complete rentals with return odometer verification, and cancel bookings.
- **Fleet & Mileage Tracking:** Track previous/current odometer, total distance travelled, mark vehicles `UNDER_MAINTENANCE` / `OPERATIONAL`, and record servicing logs.
- **Customer Management:** Search customers, view individual booking history, and activate/deactivate customer accounts.
- **Pricing Management:** Update category-wise hourly rate, daily rate, security deposit, discount %, additional fee, and late fee, with optional fleet sync.
- **Reports & CSV Export:** View category, monthly, and customer reports and download CSV files (`bookings`, `vehicles`, `customers`, `revenue`).

---

## 5. Technologies Used

| Layer | Technology |
| :--- | :--- |
| **Language & Runtime** | Java 17 |
| **Backend Framework** | Spring Boot 3.3.5 (Spring Web, Spring Data JPA, Spring Security, Bean Validation) |
| **Authentication** | Stateless JWT (`jjwt 0.12.6`) + BCrypt Password Hashing |
| **Database** | MySQL 8.x |
| **Build Tool** | Apache Maven |
| **Frontend** | HTML5, CSS3, Bootstrap 5.3, Bootstrap Icons, Chart.js 4.4, Vanilla JavaScript |

---

## 6. Java OOPS Concepts Implemented

| OOPS Pillar | Implementation in DRIVEON |
| :--- | :--- |
| **Encapsulation** | Private fields with domain validation inside setters across `User`, `Customer`, `Admin`, `Vehicle`, `Booking`, `Payment`, `Pricing`, and `MaintenanceRecord`. |
| **Inheritance** | `Customer extends User` and `Admin extends User` (`@Inheritance(strategy = InheritanceType.JOINED)`). `Car`, `Scooter`, `Motorcycle`, and `ElectricVehicle` extend abstract `Vehicle` (`@Inheritance(strategy = InheritanceType.SINGLE_TABLE)`). |
| **Abstraction** | Abstract `Vehicle` class defines abstract contracts (`getVehicleCategory()`, `getCategoryDisplayName()`, `getSpecificationSummary()`, `getDefaultServiceIntervalKm()`). `Rental` interface (`calculateRentalCost()`, `calculateDuration()`) is implemented by `Booking`. |
| **Polymorphism** | **Method Overriding:** Subclasses override `getCategoryDisplayName()`, `getSpecificationSummary()`, `getMileageUnitLabel()`, and `User.getDisplayRoleLabel()`. **Method Overloading:** `PricingEngine` overloads `calculateHourlyPrice(...)`, `calculateDailyPrice(...)`, and `calculateFinalAmount(...)`. **Polymorphic Dispatch:** `FleetManager` and `RentalService` operate on `Vehicle` references across all 4 vehicle types. |

---

## 7. System Architecture

DRIVEON follows a layered **Model-View-Controller (MVC) + Service-Repository** architecture:

```text
Browser (HTML5 / CSS3 / Bootstrap 5 / JS)
   │  REST (JSON + JWT Bearer Token)
   ▼
Spring Security Filter Chain (JwtAuthenticationFilter + BCrypt + RBAC)
   │
   ▼
REST Controllers (Auth, Vehicle, Pricing, Booking, Payment, Profile, Admin)
   │
   ▼
Business Services (FleetManager, RentalService, PricingEngine, PaymentService, MileageService, AdminService, ReportService)
   │
   ▼
Spring Data JPA Repositories (Hibernate ORM)
   │
   ▼
MySQL Database (driveon_db - 10 Normalized Tables)
```

---

## 8. Database Design

MySQL database `driveon_db` uses 10 normalized tables defined in [database/schema.sql](database/schema.sql):

| Table | Purpose |
| :--- | :--- |
| `users` | Base user credentials (`user_id`, `email`, `password_hash`, `role`, `active`) |
| `customers` | Customer subtype linked to `users` (`driving_license`, `address`) |
| `admins` | Admin subtype linked to `users` (`admin_role`) |
| `vehicles` | Polymorphic vehicle catalog (`CAR`, `SCOOTER`, `MOTORCYCLE`, `ELECTRIC_VEHICLE`) & odometer telemetry |
| `pricing` | Category-wise hourly/daily tariffs, security deposits, discounts & additional fees |
| `bookings` | Rental bookings, duration units, server-calculated amounts, status & odometer readings |
| `payments` | Academic payment simulation records (`transaction_id`, `payment_method`, `payment_status`) |
| `rental_history` | Completed trip distance logs (`pickup_odometer`, `return_odometer`, `distance_travelled`) |
| `maintenance_records` | Vehicle servicing logs (`service_date`, `service_cost`, `description`) |
| `reviews` | Customer ratings (1–5) and reviews per vehicle |

---

## 9. Project Folder Structure

```text
driveon-vehicle-rental-system/
├── database/
│   ├── schema.sql
│   └── data.sql
├── screenshots/
│   ├── mobile-vehicle-explorer.png
│   └── README.md
├── src/
│   ├── main/
│   │   ├── java/com/driveon/
│   │   │   ├── config/          # DataSeeder, WebConfig
│   │   │   ├── controller/      # REST API controllers
│   │   │   ├── dto/             # Request & response DTOs
│   │   │   ├── entity/          # JPA OOPS entity hierarchy
│   │   │   ├── exception/       # Custom exceptions & GlobalExceptionHandler
│   │   │   ├── model/           # Rental interface, PriceBreakdown, enums
│   │   │   ├── repository/      # Spring Data JPA repositories
│   │   │   ├── security/        # JWT provider, filter & SecurityConfig
│   │   │   ├── service/         # FleetManager, RentalService, PricingEngine, etc.
│   │   │   └── DriveOnApplication.java
│   │   └── resources/
│   │       ├── static/          # HTML5, CSS3, JS, SVG vehicle assets
│   │       ├── application.properties
│   │       ├── application.properties.example
│   │       ├── data.sql
│   │       └── schema.sql
│   └── test/
│       └── java/com/driveon/
│           └── DriveOnIntegrationTests.java
├── .gitignore
├── application.properties.example
├── pom.xml
├── start-driveon.ps1
└── README.md
```

---

## 10. Installation Instructions

### Prerequisites
- **Java Development Kit (JDK) 17+**
- **Apache Maven 3.8+**
- **MySQL Server 8.x**
- **Git**

### Clone the Repository
```bash
git clone https://github.com/gowshik-07/vehicle-.git
cd vehicle-
```

---

## 11. MySQL Configuration

1. Start your MySQL Server on port `3306`.
2. Create the database (or let Hibernate create it automatically via `createDatabaseIfNotExist=true`):
   ```sql
   CREATE DATABASE IF NOT EXISTS driveon_db;
   ```
3. Configure your local credentials securely using **either**:
   - **Option 1 (Environment Variables):**
     ```bash
     export DB_USERNAME=your_mysql_username
     export DB_PASSWORD=your_mysql_password
     export JWT_SECRET=replace_with_a_strong_random_secret_at_least_32_characters_long
     ```
   - **Option 2 (Local Properties File — Gitignored):**
     Copy `application.properties.example` to `src/main/resources/application-local.properties` and fill in your local values:
     ```properties
     DB_USERNAME=your_mysql_username
     DB_PASSWORD=your_mysql_password
     JWT_SECRET=replace_with_a_strong_random_secret_at_least_32_characters_long
     ```

---

## 12. How to Run the Spring Boot Backend

Run tests and start the Spring Boot server via Maven:

```bash
mvn test
mvn spring-boot:run
```

On Windows PowerShell (when using local tools), you can also run:
```powershell
.\start-driveon.ps1
```

The backend API and static web server will start at **`http://localhost:8080`**. On first startup, `DataSeeder` automatically populates category pricing, 12 sample vehicles, demo users, sample completed bookings, payments, maintenance logs, and reviews.

---

## 13. How to Run the Frontend

The frontend (`HTML5`, `CSS3`, `Bootstrap 5`, `Chart.js`, `JavaScript`) is served directly by Spring Boot from `src/main/resources/static/`:

- **Home Page:** `http://localhost:8080/index.html`
- **Explore Vehicles:** `http://localhost:8080/vehicles.html`
- **Vehicle Details:** `http://localhost:8080/vehicle-details.html?id=1`
- **Booking Wizard:** `http://localhost:8080/booking.html`
- **Login / Register:** `http://localhost:8080/login.html` | `http://localhost:8080/register.html`
- **Customer Dashboard:** `http://localhost:8080/customer-dashboard.html`
- **Admin Dashboard:** `http://localhost:8080/admin-dashboard.html`

### Deploying Full-Stack (Java + MySQL) to Railway

This repository includes a multi-stage [`Dockerfile`](Dockerfile) and [`railway.json`](railway.json) for one-click cloud deployment from GitHub:

1. Create a new project in **Railway** and add a **MySQL** database service.
2. Add a service from GitHub (`https://github.com/gowshik-07/vehicle-`) — Railway detects `Dockerfile` and `railway.json` automatically.
3. In the Spring Boot service **Variables** tab, link the MySQL reference variables (`MYSQLHOST`, `MYSQLPORT`, `MYSQLDATABASE`, `MYSQLUSER`, `MYSQLPASSWORD`) and set a strong `JWT_SECRET` (at least 32 characters).
4. Generate a public domain in Railway **Settings -> Networking** to access the live full-stack application.

---

## 14. Sample Login Instructions (Safe Demo Credentials)

> **Security Note:** The seeded demo accounts below are intended **strictly for local academic demonstration**. Change all default passwords and rotate `JWT_SECRET` before deploying to any shared or production environment.

| Role | Demo Email | Demo Password | Access |
| :--- | :--- | :--- | :--- |
| **Administrator** | `admin@driveon.com` | `Admin@123` | Full Admin Console, Fleet, Pricing, Mileage & Reports |
| **Customer 1** | `aarav@driveon.com` | `Customer@123` | Customer Booking, Payment Simulation & Dashboard |
| **Customer 2** | `priya@driveon.com` | `Customer@123` | Customer Booking, Payment Simulation & Dashboard |

You can also click **Demo Customer** or **Demo Admin** on `/login.html` or register a brand-new customer account via `/register.html`.

---

## 15. Screenshots

Live responsive captures are stored in the [`screenshots/`](screenshots/) directory:

![DRIVEON Mobile Vehicle Explorer](screenshots/mobile-vehicle-explorer.png)

*Responsive mobile view (`390×844`) of the DRIVEON Vehicle Explorer (`/vehicles.html`).*

---

## 16. Future Enhancements

- Real payment gateway integration (Razorpay / Stripe webhooks) replacing academic simulation.
- Automated email/SMS booking confirmations and return reminders.
- GPS telemetry & geofencing integration for live fleet location tracking.
- Digital KYC & driving licence OCR verification during customer onboarding.
- Multi-branch hub pickup/drop-off support and dynamic surge pricing.

---

## 17. Author Information

- **Author:** `[Your Name]`
- **Roll Number / Student ID:** `[Your Roll Number]`
- **Course / Project:** Object-Oriented Programming (OOPS) Mini Project
- **Institution:** `[Your College / University Name]`
- **GitHub:** `https://github.com/gowshik-07/vehicle-`
