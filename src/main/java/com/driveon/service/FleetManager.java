package com.driveon.service;

import com.driveon.dto.VehicleRequest;
import com.driveon.dto.VehicleResponse;
import com.driveon.entity.*;
import com.driveon.exception.BusinessValidationException;
import com.driveon.exception.ConflictException;
import com.driveon.exception.ResourceNotFoundException;
import com.driveon.model.*;
import com.driveon.repository.BookingRepository;
import com.driveon.repository.ReviewRepository;
import com.driveon.repository.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * OOPS Core Component: FleetManager handles polymorphic vehicle instantiation,
 * CRUD operations, availability checks, and fleet filtering using Java Streams.
 */
@Service
public class FleetManager {

    private static final List<BookingStatus> BLOCKING_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.ACTIVE);

    private final VehicleRepository vehicleRepository;
    private final BookingRepository bookingRepository;
    private final ReviewRepository reviewRepository;

    public FleetManager(VehicleRepository vehicleRepository,
                        BookingRepository bookingRepository,
                        ReviewRepository reviewRepository) {
        this.vehicleRepository = vehicleRepository;
        this.bookingRepository = bookingRepository;
        this.reviewRepository = reviewRepository;
    }

    /**
     * Polymorphic Factory Method: Creates the concrete Vehicle subclass based on category.
     */
    @Transactional
    public Vehicle addVehicle(VehicleRequest req) {
        if (vehicleRepository.existsByRegistrationNumberIgnoreCase(req.getRegistrationNumber())) {
            throw new ConflictException("A vehicle with registration number " + req.getRegistrationNumber() + " already exists.");
        }

        BigDecimal deposit = req.getSecurityDeposit() != null ? req.getSecurityDeposit() : BigDecimal.valueOf(2000);
        boolean available = req.getAvailability() != null ? req.getAvailability() : true;

        Vehicle vehicle = switch (req.getCategory()) {
            case CAR -> new Car(
                    req.getBrand(), req.getModel(), req.getRegistrationNumber(), req.getFuelType(),
                    req.getMileage(), available, req.getHourlyRate(), req.getDailyRate(), deposit,
                    req.getSeatingCapacity(), req.getTransmission()
            );
            case SCOOTER -> new Scooter(
                    req.getBrand(), req.getModel(), req.getRegistrationNumber(), req.getFuelType(),
                    req.getMileage(), available, req.getHourlyRate(), req.getDailyRate(), deposit,
                    req.getEngineCapacity()
            );
            case MOTORCYCLE -> new Motorcycle(
                    req.getBrand(), req.getModel(), req.getRegistrationNumber(), req.getFuelType(),
                    req.getMileage(), available, req.getHourlyRate(), req.getDailyRate(), deposit,
                    req.getEngineCapacity()
            );
            case ELECTRIC_VEHICLE -> new ElectricVehicle(
                    req.getBrand(), req.getModel(), req.getRegistrationNumber(),
                    req.getMileage(), available, req.getHourlyRate(), req.getDailyRate(), deposit,
                    req.getBatteryCapacity(), req.getRangePerCharge()
            );
        };

        applyCommonAttributes(vehicle, req);
        return vehicleRepository.save(vehicle);
    }

    @Transactional
    public Vehicle updateVehicle(Long vehicleId, VehicleRequest req) {
        Vehicle existing = getVehicleEntity(vehicleId);

        if (!existing.getRegistrationNumber().equalsIgnoreCase(req.getRegistrationNumber())
                && vehicleRepository.existsByRegistrationNumberIgnoreCase(req.getRegistrationNumber())) {
            throw new ConflictException("Registration number " + req.getRegistrationNumber() + " is already in use.");
        }

        existing.setBrand(req.getBrand());
        existing.setModel(req.getModel());
        existing.setRegistrationNumber(req.getRegistrationNumber());
        existing.setFuelType(req.getFuelType());
        existing.setMileage(req.getMileage());
        if (req.getAvailability() != null) {
            existing.setAvailability(req.getAvailability());
        }
        existing.setHourlyRate(req.getHourlyRate());
        existing.setDailyRate(req.getDailyRate());
        if (req.getSecurityDeposit() != null) {
            existing.setSecurityDeposit(req.getSecurityDeposit());
        }

        // Update subtype-specific fields polymorphically
        if (existing instanceof Car car) {
            car.setSeatingCapacity(req.getSeatingCapacity());
            car.setTransmission(req.getTransmission());
        } else if (existing instanceof Scooter scooter) {
            scooter.setEngineCapacity(req.getEngineCapacity());
        } else if (existing instanceof Motorcycle moto) {
            moto.setEngineCapacity(req.getEngineCapacity());
        } else if (existing instanceof ElectricVehicle ev) {
            ev.setBatteryCapacity(req.getBatteryCapacity());
            ev.setRangePerCharge(req.getRangePerCharge());
        }

        applyCommonAttributes(existing, req);
        return vehicleRepository.save(existing);
    }

    @Transactional
    public void removeVehicle(Long vehicleId) {
        Vehicle vehicle = getVehicleEntity(vehicleId);
        if (bookingRepository.existsByVehicleVehicleIdAndBookingStatusIn(vehicleId, BLOCKING_STATUSES)) {
            throw new ConflictException("Cannot delete vehicle with pending, confirmed, or active bookings.");
        }
        long totalBookings = bookingRepository.findByVehicleVehicleIdOrderByStartDateTimeAsc(vehicleId).size();
        if (totalBookings > 0) {
            throw new ConflictException("Vehicle has historical booking records. Mark it unavailable or under maintenance instead of deleting.");
        }
        vehicleRepository.delete(vehicle);
    }

    /**
     * Checks both vehicle operational availability and date-range conflict absence.
     */
    public boolean checkAvailability(Long vehicleId, LocalDateTime startDateTime, LocalDateTime endDateTime) {
        Vehicle vehicle = getVehicleEntity(vehicleId);
        if (!vehicle.isAvailability() || vehicle.getMaintenanceStatus() == MaintenanceStatus.UNDER_MAINTENANCE) {
            return false;
        }
        if (startDateTime != null && endDateTime != null) {
            List<Booking> overlaps = bookingRepository.findOverlappingVehicleBookings(
                    vehicleId, startDateTime, endDateTime, BLOCKING_STATUSES);
            return overlaps.isEmpty();
        }
        return true;
    }

    public Vehicle getVehicleEntity(Long vehicleId) {
        return vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with ID: " + vehicleId));
    }

    public List<VehicleResponse> searchVehicles(
            VehicleCategory category, FuelType fuelType, String brand, Boolean availability,
            BigDecimal minPrice, BigDecimal maxPrice, BigDecimal minHourly, BigDecimal maxHourly,
            String search, boolean includeFullDetails) {
        String normalizedBrand = (brand != null && !brand.isBlank()) ? brand.trim() : null;
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;

        return vehicleRepository.searchAndFilter(
                        category, fuelType, normalizedBrand, availability,
                        minPrice, maxPrice, minHourly, maxHourly, normalizedSearch)
                .stream()
                .map(v -> toResponse(v, includeFullDetails))
                .collect(Collectors.toList());
    }

    public VehicleResponse toResponse(Vehicle vehicle, boolean includeFullRegistration) {
        VehicleResponse dto = new VehicleResponse();
        dto.setVehicleId(vehicle.getVehicleId());
        dto.setCategory(vehicle.getCategory());
        dto.setCategoryDisplayName(vehicle.getCategoryDisplayName());
        dto.setBrand(vehicle.getBrand());
        dto.setModel(vehicle.getModel());
        dto.setFullName(vehicle.getBrand() + " " + vehicle.getModel());
        dto.setRegistrationNumber(includeFullRegistration
                ? vehicle.getRegistrationNumber()
                : vehicle.getMaskedRegistrationNumber());
        dto.setFuelType(vehicle.getFuelType());
        dto.setMileage(vehicle.getMileage());
        dto.setMileageUnitLabel(vehicle.getMileageUnitLabel());
        dto.setAvailability(vehicle.isAvailability());
        dto.setHourlyRate(vehicle.getHourlyRate());
        dto.setDailyRate(vehicle.getDailyRate());
        dto.setSecurityDeposit(vehicle.getSecurityDeposit());
        dto.setImageUrl(vehicle.getImageUrl());
        dto.setGalleryImages(parseGallery(vehicle.getGalleryImages(), vehicle.getImageUrl()));
        dto.setDescription(vehicle.getDescription());
        dto.setColor(vehicle.getColor());
        dto.setYearOfManufacture(vehicle.getYearOfManufacture());
        dto.setSpecificationSummary(vehicle.getSpecificationSummary());

        if (vehicle instanceof Car car) {
            dto.setSeatingCapacity(car.getSeatingCapacity());
            dto.setTransmission(car.getTransmission());
        } else if (vehicle instanceof Scooter scooter) {
            dto.setEngineCapacity(scooter.getEngineCapacity());
        } else if (vehicle instanceof Motorcycle moto) {
            dto.setEngineCapacity(moto.getEngineCapacity());
        } else if (vehicle instanceof ElectricVehicle ev) {
            dto.setBatteryCapacity(ev.getBatteryCapacity());
            dto.setRangePerCharge(ev.getRangePerCharge());
        }

        dto.setCurrentOdometer(vehicle.getCurrentOdometer());
        dto.setPreviousOdometer(vehicle.getPreviousOdometer());
        dto.setTotalDistanceTravelled(vehicle.getTotalDistanceTravelled());
        dto.setLastServiceDate(vehicle.getLastServiceDate());
        dto.setNextServiceDue(vehicle.getNextServiceDue());
        dto.setMaintenanceStatus(vehicle.getMaintenanceStatus());
        dto.setNeedsServicing(vehicle.needsServicing());

        List<Review> reviews = reviewRepository.findByVehicleVehicleIdOrderByCreatedAtDesc(vehicle.getVehicleId());
        dto.setReviewCount(reviews.size());
        if (!reviews.isEmpty()) {
            double avg = reviews.stream().mapToInt(Review::getRating).average().orElse(0.0);
            dto.setAverageRating(Math.round(avg * 10.0) / 10.0);
        } else {
            dto.setAverageRating(4.8);
        }
        return dto;
    }

    private void applyCommonAttributes(Vehicle vehicle, VehicleRequest req) {
        if (req.getImageUrl() != null && !req.getImageUrl().isBlank()) {
            vehicle.setImageUrl(req.getImageUrl().trim());
        }
        if (req.getGalleryImages() != null) {
            vehicle.setGalleryImages(req.getGalleryImages().trim());
        }
        vehicle.setDescription(req.getDescription());
        vehicle.setColor(req.getColor());
        vehicle.setYearOfManufacture(req.getYearOfManufacture());

        if (req.getCurrentOdometer() != null) {
            if (vehicle.getVehicleId() != null && req.getCurrentOdometer() < vehicle.getCurrentOdometer()) {
                throw new BusinessValidationException("New odometer reading cannot be less than current odometer.");
            }
            vehicle.setPreviousOdometer(vehicle.getCurrentOdometer());
            vehicle.setCurrentOdometer(req.getCurrentOdometer());
        }
        if (req.getLastServiceDate() != null) {
            vehicle.setLastServiceDate(req.getLastServiceDate());
        }
        if (req.getNextServiceDue() != null) {
            vehicle.setNextServiceDue(req.getNextServiceDue());
        } else if (vehicle.getVehicleId() == null) {
            vehicle.setNextServiceDue(vehicle.getCurrentOdometer() + vehicle.getDefaultServiceIntervalKm());
        }
        if (req.getMaintenanceStatus() != null) {
            vehicle.setMaintenanceStatus(req.getMaintenanceStatus());
            if (req.getMaintenanceStatus() == MaintenanceStatus.UNDER_MAINTENANCE) {
                vehicle.setAvailability(false);
            }
        }
    }

    private List<String> parseGallery(String galleryImages, String primaryImage) {
        if (galleryImages != null && !galleryImages.isBlank()) {
            return Arrays.stream(galleryImages.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
        }
        if (primaryImage != null && !primaryImage.isBlank()) {
            return List.of(primaryImage);
        }
        return Collections.emptyList();
    }
}
