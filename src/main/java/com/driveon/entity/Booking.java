package com.driveon.entity;

import com.driveon.model.BookingStatus;
import com.driveon.model.PaymentStatus;
import com.driveon.model.Rental;
import com.driveon.model.RentalType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Abstraction & Interface Implementation:
 * Booking implements the Rental interface for cost and duration calculations.
 */
@Entity
@Table(name = "bookings")
public class Booking implements Rental {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "booking_id")
    private Long bookingId;

    @Column(name = "booking_code", nullable = false, unique = true, length = 30)
    private String bookingCode;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(name = "start_date_time", nullable = false)
    private LocalDateTime startDateTime;

    @Column(name = "end_date_time", nullable = false)
    private LocalDateTime endDateTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "rental_type", nullable = false, length = 20)
    private RentalType rentalType;

    @Column(name = "duration_units", nullable = false)
    private long durationUnits;

    @Column(name = "base_rental_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal baseRentalAmount;

    @Column(name = "additional_charges", nullable = false, precision = 10, scale = 2)
    private BigDecimal additionalCharges = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "security_deposit", nullable = false, precision = 10, scale = 2)
    private BigDecimal securityDeposit;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_status", nullable = false, length = 20)
    private BookingStatus bookingStatus = BookingStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Column(name = "pickup_odometer")
    private Double pickupOdometer;

    @Column(name = "return_odometer")
    private Double returnOdometer;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Booking() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Rental interface implementation: calculates billable hours or days.
     */
    @Override
    public long calculateDuration() {
        if (startDateTime == null || endDateTime == null || !endDateTime.isAfter(startDateTime)) {
            throw new IllegalArgumentException("Return date/time must be after pickup date/time.");
        }
        long minutes = Duration.between(startDateTime, endDateTime).toMinutes();
        if (rentalType == RentalType.HOURLY) {
            return Math.max(1L, (long) Math.ceil(minutes / 60.0));
        } else {
            return Math.max(1L, (long) Math.ceil(minutes / (60.0 * 24.0)));
        }
    }

    /**
     * Rental interface implementation: computes base rental cost polymorphically via Vehicle.
     */
    @Override
    public BigDecimal calculateRentalCost() {
        if (vehicle == null) {
            throw new IllegalStateException("Vehicle must be assigned before calculating rental cost.");
        }
        long units = calculateDuration();
        return vehicle.calculateBaseTariff(rentalType, units);
    }

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public String getBookingCode() {
        return bookingCode;
    }

    public void setBookingCode(String bookingCode) {
        this.bookingCode = bookingCode;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public void setVehicle(Vehicle vehicle) {
        this.vehicle = vehicle;
    }

    public LocalDateTime getStartDateTime() {
        return startDateTime;
    }

    public void setStartDateTime(LocalDateTime startDateTime) {
        this.startDateTime = startDateTime;
    }

    public LocalDateTime getEndDateTime() {
        return endDateTime;
    }

    public void setEndDateTime(LocalDateTime endDateTime) {
        this.endDateTime = endDateTime;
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

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BookingStatus getBookingStatus() {
        return bookingStatus;
    }

    public void setBookingStatus(BookingStatus bookingStatus) {
        this.bookingStatus = bookingStatus;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public Double getPickupOdometer() {
        return pickupOdometer;
    }

    public void setPickupOdometer(Double pickupOdometer) {
        this.pickupOdometer = pickupOdometer;
    }

    public Double getReturnOdometer() {
        return returnOdometer;
    }

    public void setReturnOdometer(Double returnOdometer) {
        this.returnOdometer = returnOdometer;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
