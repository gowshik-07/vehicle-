-- ============================================================================
-- DRIVEON - Vehicle Rental & Fleet Management System
-- Normalized MySQL Database Schema
-- ============================================================================

CREATE DATABASE IF NOT EXISTS driveon_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE driveon_db;

-- 1. Users (Base Table)
CREATE TABLE IF NOT EXISTS users (
    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 2. Customers (Inherits from Users)
CREATE TABLE IF NOT EXISTS customers (
    user_id BIGINT PRIMARY KEY,
    driving_license VARCHAR(50) NOT NULL UNIQUE,
    address VARCHAR(255) NOT NULL,
    CONSTRAINT fk_customer_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 3. Admins (Inherits from Users)
CREATE TABLE IF NOT EXISTS admins (
    user_id BIGINT PRIMARY KEY,
    admin_role VARCHAR(50) NOT NULL DEFAULT 'SUPER_ADMIN',
    CONSTRAINT fk_admin_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 4. Pricing (Category-wise Tariffs & Additional Charge Configuration)
CREATE TABLE IF NOT EXISTS pricing (
    pricing_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category VARCHAR(30) NOT NULL UNIQUE,
    hourly_rate DECIMAL(10, 2) NOT NULL,
    daily_rate DECIMAL(10, 2) NOT NULL,
    security_deposit DECIMAL(10, 2) NOT NULL,
    discount_percent DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    additional_fee DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    late_fee_per_hour DECIMAL(10, 2) NOT NULL DEFAULT 100.00,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 5. Vehicles (Polymorphic Single-Table Hierarchy: CAR, SCOOTER, MOTORCYCLE, ELECTRIC_VEHICLE)
CREATE TABLE IF NOT EXISTS vehicles (
    vehicle_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category VARCHAR(30) NOT NULL,
    brand VARCHAR(80) NOT NULL,
    model VARCHAR(100) NOT NULL,
    registration_number VARCHAR(30) NOT NULL UNIQUE,
    fuel_type VARCHAR(30) NOT NULL,
    mileage DOUBLE NOT NULL,
    availability BOOLEAN NOT NULL DEFAULT TRUE,
    hourly_rate DECIMAL(10, 2) NOT NULL,
    daily_rate DECIMAL(10, 2) NOT NULL,
    security_deposit DECIMAL(10, 2) NOT NULL DEFAULT 2000.00,
    image_url VARCHAR(500),
    gallery_images TEXT,
    description TEXT,
    color VARCHAR(40),
    year_of_manufacture INT,
    current_odometer DOUBLE NOT NULL DEFAULT 0.0,
    previous_odometer DOUBLE NOT NULL DEFAULT 0.0,
    total_distance_travelled DOUBLE NOT NULL DEFAULT 0.0,
    last_service_date DATE,
    next_service_due DOUBLE NOT NULL DEFAULT 5000.0,
    maintenance_status VARCHAR(30) NOT NULL DEFAULT 'OPERATIONAL',
    seating_capacity INT,
    transmission VARCHAR(30),
    engine_capacity INT,
    battery_capacity DOUBLE,
    range_per_charge INT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 6. Bookings
CREATE TABLE IF NOT EXISTS bookings (
    booking_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_code VARCHAR(30) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    start_date_time DATETIME NOT NULL,
    end_date_time DATETIME NOT NULL,
    rental_type VARCHAR(20) NOT NULL,
    duration_units BIGINT NOT NULL,
    base_rental_amount DECIMAL(10, 2) NOT NULL,
    additional_charges DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    security_deposit DECIMAL(10, 2) NOT NULL,
    total_amount DECIMAL(10, 2) NOT NULL,
    booking_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    payment_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    pickup_odometer DOUBLE,
    return_odometer DOUBLE,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_booking_customer FOREIGN KEY (customer_id) REFERENCES customers(user_id),
    CONSTRAINT fk_booking_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(vehicle_id)
);

-- 7. Payments (Academic Simulation - No real card data stored)
CREATE TABLE IF NOT EXISTS payments (
    payment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_id VARCHAR(50) NOT NULL UNIQUE,
    booking_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    payment_status VARCHAR(20) NOT NULL,
    payment_reference VARCHAR(100),
    paid_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id),
    CONSTRAINT fk_payment_customer FOREIGN KEY (customer_id) REFERENCES customers(user_id)
);

-- 8. Rental History (Mileage & Completion Logs)
CREATE TABLE IF NOT EXISTS rental_history (
    history_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    pickup_odometer DOUBLE NOT NULL,
    return_odometer DOUBLE NOT NULL,
    distance_travelled DOUBLE NOT NULL,
    completed_at DATETIME NOT NULL,
    remarks VARCHAR(500),
    CONSTRAINT fk_history_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id),
    CONSTRAINT fk_history_customer FOREIGN KEY (customer_id) REFERENCES customers(user_id),
    CONSTRAINT fk_history_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(vehicle_id)
);

-- 9. Maintenance Records
CREATE TABLE IF NOT EXISTS maintenance_records (
    maintenance_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    service_date DATE NOT NULL,
    service_cost DECIMAL(10, 2) NOT NULL,
    description VARCHAR(500) NOT NULL,
    odometer_at_service DOUBLE,
    next_service_due_odometer DOUBLE,
    status VARCHAR(30) NOT NULL DEFAULT 'COMPLETED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_maintenance_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(vehicle_id) ON DELETE CASCADE
);

-- 10. Reviews
CREATE TABLE IF NOT EXISTS reviews (
    review_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    rating INT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment VARCHAR(500) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_review_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(vehicle_id) ON DELETE CASCADE,
    CONSTRAINT fk_review_customer FOREIGN KEY (customer_id) REFERENCES customers(user_id) ON DELETE CASCADE
);
