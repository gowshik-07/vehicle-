package com.driveon.service;

import com.driveon.dto.BookingRequest;
import com.driveon.dto.BookingResponse;
import com.driveon.dto.ReturnRentalRequest;
import com.driveon.entity.*;
import com.driveon.exception.BusinessValidationException;
import com.driveon.exception.ConflictException;
import com.driveon.exception.ResourceNotFoundException;
import com.driveon.exception.UnauthorizedAccessException;
import com.driveon.model.*;
import com.driveon.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * OOPS Core Service: RentalService manages the full booking lifecycle:
 * createBooking, cancelBooking, confirmBooking, startRental, completeRental.
 */
@Service
public class RentalService {

    private static final List<BookingStatus> ACTIVE_BLOCKING_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.ACTIVE);

    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final PaymentRepository paymentRepository;
    private final RentalHistoryRepository rentalHistoryRepository;
    private final FleetManager fleetManager;
    private final PricingEngine pricingEngine;

    public RentalService(BookingRepository bookingRepository,
                         CustomerRepository customerRepository,
                         VehicleRepository vehicleRepository,
                         PaymentRepository paymentRepository,
                         RentalHistoryRepository rentalHistoryRepository,
                         FleetManager fleetManager,
                         PricingEngine pricingEngine) {
        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.paymentRepository = paymentRepository;
        this.rentalHistoryRepository = rentalHistoryRepository;
        this.fleetManager = fleetManager;
        this.pricingEngine = pricingEngine;
    }

    @Transactional
    public BookingResponse createBooking(String customerEmail, BookingRequest request) {
        Customer customer = customerRepository.findByEmailIgnoreCase(customerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found."));

        if (!customer.isActive()) {
            throw new UnauthorizedAccessException("Your customer account has been deactivated. Contact support.");
        }

        LocalDateTime nowWithGrace = LocalDateTime.now().minusMinutes(5);
        if (request.getStartDateTime().isBefore(nowWithGrace)) {
            throw new BusinessValidationException("Pickup date and time cannot be in the past.");
        }
        if (!request.getEndDateTime().isAfter(request.getStartDateTime())) {
            throw new BusinessValidationException("Return date and time must be after pickup date and time.");
        }

        Vehicle vehicle = fleetManager.getVehicleEntity(request.getVehicleId());
        if (!vehicle.isAvailability() || vehicle.getMaintenanceStatus() == MaintenanceStatus.UNDER_MAINTENANCE) {
            throw new ConflictException("This vehicle is currently unavailable for booking.");
        }

        List<Booking> vehicleOverlaps = bookingRepository.findOverlappingVehicleBookings(
                vehicle.getVehicleId(), request.getStartDateTime(), request.getEndDateTime(), ACTIVE_BLOCKING_STATUSES);
        if (!vehicleOverlaps.isEmpty()) {
            throw new ConflictException("This vehicle is already booked for the selected time window.");
        }

        List<Booking> customerOverlaps = bookingRepository.findOverlappingCustomerBookings(
                customer.getUserId(), request.getStartDateTime(), request.getEndDateTime(), ACTIVE_BLOCKING_STATUSES);
        if (!customerOverlaps.isEmpty()) {
            throw new ConflictException("You already have another active or upcoming booking during this time period.");
        }

        // Build Booking implementing Rental interface
        Booking booking = new Booking();
        booking.setBookingCode(generateBookingCode());
        booking.setCustomer(customer);
        booking.setVehicle(vehicle);
        booking.setStartDateTime(request.getStartDateTime());
        booking.setEndDateTime(request.getEndDateTime());
        booking.setRentalType(request.getRentalType());
        booking.setNotes(request.getNotes());

        // Server-side PricingEngine calculation (never trust frontend amounts)
        long durationUnits = booking.calculateDuration();
        PriceBreakdown breakdown = pricingEngine.calculateFinalAmount(vehicle, request.getRentalType(), durationUnits);

        booking.setDurationUnits(breakdown.getDurationUnits());
        booking.setBaseRentalAmount(breakdown.getBaseRentalAmount());
        booking.setAdditionalCharges(breakdown.getAdditionalCharges());
        booking.setDiscountAmount(breakdown.getDiscountAmount());
        booking.setSecurityDeposit(breakdown.getSecurityDeposit());
        booking.setTotalAmount(breakdown.getFinalPayableAmount());
        booking.setBookingStatus(BookingStatus.PENDING);
        booking.setPaymentStatus(PaymentStatus.PENDING);
        booking.setPickupOdometer(vehicle.getCurrentOdometer());

        // Automatically update vehicle availability
        vehicle.setAvailability(false);
        vehicleRepository.save(vehicle);

        Booking saved = bookingRepository.save(booking);
        return toResponse(saved, false);
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, String requesterEmail, boolean isAdmin) {
        Booking booking = getBookingEntity(bookingId);

        if (!isAdmin && !booking.getCustomer().getEmail().equalsIgnoreCase(requesterEmail)) {
            throw new UnauthorizedAccessException("You are not authorized to cancel this booking.");
        }

        if (booking.getBookingStatus() == BookingStatus.COMPLETED
                || booking.getBookingStatus() == BookingStatus.CANCELLED) {
            throw new BusinessValidationException("Completed or already cancelled bookings cannot be cancelled.");
        }
        if (booking.getBookingStatus() == BookingStatus.ACTIVE && !isAdmin) {
            throw new BusinessValidationException("Active rentals can only be closed by an administrator upon vehicle return.");
        }

        booking.setBookingStatus(BookingStatus.CANCELLED);
        if (booking.getPaymentStatus() == PaymentStatus.PAID) {
            booking.setPaymentStatus(PaymentStatus.REFUNDED);
            List<Payment> payments = paymentRepository.findByBookingBookingIdOrderByPaidAtDesc(bookingId);
            for (Payment p : payments) {
                if (p.getPaymentStatus() == PaymentStatus.PAID) {
                    p.setPaymentStatus(PaymentStatus.REFUNDED);
                    paymentRepository.save(p);
                }
            }
        }

        Booking saved = bookingRepository.save(booking);
        releaseVehicleIfClear(booking.getVehicle());
        return toResponse(saved, isAdmin);
    }

    @Transactional
    public BookingResponse confirmBooking(Long bookingId) {
        Booking booking = getBookingEntity(bookingId);
        if (booking.getBookingStatus() != BookingStatus.PENDING) {
            throw new BusinessValidationException("Only PENDING bookings can be confirmed.");
        }
        booking.setBookingStatus(BookingStatus.CONFIRMED);
        Vehicle vehicle = booking.getVehicle();
        vehicle.setAvailability(false);
        vehicleRepository.save(vehicle);
        return toResponse(bookingRepository.save(booking), true);
    }

    @Transactional
    public BookingResponse startRental(Long bookingId) {
        Booking booking = getBookingEntity(bookingId);
        if (booking.getBookingStatus() != BookingStatus.CONFIRMED
                && booking.getBookingStatus() != BookingStatus.PENDING) {
            throw new BusinessValidationException("Only CONFIRMED or PENDING bookings can be started.");
        }
        Vehicle vehicle = booking.getVehicle();
        if (vehicle.getMaintenanceStatus() == MaintenanceStatus.UNDER_MAINTENANCE) {
            throw new ConflictException("Vehicle is currently under maintenance.");
        }
        booking.setBookingStatus(BookingStatus.ACTIVE);
        booking.setPickupOdometer(vehicle.getCurrentOdometer());
        vehicle.setAvailability(false);
        vehicleRepository.save(vehicle);
        return toResponse(bookingRepository.save(booking), true);
    }

    @Transactional
    public BookingResponse completeRental(Long bookingId, ReturnRentalRequest request) {
        Booking booking = getBookingEntity(bookingId);
        if (booking.getBookingStatus() != BookingStatus.ACTIVE
                && booking.getBookingStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessValidationException("Only ACTIVE or CONFIRMED rentals can be completed.");
        }

        Vehicle vehicle = booking.getVehicle();
        double pickupOdometer = booking.getPickupOdometer() != null
                ? booking.getPickupOdometer()
                : vehicle.getCurrentOdometer();

        if (request.getReturnOdometer() < pickupOdometer) {
            throw new BusinessValidationException(
                    "Return odometer reading (" + request.getReturnOdometer()
                    + " km) cannot be lower than pickup reading (" + pickupOdometer + " km).");
        }

        // Synchronize vehicle odometer & calculate distance travelled
        vehicle.setCurrentOdometer(pickupOdometer);
        double distanceTravelled = vehicle.recordTripOdometer(request.getReturnOdometer());

        booking.setPickupOdometer(pickupOdometer);
        booking.setReturnOdometer(request.getReturnOdometer());
        booking.setBookingStatus(BookingStatus.COMPLETED);
        Booking savedBooking = bookingRepository.save(booking);

        // Save rental history mileage record
        RentalHistory history = rentalHistoryRepository.findByBookingBookingId(bookingId)
                .orElse(new RentalHistory());
        history.setBooking(savedBooking);
        history.setCustomer(savedBooking.getCustomer());
        history.setVehicle(vehicle);
        history.setPickupOdometer(pickupOdometer);
        history.setReturnOdometer(request.getReturnOdometer());
        history.setDistanceTravelled(distanceTravelled);
        history.setCompletedAt(LocalDateTime.now());
        history.setRemarks(request.getRemarks());
        rentalHistoryRepository.save(history);

        releaseVehicleIfClear(vehicle);
        return toResponse(savedBooking, true);
    }

    public List<BookingResponse> getCustomerBookings(String customerEmail) {
        Customer customer = customerRepository.findByEmailIgnoreCase(customerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found."));
        return bookingRepository.findByCustomerUserIdOrderByCreatedAtDesc(customer.getUserId())
                .stream()
                .map(b -> toResponse(b, false))
                .collect(Collectors.toList());
    }

    public BookingResponse getBookingDetails(Long bookingId, String requesterEmail, boolean isAdmin) {
        Booking booking = getBookingEntity(bookingId);
        if (!isAdmin && !booking.getCustomer().getEmail().equalsIgnoreCase(requesterEmail)) {
            throw new UnauthorizedAccessException("Access denied to this booking.");
        }
        return toResponse(booking, isAdmin);
    }

    public List<BookingResponse> getAllBookings(BookingStatus status, String searchCode) {
        List<Booking> bookings = (status != null)
                ? bookingRepository.findByBookingStatusOrderByCreatedAtDesc(status)
                : bookingRepository.findAllByOrderByCreatedAtDesc();

        if (searchCode != null && !searchCode.isBlank()) {
            String q = searchCode.trim().toLowerCase();
            bookings = bookings.stream()
                    .filter(b -> b.getBookingCode().toLowerCase().contains(q)
                            || b.getCustomer().getName().toLowerCase().contains(q)
                            || b.getVehicle().getBrand().toLowerCase().contains(q)
                            || b.getVehicle().getModel().toLowerCase().contains(q))
                    .collect(Collectors.toList());
        }
        return bookings.stream().map(b -> toResponse(b, true)).collect(Collectors.toList());
    }

    public List<BookingResponse> getUpcomingVehicleSlots(Long vehicleId) {
        return bookingRepository.findUpcomingBlockedSlots(
                        vehicleId, LocalDateTime.now().minusHours(1), ACTIVE_BLOCKING_STATUSES)
                .stream()
                .map(b -> {
                    BookingResponse slot = new BookingResponse();
                    slot.setBookingId(b.getBookingId());
                    slot.setStartDateTime(b.getStartDateTime());
                    slot.setEndDateTime(b.getEndDateTime());
                    slot.setBookingStatus(b.getBookingStatus());
                    return slot;
                })
                .collect(Collectors.toList());
    }

    public Booking getBookingEntity(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with ID: " + bookingId));
    }

    private void releaseVehicleIfClear(Vehicle vehicle) {
        boolean hasOtherBlocking = bookingRepository.existsByVehicleVehicleIdAndBookingStatusIn(
                vehicle.getVehicleId(), ACTIVE_BLOCKING_STATUSES);
        if (!hasOtherBlocking && vehicle.getMaintenanceStatus() != MaintenanceStatus.UNDER_MAINTENANCE) {
            vehicle.setAvailability(true);
        }
        vehicleRepository.save(vehicle);
    }

    private String generateBookingCode() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "DRV-" + Year.now().getValue() + "-" + suffix;
    }

    public BookingResponse toResponse(Booking b, boolean includeFullReg) {
        BookingResponse dto = new BookingResponse();
        dto.setBookingId(b.getBookingId());
        dto.setBookingCode(b.getBookingCode());
        dto.setCustomerId(b.getCustomer().getUserId());
        dto.setCustomerName(b.getCustomer().getName());
        dto.setCustomerEmail(b.getCustomer().getEmail());
        dto.setCustomerPhone(b.getCustomer().getPhone());
        dto.setVehicleId(b.getVehicle().getVehicleId());
        dto.setVehicleName(b.getVehicle().getBrand() + " " + b.getVehicle().getModel());
        dto.setVehicleCategory(b.getVehicle().getCategory());
        dto.setVehicleImageUrl(b.getVehicle().getImageUrl());
        dto.setRegistrationNumber(includeFullReg
                ? b.getVehicle().getRegistrationNumber()
                : b.getVehicle().getMaskedRegistrationNumber());
        dto.setStartDateTime(b.getStartDateTime());
        dto.setEndDateTime(b.getEndDateTime());
        dto.setRentalType(b.getRentalType());
        dto.setDurationUnits(b.getDurationUnits());
        dto.setBaseRentalAmount(b.getBaseRentalAmount());
        dto.setAdditionalCharges(b.getAdditionalCharges());
        dto.setDiscountAmount(b.getDiscountAmount());
        dto.setSecurityDeposit(b.getSecurityDeposit());
        dto.setTotalAmount(b.getTotalAmount());
        dto.setBookingStatus(b.getBookingStatus());
        dto.setPaymentStatus(b.getPaymentStatus());
        dto.setPickupOdometer(b.getPickupOdometer());
        dto.setReturnOdometer(b.getReturnOdometer());
        dto.setNotes(b.getNotes());
        dto.setCreatedAt(b.getCreatedAt());
        return dto;
    }
}
