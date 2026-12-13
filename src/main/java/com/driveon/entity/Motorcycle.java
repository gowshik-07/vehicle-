package com.driveon.entity;

import com.driveon.model.FuelType;
import com.driveon.model.VehicleCategory;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.math.BigDecimal;

/**
 * Inheritance & Polymorphism Pillar: Motorcycle extends Vehicle.
 */
@Entity
@DiscriminatorValue("MOTORCYCLE")
public class Motorcycle extends Vehicle {

    @Column(name = "engine_capacity")
    private Integer engineCapacity = 150;

    public Motorcycle() {
        super();
    }

    public Motorcycle(String brand, String model, String registrationNumber, FuelType fuelType,
                      double mileage, boolean availability, BigDecimal hourlyRate,
                      BigDecimal dailyRate, BigDecimal securityDeposit, Integer engineCapacity) {
        super(brand, model, registrationNumber, fuelType, mileage, availability, hourlyRate, dailyRate, securityDeposit);
        setEngineCapacity(engineCapacity);
    }

    @Override
    public VehicleCategory getVehicleCategory() {
        return VehicleCategory.MOTORCYCLE;
    }

    @Override
    public String getCategoryDisplayName() {
        return "Motorcycle";
    }

    @Override
    public String getSpecificationSummary() {
        return (engineCapacity != null ? engineCapacity : 150) + " cc • Manual Gear • " + getFuelType().name();
    }

    @Override
    public int getDefaultServiceIntervalKm() {
        return 4000;
    }

    public Integer getEngineCapacity() {
        return engineCapacity;
    }

    public void setEngineCapacity(Integer engineCapacity) {
        if (engineCapacity != null && engineCapacity <= 0) {
            throw new IllegalArgumentException("Engine capacity must be positive.");
        }
        this.engineCapacity = engineCapacity != null ? engineCapacity : 150;
    }
}
