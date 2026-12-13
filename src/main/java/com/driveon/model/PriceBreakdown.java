package com.driveon.model;

import java.math.BigDecimal;

/**
 * Immutable value object representing a server-side rental price breakdown.
 */
public class PriceBreakdown {
    private RentalType rentalType;
    private long durationUnits;
    private BigDecimal unitRate;
    private BigDecimal baseRentalAmount;
    private BigDecimal additionalCharges;
    private BigDecimal discountAmount;
    private BigDecimal securityDeposit;
    private BigDecimal rentalSubtotalAfterDiscount;
    private BigDecimal finalPayableAmount;

    public PriceBreakdown() {
    }

    public PriceBreakdown(
            RentalType rentalType,
            long durationUnits,
            BigDecimal unitRate,
            BigDecimal baseRentalAmount,
            BigDecimal additionalCharges,
            BigDecimal discountAmount,
            BigDecimal securityDeposit,
            BigDecimal rentalSubtotalAfterDiscount,
            BigDecimal finalPayableAmount) {
        this.rentalType = rentalType;
        this.durationUnits = durationUnits;
        this.unitRate = unitRate;
        this.baseRentalAmount = baseRentalAmount;
        this.additionalCharges = additionalCharges;
        this.discountAmount = discountAmount;
        this.securityDeposit = securityDeposit;
        this.rentalSubtotalAfterDiscount = rentalSubtotalAfterDiscount;
        this.finalPayableAmount = finalPayableAmount;
    }

    public RentalType getRentalType() {
        return rentalType;
    }

    public void setRentalType(RentalType rentalType) {
        this.rentalType = rentalType;
    }

    public long getDurationUnits() {
        return durationUnits;
    }

    public void setDurationUnits(long durationUnits) {
        this.durationUnits = durationUnits;
    }

    public BigDecimal getUnitRate() {
        return unitRate;
    }

    public void setUnitRate(BigDecimal unitRate) {
        this.unitRate = unitRate;
    }

    public BigDecimal getBaseRentalAmount() {
        return baseRentalAmount;
    }

    public void setBaseRentalAmount(BigDecimal baseRentalAmount) {
        this.baseRentalAmount = baseRentalAmount;
    }

    public BigDecimal getAdditionalCharges() {
        return additionalCharges;
    }

    public void setAdditionalCharges(BigDecimal additionalCharges) {
        this.additionalCharges = additionalCharges;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
    }

    public BigDecimal getSecurityDeposit() {
        return securityDeposit;
    }

    public void setSecurityDeposit(BigDecimal securityDeposit) {
        this.securityDeposit = securityDeposit;
    }

    public BigDecimal getRentalSubtotalAfterDiscount() {
        return rentalSubtotalAfterDiscount;
    }

    public void setRentalSubtotalAfterDiscount(BigDecimal rentalSubtotalAfterDiscount) {
        this.rentalSubtotalAfterDiscount = rentalSubtotalAfterDiscount;
    }

    public BigDecimal getFinalPayableAmount() {
        return finalPayableAmount;
    }

    public void setFinalPayableAmount(BigDecimal finalPayableAmount) {
        this.finalPayableAmount = finalPayableAmount;
    }
}
