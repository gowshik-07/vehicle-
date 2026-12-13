package com.driveon.entity;

import com.driveon.model.FuelType;
import com.driveon.model.TransmissionType;
import com.driveon.model.VehicleCategory;
import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Inheritance & Polymorphism Pillar: Car extends Vehicle.
 */
@Entity
@DiscriminatorValue("CAR")
public class Car extends Vehicle {

    @Column(name = "seating_capacity")
    private Integer seatingCapacity = 5;

    @Enumerated(EnumType.STRING)
    @Column(name = "transmission", length = 30)
    private TransmissionType transmission = TransmissionType.AUTOMATIC;

    public Car() {
        super();
    }

    public Car(String brand, String model, String registrationNumber, FuelType fuelType,
               double mileage, boolean availability, BigDecimal hourlyRate,
               BigDecimal dailyRate, BigDecimal securityDeposit,
               Integer seatingCapacity, TransmissionType transmission) {
        super(brand, model, registrationNumber, fuelType, mileage, availability, hourlyRate, dailyRate, securityDeposit);
        setSeatingCapacity(seatingCapacity);
        setTransmission(transmission);
    }

    @Override
    public VehicleCategory getVehicleCategory() {
        return VehicleCategory.CAR;
    }

    @Override
    public String getCategoryDisplayName() {
        return "Car";
    }

    @Override
    public String getSpecificationSummary() {
        return (seatingCapacity != null ? seatingCapacity : 5) + " Seats • "
                + (transmission != null ? transmission.name() : "AUTOMATIC") + " • "
                + getFuelType().name();
    }

    @Override
    public int getDefaultServiceIntervalKm() {
        return 10000;
    }

    public Integer getSeatingCapacity() {
        return seatingCapacity;
    }

    public void setSeatingCapacity(Integer seatingCapacity) {
        if (seatingCapacity != null && (seatingCapacity < 2 || seatingCapacity > 12)) {
            throw new IllegalArgumentException("Car seating capacity must be between 2 and 12.");
        }
        this.seatingCapacity = seatingCapacity != null ? seatingCapacity : 5;
    }

    public TransmissionType getTransmission() {
        return transmission;
    }

    public void setTransmission(TransmissionType transmission) {
        this.transmission = transmission != null ? transmission : TransmissionType.AUTOMATIC;
    }
}
