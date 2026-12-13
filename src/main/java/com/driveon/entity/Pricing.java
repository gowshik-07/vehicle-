package com.driveon.entity;

import com.driveon.model.VehicleCategory;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "pricing")
public class Pricing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "pricing_id")
    private Long pricingId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, unique = true, length = 30)
    private VehicleCategory category;

    @Column(name = "hourly_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal hourlyRate;

    @Column(name = "daily_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal dailyRate;

    @Column(name = "security_deposit", nullable = false, precision = 10, scale = 2)
    private BigDecimal securityDeposit;

    @Column(name = "discount_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal discountPercent = BigDecimal.ZERO;

    @Column(name = "additional_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal additionalFee = BigDecimal.ZERO;

    @Column(name = "late_fee_per_hour", nullable = false, precision = 10, scale = 2)
    private BigDecimal lateFeePerHour = BigDecimal.valueOf(100);

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Pricing() {
    }

    public Pricing(VehicleCategory category, BigDecimal hourlyRate, BigDecimal dailyRate,
                   BigDecimal securityDeposit, BigDecimal discountPercent,
                   BigDecimal additionalFee, BigDecimal lateFeePerHour) {
        this.category = category;
        setHourlyRate(hourlyRate);
        setDailyRate(dailyRate);
        setSecurityDeposit(securityDeposit);
        setDiscountPercent(discountPercent);
        setAdditionalFee(additionalFee);
        setLateFeePerHour(lateFeePerHour);
    }

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getPricingId() {
        return pricingId;
    }

    public void setPricingId(Long pricingId) {
        this.pricingId = pricingId;
    }

    public VehicleCategory getCategory() {
        return category;
    }

    public void setCategory(VehicleCategory category) {
        this.category = category;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(BigDecimal hourlyRate) {
        if (hourlyRate == null || hourlyRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Hourly rate must be positive.");
        }
        this.hourlyRate = hourlyRate;
    }

    public BigDecimal getDailyRate() {
        return dailyRate;
    }

    public void setDailyRate(BigDecimal dailyRate) {
        if (dailyRate == null || dailyRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Daily rate must be positive.");
        }
        this.dailyRate = dailyRate;
    }

    public BigDecimal getSecurityDeposit() {
        return securityDeposit;
    }

    public void setSecurityDeposit(BigDecimal securityDeposit) {
        if (securityDeposit == null || securityDeposit.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Security deposit cannot be negative.");
        }
        this.securityDeposit = securityDeposit;
    }

    public BigDecimal getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(BigDecimal discountPercent) {
        if (discountPercent == null || discountPercent.compareTo(BigDecimal.ZERO) < 0
                || discountPercent.compareTo(BigDecimal.valueOf(90)) > 0) {
            throw new IllegalArgumentException("Discount percent must be between 0 and 90.");
        }
        this.discountPercent = discountPercent;
    }

    public BigDecimal getAdditionalFee() {
        return additionalFee;
    }

    public void setAdditionalFee(BigDecimal additionalFee) {
        if (additionalFee == null || additionalFee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Additional fee cannot be negative.");
        }
        this.additionalFee = additionalFee;
    }

    public BigDecimal getLateFeePerHour() {
        return lateFeePerHour;
    }

    public void setLateFeePerHour(BigDecimal lateFeePerHour) {
        if (lateFeePerHour == null || lateFeePerHour.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Late fee cannot be negative.");
        }
        this.lateFeePerHour = lateFeePerHour;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
