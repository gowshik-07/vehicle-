package com.driveon.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public class PricingUpdateRequest {
    @NotNull(message = "Hourly rate is required")
    @Positive(message = "Hourly rate must be positive")
    private BigDecimal hourlyRate;

    @NotNull(message = "Daily rate is required")
    @Positive(message = "Daily rate must be positive")
    private BigDecimal dailyRate;

    @NotNull(message = "Security deposit is required")
    @PositiveOrZero(message = "Security deposit cannot be negative")
    private BigDecimal securityDeposit;

    @PositiveOrZero(message = "Discount percent cannot be negative")
    private BigDecimal discountPercent = BigDecimal.ZERO;

    @PositiveOrZero(message = "Additional fee cannot be negative")
    private BigDecimal additionalFee = BigDecimal.ZERO;

    @PositiveOrZero(message = "Late fee cannot be negative")
    private BigDecimal lateFeePerHour = BigDecimal.valueOf(100);

    private boolean applyToExistingVehicles = true;

    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }
    public BigDecimal getDailyRate() { return dailyRate; }
    public void setDailyRate(BigDecimal dailyRate) { this.dailyRate = dailyRate; }
    public BigDecimal getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(BigDecimal securityDeposit) { this.securityDeposit = securityDeposit; }
    public BigDecimal getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(BigDecimal discountPercent) { this.discountPercent = discountPercent; }
    public BigDecimal getAdditionalFee() { return additionalFee; }
    public void setAdditionalFee(BigDecimal additionalFee) { this.additionalFee = additionalFee; }
    public BigDecimal getLateFeePerHour() { return lateFeePerHour; }
    public void setLateFeePerHour(BigDecimal lateFeePerHour) { this.lateFeePerHour = lateFeePerHour; }
    public boolean isApplyToExistingVehicles() { return applyToExistingVehicles; }
    public void setApplyToExistingVehicles(boolean applyToExistingVehicles) { this.applyToExistingVehicles = applyToExistingVehicles; }
}
