package com.driveon.model;

public enum VehicleCategory {
    CAR("Car"),
    SCOOTER("Scooter"),
    MOTORCYCLE("Motorcycle"),
    ELECTRIC_VEHICLE("Electric Vehicle");

    private final String displayName;

    VehicleCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
