package com.driveon.dto;

import com.driveon.model.RentalType;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public class PriceCalculationRequest {
    @NotNull(message = "Vehicle ID is required")
    private Long vehicleId;

    @NotNull(message = "Rental type is required")
    private RentalType rentalType;

    @NotNull(message = "Pickup date and time is required")
    private LocalDateTime startDateTime;

    @NotNull(message = "Return date and time is required")
    private LocalDateTime endDateTime;

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public RentalType getRentalType() { return rentalType; }
    public void setRentalType(RentalType rentalType) { this.rentalType = rentalType; }
    public LocalDateTime getStartDateTime() { return startDateTime; }
    public void setStartDateTime(LocalDateTime startDateTime) { this.startDateTime = startDateTime; }
    public LocalDateTime getEndDateTime() { return endDateTime; }
    public void setEndDateTime(LocalDateTime endDateTime) { this.endDateTime = endDateTime; }
}
