package com.driveon.controller;

import com.driveon.dto.BookingResponse;
import com.driveon.dto.ReviewRequest;
import com.driveon.dto.ReviewResponse;
import com.driveon.dto.VehicleResponse;
import com.driveon.entity.Customer;
import com.driveon.entity.Review;
import com.driveon.entity.Vehicle;
import com.driveon.exception.ResourceNotFoundException;
import com.driveon.model.FuelType;
import com.driveon.model.VehicleCategory;
import com.driveon.repository.CustomerRepository;
import com.driveon.repository.ReviewRepository;
import com.driveon.service.FleetManager;
import com.driveon.service.RentalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final FleetManager fleetManager;
    private final RentalService rentalService;
    private final ReviewRepository reviewRepository;
    private final CustomerRepository customerRepository;

    public VehicleController(FleetManager fleetManager,
                             RentalService rentalService,
                             ReviewRepository reviewRepository,
                             CustomerRepository customerRepository) {
        this.fleetManager = fleetManager;
        this.rentalService = rentalService;
        this.reviewRepository = reviewRepository;
        this.customerRepository = customerRepository;
    }

    @GetMapping
    public ResponseEntity<List<VehicleResponse>> listVehicles(
            @RequestParam(required = false) VehicleCategory category,
            @RequestParam(required = false) FuelType fuelType,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) Boolean availability,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) BigDecimal minHourly,
            @RequestParam(required = false) BigDecimal maxHourly,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(fleetManager.searchVehicles(
                category, fuelType, brand, availability, minPrice, maxPrice, minHourly, maxHourly, search, false));
    }

    @GetMapping("/{id}")
    public ResponseEntity<VehicleResponse> getVehicle(@PathVariable Long id) {
        Vehicle v = fleetManager.getVehicleEntity(id);
        return ResponseEntity.ok(fleetManager.toResponse(v, false));
    }

    @GetMapping("/{id}/slots")
    public ResponseEntity<List<BookingResponse>> getVehicleBookedSlots(@PathVariable Long id) {
        return ResponseEntity.ok(rentalService.getUpcomingVehicleSlots(id));
    }

    @GetMapping("/{id}/reviews")
    public ResponseEntity<List<ReviewResponse>> getVehicleReviews(@PathVariable Long id) {
        fleetManager.getVehicleEntity(id);
        List<ReviewResponse> reviews = reviewRepository.findByVehicleVehicleIdOrderByCreatedAtDesc(id)
                .stream()
                .map(r -> {
                    ReviewResponse dto = new ReviewResponse();
                    dto.setReviewId(r.getReviewId());
                    dto.setVehicleId(r.getVehicle().getVehicleId());
                    dto.setCustomerName(r.getCustomer().getName());
                    dto.setRating(r.getRating());
                    dto.setComment(r.getComment());
                    dto.setCreatedAt(r.getCreatedAt());
                    return dto;
                }).collect(Collectors.toList());
        return ResponseEntity.ok(reviews);
    }

    @PostMapping("/{id}/reviews")
    public ResponseEntity<ReviewResponse> addReview(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody ReviewRequest request) {
        Vehicle vehicle = fleetManager.getVehicleEntity(id);
        Customer customer = customerRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Only registered customers can submit reviews."));

        Review review = new Review();
        review.setVehicle(vehicle);
        review.setCustomer(customer);
        review.setRating(request.getRating());
        review.setComment(request.getComment());
        Review saved = reviewRepository.save(review);

        ReviewResponse dto = new ReviewResponse();
        dto.setReviewId(saved.getReviewId());
        dto.setVehicleId(vehicle.getVehicleId());
        dto.setCustomerName(customer.getName());
        dto.setRating(saved.getRating());
        dto.setComment(saved.getComment());
        dto.setCreatedAt(saved.getCreatedAt());
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }
}
