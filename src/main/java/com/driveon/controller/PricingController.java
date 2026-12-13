package com.driveon.controller;

import com.driveon.dto.PriceCalculationRequest;
import com.driveon.entity.Pricing;
import com.driveon.entity.Vehicle;
import com.driveon.model.PriceBreakdown;
import com.driveon.service.FleetManager;
import com.driveon.service.PricingEngine;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pricing")
public class PricingController {

    private final PricingEngine pricingEngine;
    private final FleetManager fleetManager;

    public PricingController(PricingEngine pricingEngine, FleetManager fleetManager) {
        this.pricingEngine = pricingEngine;
        this.fleetManager = fleetManager;
    }

    @GetMapping
    public ResponseEntity<List<Pricing>> getAllPricing() {
        return ResponseEntity.ok(pricingEngine.getAllCategoryPricing());
    }

    @PostMapping("/calculate")
    public ResponseEntity<PriceBreakdown> calculatePrice(@Valid @RequestBody PriceCalculationRequest request) {
        Vehicle vehicle = fleetManager.getVehicleEntity(request.getVehicleId());
        PriceBreakdown breakdown = pricingEngine.calculateFinalAmount(
                vehicle, request.getRentalType(), request.getStartDateTime(), request.getEndDateTime());
        return ResponseEntity.ok(breakdown);
    }
}
