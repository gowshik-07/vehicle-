package com.driveon.entity;

import com.driveon.model.FuelType;
import com.driveon.model.MaintenanceStatus;
import com.driveon.model.RentalType;
import com.driveon.model.VehicleCategory;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Abstraction, Inheritance, Encapsulation & Polymorphism Pillar:
 * Abstract base Vehicle class extended by Car, Scooter, Motorcycle, and ElectricVehicle.
 */
@Entity
@Table(name = "vehicles")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "category", discriminatorType = DiscriminatorType.STRING)
public abstract class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "vehicle_id")
    private Long vehicleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", insertable = false, updatable = false)
    private VehicleCategory category;

    @Column(name = "brand", nullable = false, length = 80)
    private String brand;

    @Column(name = "model", nullable = false, length = 100)
    private String model;

    @Column(name = "registration_number", nullable = false, unique = true, length = 30)
    private String registrationNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "fuel_type", nullable = false, length = 30)
    private FuelType fuelType;

    @Column(name = "mileage", nullable = false)
    private double mileage;

    @Column(name = "availability", nullable = false)
    private boolean availability = true;

    @Column(name = "hourly_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal hourlyRate;

    @Column(name = "daily_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal dailyRate;

    @Column(name = "security_deposit", nullable = false, precision = 10, scale = 2)
    private BigDecimal securityDeposit = BigDecimal.valueOf(2000);

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "gallery_images", columnDefinition = "TEXT")
    private String galleryImages;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "color", length = 40)
    private String color;

    @Column(name = "year_of_manufacture")
    private Integer yearOfManufacture;

    @Column(name = "current_odometer", nullable = false)
    private double currentOdometer = 0.0;

    @Column(name = "previous_odometer", nullable = false)
    private double previousOdometer = 0.0;

    @Column(name = "total_distance_travelled", nullable = false)
    private double totalDistanceTravelled = 0.0;

    @Column(name = "last_service_date")
    private LocalDate lastServiceDate;

    @Column(name = "next_service_due", nullable = false)
    private double nextServiceDue = 5000.0;

    @Enumerated(EnumType.STRING)
    @Column(name = "maintenance_status", nullable = false, length = 30)
    private MaintenanceStatus maintenanceStatus = MaintenanceStatus.OPERATIONAL;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Vehicle() {
    }

    protected Vehicle(String brand, String model, String registrationNumber, FuelType fuelType,
                      double mileage, boolean availability, BigDecimal hourlyRate,
                      BigDecimal dailyRate, BigDecimal securityDeposit) {
        setBrand(brand);
        setModel(model);
        setRegistrationNumber(registrationNumber);
        setFuelType(fuelType);
        setMileage(mileage);
        setAvailability(availability);
        setHourlyRate(hourlyRate);
        setDailyRate(dailyRate);
        setSecurityDeposit(securityDeposit);
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    // --- Abstract & Polymorphic methods ---

    public abstract VehicleCategory getVehicleCategory();

    public abstract String getCategoryDisplayName();

    public abstract String getSpecificationSummary();

    public abstract int getDefaultServiceIntervalKm();

    /**
     * Polymorphic mileage label (overridden by ElectricVehicle for km/charge).
     */
    public String getMileageUnitLabel() {
        return "km/l";
    }

    /**
     * Polymorphic base tariff calculation from a generic Vehicle reference.
     */
    public BigDecimal calculateBaseTariff(RentalType rentalType, long durationUnits) {
        if (durationUnits <= 0) {
            throw new IllegalArgumentException("Duration units must be greater than zero.");
        }
        BigDecimal rate = rentalType == RentalType.HOURLY ? hourlyRate : dailyRate;
        return rate.multiply(BigDecimal.valueOf(durationUnits));
    }

    /**
     * Partially masks registration number for customer privacy (e.g. KA-01-**-4521).
     */
    public String getMaskedRegistrationNumber() {
        if (registrationNumber == null || registrationNumber.length() < 4) {
            return "****";
        }
        int len = registrationNumber.length();
        return registrationNumber.substring(0, Math.min(4, len)) + "****" + registrationNumber.substring(len - 3);
    }

    /**
     * Updates odometer readings cleanly upon rental completion.
     */
    public double recordTripOdometer(double returnOdometer) {
        if (returnOdometer < this.currentOdometer) {
            throw new IllegalArgumentException(
                    "Return odometer (" + returnOdometer + ") cannot be less than pickup odometer (" + this.currentOdometer + ").");
        }
        double distanceTravelled = returnOdometer - this.currentOdometer;
        this.previousOdometer = this.currentOdometer;
        this.currentOdometer = returnOdometer;
        this.totalDistanceTravelled += distanceTravelled;

        if (this.currentOdometer >= this.nextServiceDue) {
            this.maintenanceStatus = MaintenanceStatus.SERVICE_DUE;
        }
        return distanceTravelled;
    }

    public boolean needsServicing() {
        return this.currentOdometer >= this.nextServiceDue
                || this.maintenanceStatus == MaintenanceStatus.SERVICE_DUE;
    }

    // --- Encapsulated Getters & Validated Setters ---

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public VehicleCategory getCategory() {
        return category != null ? category : getVehicleCategory();
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        if (brand == null || brand.isBlank()) {
            throw new IllegalArgumentException("Brand is required.");
        }
        this.brand = brand.trim();
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("Model is required.");
        }
        this.model = model.trim();
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        if (registrationNumber == null || registrationNumber.trim().length() < 4) {
            throw new IllegalArgumentException("Valid registration number is required.");
        }
        this.registrationNumber = registrationNumber.trim().toUpperCase();
    }

    public FuelType getFuelType() {
        return fuelType;
    }

    public void setFuelType(FuelType fuelType) {
        if (fuelType == null) {
            throw new IllegalArgumentException("Fuel type is required.");
        }
        this.fuelType = fuelType;
    }

    public double getMileage() {
        return mileage;
    }

    public void setMileage(double mileage) {
        if (mileage < 0) {
            throw new IllegalArgumentException("Mileage cannot be negative.");
        }
        this.mileage = mileage;
    }

    public boolean isAvailability() {
        return availability;
    }

    public void setAvailability(boolean availability) {
        this.availability = availability;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(BigDecimal hourlyRate) {
        if (hourlyRate == null || hourlyRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Hourly rate must be positive.");
        }
        this.hourlyRate = hourlyRate;
    }

    public BigDecimal getDailyRate() {
        return dailyRate;
    }

    public void setDailyRate(BigDecimal dailyRate) {
        if (dailyRate == null || dailyRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Daily rate must be positive.");
        }
        this.dailyRate = dailyRate;
    }

    public BigDecimal getSecurityDeposit() {
        return securityDeposit;
    }

    public void setSecurityDeposit(BigDecimal securityDeposit) {
        if (securityDeposit == null || securityDeposit.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Security deposit cannot be negative.");
        }
        this.securityDeposit = securityDeposit;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getGalleryImages() {
        return galleryImages;
    }

    public void setGalleryImages(String galleryImages) {
        this.galleryImages = galleryImages;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public Integer getYearOfManufacture() {
        return yearOfManufacture;
    }

    public void setYearOfManufacture(Integer yearOfManufacture) {
        this.yearOfManufacture = yearOfManufacture;
    }

    public double getCurrentOdometer() {
        return currentOdometer;
    }

    public void setCurrentOdometer(double currentOdometer) {
        if (currentOdometer < 0) {
            throw new IllegalArgumentException("Odometer reading cannot be negative.");
        }
        this.currentOdometer = currentOdometer;
    }

    public double getPreviousOdometer() {
        return previousOdometer;
    }

    public void setPreviousOdometer(double previousOdometer) {
        if (previousOdometer < 0) {
            throw new IllegalArgumentException("Previous odometer cannot be negative.");
        }
        this.previousOdometer = previousOdometer;
    }

    public double getTotalDistanceTravelled() {
        return totalDistanceTravelled;
    }

    public void setTotalDistanceTravelled(double totalDistanceTravelled) {
        if (totalDistanceTravelled < 0) {
            throw new IllegalArgumentException("Total distance cannot be negative.");
        }
        this.totalDistanceTravelled = totalDistanceTravelled;
    }

    public LocalDate getLastServiceDate() {
        return lastServiceDate;
    }

    public void setLastServiceDate(LocalDate lastServiceDate) {
        this.lastServiceDate = lastServiceDate;
    }

    public double getNextServiceDue() {
        return nextServiceDue;
    }

    public void setNextServiceDue(double nextServiceDue) {
        if (nextServiceDue < 0) {
            throw new IllegalArgumentException("Next service due odometer cannot be negative.");
        }
        this.nextServiceDue = nextServiceDue;
    }

    public MaintenanceStatus getMaintenanceStatus() {
        return maintenanceStatus;
    }

    public void setMaintenanceStatus(MaintenanceStatus maintenanceStatus) {
        this.maintenanceStatus = maintenanceStatus != null ? maintenanceStatus : MaintenanceStatus.OPERATIONAL;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
