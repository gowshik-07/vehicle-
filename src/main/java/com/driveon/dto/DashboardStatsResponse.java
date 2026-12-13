package com.driveon.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class DashboardStatsResponse {
    private long totalVehicles;
    private long availableVehicles;
    private long rentedVehicles;
    private long maintenanceVehicles;
    private long totalCustomers;
    private long totalBookings;
    private long activeRentals;
    private long pendingBookings;
    private BigDecimal totalRevenue;

    private List<Map<String, Object>> monthlyRevenue;
    private Map<String, Long> categoryDistribution;
    private Map<String, Long> bookingStatusCounts;
    private List<Map<String, Object>> vehicleUtilization;

    public long getTotalVehicles() { return totalVehicles; }
    public void setTotalVehicles(long totalVehicles) { this.totalVehicles = totalVehicles; }
    public long getAvailableVehicles() { return availableVehicles; }
    public void setAvailableVehicles(long availableVehicles) { this.availableVehicles = availableVehicles; }
    public long getRentedVehicles() { return rentedVehicles; }
    public void setRentedVehicles(long rentedVehicles) { this.rentedVehicles = rentedVehicles; }
    public long getMaintenanceVehicles() { return maintenanceVehicles; }
    public void setMaintenanceVehicles(long maintenanceVehicles) { this.maintenanceVehicles = maintenanceVehicles; }
    public long getTotalCustomers() { return totalCustomers; }
    public void setTotalCustomers(long totalCustomers) { this.totalCustomers = totalCustomers; }
    public long getTotalBookings() { return totalBookings; }
    public void setTotalBookings(long totalBookings) { this.totalBookings = totalBookings; }
    public long getActiveRentals() { return activeRentals; }
    public void setActiveRentals(long activeRentals) { this.activeRentals = activeRentals; }
    public long getPendingBookings() { return pendingBookings; }
    public void setPendingBookings(long pendingBookings) { this.pendingBookings = pendingBookings; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
    public List<Map<String, Object>> getMonthlyRevenue() { return monthlyRevenue; }
    public void setMonthlyRevenue(List<Map<String, Object>> monthlyRevenue) { this.monthlyRevenue = monthlyRevenue; }
    public Map<String, Long> getCategoryDistribution() { return categoryDistribution; }
    public void setCategoryDistribution(Map<String, Long> categoryDistribution) { this.categoryDistribution = categoryDistribution; }
    public Map<String, Long> getBookingStatusCounts() { return bookingStatusCounts; }
    public void setBookingStatusCounts(Map<String, Long> bookingStatusCounts) { this.bookingStatusCounts = bookingStatusCounts; }
    public List<Map<String, Object>> getVehicleUtilization() { return vehicleUtilization; }
    public void setVehicleUtilization(List<Map<String, Object>> vehicleUtilization) { this.vehicleUtilization = vehicleUtilization; }
}
