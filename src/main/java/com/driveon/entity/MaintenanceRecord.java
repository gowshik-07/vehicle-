package com.driveon.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "maintenance_records")
public class MaintenanceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "maintenance_id")
    private Long maintenanceId;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    @Column(name = "service_cost", nullable = false, precision = 10, scale = 2)
    private BigDecimal serviceCost;

    @Column(name = "description", nullable = false, length = 500)
    private String description;

    @Column(name = "odometer_at_service")
    private Double odometerAtService;

    @Column(name = "next_service_due_odometer")
    private Double nextServiceDueOdometer;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "COMPLETED";

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public MaintenanceRecord() {
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getMaintenanceId() {
        return maintenanceId;
    }

    public void setMaintenanceId(Long maintenanceId) {
        this.maintenanceId = maintenanceId;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public void setVehicle(Vehicle vehicle) {
        this.vehicle = vehicle;
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public void setServiceDate(LocalDate serviceDate) {
        this.serviceDate = serviceDate;
    }

    public BigDecimal getServiceCost() {
        return serviceCost;
    }

    public void setServiceCost(BigDecimal serviceCost) {
        if (serviceCost == null || serviceCost.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Service cost cannot be negative.");
        }
        this.serviceCost = serviceCost;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Service description is required.");
        }
        this.description = description.trim();
    }

    public Double getOdometerAtService() {
        return odometerAtService;
    }

    public void setOdometerAtService(Double odometerAtService) {
        this.odometerAtService = odometerAtService;
    }

    public Double getNextServiceDueOdometer() {
        return nextServiceDueOdometer;
    }

    public void setNextServiceDueOdometer(Double nextServiceDueOdometer) {
        this.nextServiceDueOdometer = nextServiceDueOdometer;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
