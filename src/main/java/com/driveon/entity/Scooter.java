package com.driveon.entity;

import com.driveon.model.FuelType;
import com.driveon.model.VehicleCategory;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.math.BigDecimal;

/**
 * Inheritance & Polymorphism Pillar: Scooter extends Vehicle.
 */
@Entity
@DiscriminatorValue("SCOOTER")
public class Scooter extends Vehicle {

    @Column(name = "engine_capacity")
    private Integer engineCapacity = 110;

    public Scooter() {
        super();
    }

    public Scooter(String brand, String model, String registrationNumber, FuelType fuelType,
                   double mileage, boolean availability, BigDecimal hourlyRate,
                   BigDecimal dailyRate, BigDecimal securityDeposit, Integer engineCapacity) {
        super(brand, model, registrationNumber, fuelType, mileage, availability, hourlyRate, dailyRate, securityDeposit);
        setEngineCapacity(engineCapacity);
    }

    @Override
    public VehicleCategory getVehicleCategory() {
        return VehicleCategory.SCOOTER;
    }

    @Override
    public String getCategoryDisplayName() {
        return "Scooter";
    }

    @Override
    public String getSpecificationSummary() {
        return (engineCapacity != null ? engineCapacity : 110) + " cc • Gearless • " + getFuelType().name();
    }

    @Override
    public int getDefaultServiceIntervalKm() {
        return 3000;
    }

    public Integer getEngineCapacity() {
        return engineCapacity;
    }

    public void setEngineCapacity(Integer engineCapacity) {
        if (engineCapacity != null && engineCapacity <= 0) {
            throw new IllegalArgumentException("Engine capacity must be positive.");
        }
        this.engineCapacity = engineCapacity != null ? engineCapacity : 110;
    }
}
