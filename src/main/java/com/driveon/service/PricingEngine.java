package com.driveon.service;

import com.driveon.dto.PricingUpdateRequest;
import com.driveon.entity.Pricing;
import com.driveon.entity.Vehicle;
import com.driveon.exception.ResourceNotFoundException;
import com.driveon.model.PriceBreakdown;
import com.driveon.model.RentalType;
import com.driveon.model.VehicleCategory;
import com.driveon.repository.PricingRepository;
import com.driveon.repository.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * OOPS Core Engine: Server-side Rental Price Calculation Engine.
 * Demonstrates Method Overloading and Encapsulated Pricing Rules.
 */
@Service
public class PricingEngine {

    private final PricingRepository pricingRepository;
    private final VehicleRepository vehicleRepository;

    public PricingEngine(PricingRepository pricingRepository, VehicleRepository vehicleRepository) {
        this.pricingRepository = pricingRepository;
        this.vehicleRepository = vehicleRepository;
    }

    // --- Method Overloading: calculateHourlyPrice ---

    public BigDecimal calculateHourlyPrice(Vehicle vehicle, long hours) {
        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle cannot be null.");
        }
        return calculateHourlyPrice(vehicle.getHourlyRate(), hours);
    }

    public BigDecimal calculateHourlyPrice(BigDecimal hourlyRate, long hours) {
        if (hours <= 0) {
            throw new IllegalArgumentException("Rental hours must be at least 1.");
        }
        return hourlyRate.multiply(BigDecimal.valueOf(hours)).setScale(2, RoundingMode.HALF_UP);
    }

    // --- Method Overloading: calculateDailyPrice ---

    public BigDecimal calculateDailyPrice(Vehicle vehicle, long days) {
        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle cannot be null.");
        }
        return calculateDailyPrice(vehicle.getDailyRate(), days);
    }

    public BigDecimal calculateDailyPrice(BigDecimal dailyRate, long days) {
        if (days <= 0) {
            throw new IllegalArgumentException("Rental days must be at least 1.");
        }
        return dailyRate.multiply(BigDecimal.valueOf(days)).setScale(2, RoundingMode.HALF_UP);
    }

    // --- Method Overloading: calculateFinalAmount ---

    public PriceBreakdown calculateFinalAmount(Vehicle vehicle, RentalType rentalType,
                                               LocalDateTime startDateTime, LocalDateTime endDateTime) {
        if (startDateTime == null || endDateTime == null || !endDateTime.isAfter(startDateTime)) {
            throw new IllegalArgumentException("Return date/time must be strictly after pickup date/time.");
        }
        long minutes = Duration.between(startDateTime, endDateTime).toMinutes();
        long durationUnits = (rentalType == RentalType.HOURLY)
                ? Math.max(1L, (long) Math.ceil(minutes / 60.0))
                : Math.max(1L, (long) Math.ceil(minutes / (60.0 * 24.0)));
        return calculateFinalAmount(vehicle, rentalType, durationUnits);
    }

    public PriceBreakdown calculateFinalAmount(Vehicle vehicle, RentalType rentalType, long durationUnits) {
        if (vehicle == null || rentalType == null) {
            throw new IllegalArgumentException("Vehicle and rental type are required.");
        }

        Pricing categoryPricing = pricingRepository.findByCategory(vehicle.getCategory()).orElse(null);

        BigDecimal unitRate = (rentalType == RentalType.HOURLY)
                ? vehicle.getHourlyRate()
                : vehicle.getDailyRate();

        BigDecimal baseAmount = (rentalType == RentalType.HOURLY)
                ? calculateHourlyPrice(unitRate, durationUnits)
                : calculateDailyPrice(unitRate, durationUnits);

        BigDecimal discountPercent = categoryPricing != null ? categoryPricing.getDiscountPercent() : BigDecimal.ZERO;
        BigDecimal additionalCharges = categoryPricing != null ? categoryPricing.getAdditionalFee() : BigDecimal.ZERO;
        BigDecimal deposit = vehicle.getSecurityDeposit() != null
                ? vehicle.getSecurityDeposit()
                : (categoryPricing != null ? categoryPricing.getSecurityDeposit() : BigDecimal.valueOf(2000));

        BigDecimal discountAmount = baseAmount
                .multiply(discountPercent)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        BigDecimal rentalSubtotal = baseAmount
                .subtract(discountAmount)
                .add(additionalCharges)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal finalPayable = rentalSubtotal.add(deposit).setScale(2, RoundingMode.HALF_UP);

        return new PriceBreakdown(
                rentalType,
                durationUnits,
                unitRate.setScale(2, RoundingMode.HALF_UP),
                baseAmount,
                additionalCharges.setScale(2, RoundingMode.HALF_UP),
                discountAmount,
                deposit.setScale(2, RoundingMode.HALF_UP),
                rentalSubtotal,
                finalPayable
        );
    }

    public List<Pricing> getAllCategoryPricing() {
        return pricingRepository.findAll();
    }

    public Pricing getPricingByCategory(VehicleCategory category) {
        return pricingRepository.findByCategory(category)
                .orElseThrow(() -> new ResourceNotFoundException("Pricing configuration not found for " + category));
    }

    @Transactional
    public Pricing updateCategoryPricing(VehicleCategory category, PricingUpdateRequest request) {
        Pricing pricing = pricingRepository.findByCategory(category)
                .orElse(new Pricing(category, request.getHourlyRate(), request.getDailyRate(),
                        request.getSecurityDeposit(), request.getDiscountPercent(),
                        request.getAdditionalFee(), request.getLateFeePerHour()));

        pricing.setHourlyRate(request.getHourlyRate());
        pricing.setDailyRate(request.getDailyRate());
        pricing.setSecurityDeposit(request.getSecurityDeposit());
        pricing.setDiscountPercent(request.getDiscountPercent() != null ? request.getDiscountPercent() : BigDecimal.ZERO);
        pricing.setAdditionalFee(request.getAdditionalFee() != null ? request.getAdditionalFee() : BigDecimal.ZERO);
        pricing.setLateFeePerHour(request.getLateFeePerHour() != null ? request.getLateFeePerHour() : BigDecimal.valueOf(100));

        Pricing saved = pricingRepository.save(pricing);

        if (request.isApplyToExistingVehicles()) {
            List<Vehicle> vehicles = vehicleRepository.searchAndFilter(
                    category, null, null, null, null, null, null, null, null);
            for (Vehicle v : vehicles) {
                v.setHourlyRate(request.getHourlyRate());
                v.setDailyRate(request.getDailyRate());
                v.setSecurityDeposit(request.getSecurityDeposit());
            }
            vehicleRepository.saveAll(vehicles);
        }
        return saved;
    }
}
