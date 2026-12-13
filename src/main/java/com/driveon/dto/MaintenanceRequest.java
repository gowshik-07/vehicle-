package com.driveon.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;

public class MaintenanceRequest {
    @NotNull(message = "Service date is required")
    private LocalDate serviceDate;

    @NotNull(message = "Service cost is required")
    @PositiveOrZero(message = "Service cost cannot be negative")
    private BigDecimal serviceCost;

    @NotBlank(message = "Service description is required")
    private String description;

    @PositiveOrZero(message = "Odometer reading cannot be negative")
    private Double odometerAtService;

    @PositiveOrZero(message = "Next service due odometer cannot be negative")
    private Double nextServiceDueOdometer;

    private String status = "COMPLETED";

    public LocalDate getServiceDate() { return serviceDate; }
    public void setServiceDate(LocalDate serviceDate) { this.serviceDate = serviceDate; }
    public BigDecimal getServiceCost() { return serviceCost; }
    public void setServiceCost(BigDecimal serviceCost) { this.serviceCost = serviceCost; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Double getOdometerAtService() { return odometerAtService; }
    public void setOdometerAtService(Double odometerAtService) { this.odometerAtService = odometerAtService; }
    public Double getNextServiceDueOdometer() { return nextServiceDueOdometer; }
    public void setNextServiceDueOdometer(Double nextServiceDueOdometer) { this.nextServiceDueOdometer = nextServiceDueOdometer; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
