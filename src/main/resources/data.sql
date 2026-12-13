-- ============================================================================
-- DRIVEON - Sample Reference Seed Data (MySQL)
-- Note: The Spring Boot DataSeeder also seeds these records idempotently
-- with live BCrypt password hashes on startup.
-- ============================================================================

USE driveon_db;

INSERT IGNORE INTO pricing (category, hourly_rate, daily_rate, security_deposit, discount_percent, additional_fee, late_fee_per_hour)
VALUES
('CAR', 250.00, 2500.00, 5000.00, 0.00, 150.00, 300.00),
('SCOOTER', 40.00, 400.00, 1000.00, 0.00, 30.00, 60.00),
('MOTORCYCLE', 80.00, 800.00, 2000.00, 0.00, 50.00, 100.00),
('ELECTRIC_VEHICLE', 200.00, 1800.00, 3500.00, 5.00, 100.00, 220.00);
