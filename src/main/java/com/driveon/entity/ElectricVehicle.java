package com.driveon.entity;

import com.driveon.model.FuelType;
import com.driveon.model.VehicleCategory;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.math.BigDecimal;

/**
 * Inheritance & Polymorphism Pillar: ElectricVehicle extends Vehicle.
 */
@Entity
@DiscriminatorValue("ELECTRIC_VEHICLE")
public class ElectricVehicle extends Vehicle {

    @Column(name = "battery_capacity")
    private Double batteryCapacity = 30.0;

    @Column(name = "range_per_charge")
    private Integer rangePerCharge = 250;

    public ElectricVehicle() {
        super();
    }

    public ElectricVehicle(String brand, String model, String registrationNumber,
                           double mileage, boolean availability, BigDecimal hourlyRate,
                           BigDecimal dailyRate, BigDecimal securityDeposit,
                           Double batteryCapacity, Integer rangePerCharge) {
        super(brand, model, registrationNumber, FuelType.ELECTRIC, mileage, availability,
                hourlyRate, dailyRate, securityDeposit);
        setBatteryCapacity(batteryCapacity);
        setRangePerCharge(rangePerCharge);
    }

    @Override
    public VehicleCategory getVehicleCategory() {
        return VehicleCategory.ELECTRIC_VEHICLE;
    }

    @Override
    public String getCategoryDisplayName() {
        return "Electric Vehicle";
    }

    @Override
    public String getSpecificationSummary() {
        return (batteryCapacity != null ? batteryCapacity : 30.0) + " kWh Battery • "
                + (rangePerCharge != null ? rangePerCharge : 250) + " km/charge";
    }

    @Override
    public int getDefaultServiceIntervalKm() {
        return 12000;
    }

    @Override
    public String getMileageUnitLabel() {
        return "km/charge";
    }

    public Double getBatteryCapacity() {
        return batteryCapacity;
    }

    public void setBatteryCapacity(Double batteryCapacity) {
        if (batteryCapacity != null && batteryCapacity <= 0) {
            throw new IllegalArgumentException("Battery capacity must be positive.");
        }
        this.batteryCapacity = batteryCapacity != null ? batteryCapacity : 30.0;
    }

    public Integer getRangePerCharge() {
        return rangePerCharge;
    }

    public void setRangePerCharge(Integer rangePerCharge) {
        if (rangePerCharge != null && rangePerCharge <= 0) {
            throw new IllegalArgumentException("Range per charge must be positive.");
        }
        this.rangePerCharge = rangePerCharge != null ? rangePerCharge : 250;
    }
}
