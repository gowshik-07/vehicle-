package com.driveon.dto;

import com.driveon.model.FuelType;
import com.driveon.model.MaintenanceStatus;
import com.driveon.model.TransmissionType;
import com.driveon.model.VehicleCategory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class VehicleResponse {
    private Long vehicleId;
    private VehicleCategory category;
    private String categoryDisplayName;
    private String brand;
    private String model;
    private String fullName;
    private String registrationNumber; // Masked for customer, full for admin
    private FuelType fuelType;
    private double mileage;
    private String mileageUnitLabel;
    private boolean availability;
    private BigDecimal hourlyRate;
    private BigDecimal dailyRate;
    private BigDecimal securityDeposit;
    private String imageUrl;
    private List<String> galleryImages;
    private String description;
    private String color;
    private Integer yearOfManufacture;
    private String specificationSummary;

    // Subtype fields
    private Integer seatingCapacity;
    private TransmissionType transmission;
    private Integer engineCapacity;
    private Double batteryCapacity;
    private Integer rangePerCharge;

    // Fleet & Odometer tracking
    private double currentOdometer;
    private double previousOdometer;
    private double totalDistanceTravelled;
    private LocalDate lastServiceDate;
    private double nextServiceDue;
    private MaintenanceStatus maintenanceStatus;
    private boolean needsServicing;
    private Double averageRating;
    private Integer reviewCount;

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public VehicleCategory getCategory() { return category; }
    public void setCategory(VehicleCategory category) { this.category = category; }
    public String getCategoryDisplayName() { return categoryDisplayName; }
    public void setCategoryDisplayName(String categoryDisplayName) { this.categoryDisplayName = categoryDisplayName; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }
    public FuelType getFuelType() { return fuelType; }
    public void setFuelType(FuelType fuelType) { this.fuelType = fuelType; }
    public double getMileage() { return mileage; }
    public void setMileage(double mileage) { this.mileage = mileage; }
    public String getMileageUnitLabel() { return mileageUnitLabel; }
    public void setMileageUnitLabel(String mileageUnitLabel) { this.mileageUnitLabel = mileageUnitLabel; }
    public boolean isAvailability() { return availability; }
    public void setAvailability(boolean availability) { this.availability = availability; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }
    public BigDecimal getDailyRate() { return dailyRate; }
    public void setDailyRate(BigDecimal dailyRate) { this.dailyRate = dailyRate; }
    public BigDecimal getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(BigDecimal securityDeposit) { this.securityDeposit = securityDeposit; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public List<String> getGalleryImages() { return galleryImages; }
    public void setGalleryImages(List<String> galleryImages) { this.galleryImages = galleryImages; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public Integer getYearOfManufacture() { return yearOfManufacture; }
    public void setYearOfManufacture(Integer yearOfManufacture) { this.yearOfManufacture = yearOfManufacture; }
    public String getSpecificationSummary() { return specificationSummary; }
    public void setSpecificationSummary(String specificationSummary) { this.specificationSummary = specificationSummary; }
    public Integer getSeatingCapacity() { return seatingCapacity; }
    public void setSeatingCapacity(Integer seatingCapacity) { this.seatingCapacity = seatingCapacity; }
    public TransmissionType getTransmission() { return transmission; }
    public void setTransmission(TransmissionType transmission) { this.transmission = transmission; }
    public Integer getEngineCapacity() { return engineCapacity; }
    public void setEngineCapacity(Integer engineCapacity) { this.engineCapacity = engineCapacity; }
    public Double getBatteryCapacity() { return batteryCapacity; }
    public void setBatteryCapacity(Double batteryCapacity) { this.batteryCapacity = batteryCapacity; }
    public Integer getRangePerCharge() { return rangePerCharge; }
    public void setRangePerCharge(Integer rangePerCharge) { this.rangePerCharge = rangePerCharge; }
    public double getCurrentOdometer() { return currentOdometer; }
    public void setCurrentOdometer(double currentOdometer) { this.currentOdometer = currentOdometer; }
    public double getPreviousOdometer() { return previousOdometer; }
    public void setPreviousOdometer(double previousOdometer) { this.previousOdometer = previousOdometer; }
    public double getTotalDistanceTravelled() { return totalDistanceTravelled; }
    public void setTotalDistanceTravelled(double totalDistanceTravelled) { this.totalDistanceTravelled = totalDistanceTravelled; }
    public LocalDate getLastServiceDate() { return lastServiceDate; }
    public void setLastServiceDate(LocalDate lastServiceDate) { this.lastServiceDate = lastServiceDate; }
    public double getNextServiceDue() { return nextServiceDue; }
    public void setNextServiceDue(double nextServiceDue) { this.nextServiceDue = nextServiceDue; }
    public MaintenanceStatus getMaintenanceStatus() { return maintenanceStatus; }
    public void setMaintenanceStatus(MaintenanceStatus maintenanceStatus) { this.maintenanceStatus = maintenanceStatus; }
    public boolean isNeedsServicing() { return needsServicing; }
    public void setNeedsServicing(boolean needsServicing) { this.needsServicing = needsServicing; }
    public Double getAverageRating() { return averageRating; }
    public void setAverageRating(Double averageRating) { this.averageRating = averageRating; }
    public Integer getReviewCount() { return reviewCount; }
    public void setReviewCount(Integer reviewCount) { this.reviewCount = reviewCount; }
}
