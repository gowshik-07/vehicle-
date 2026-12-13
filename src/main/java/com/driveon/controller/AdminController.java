package com.driveon.controller;

import com.driveon.dto.*;
import com.driveon.entity.MaintenanceRecord;
import com.driveon.entity.Pricing;
import com.driveon.entity.Vehicle;
import com.driveon.model.BookingStatus;
import com.driveon.model.MaintenanceStatus;
import com.driveon.model.VehicleCategory;
import com.driveon.repository.VehicleRepository;
import com.driveon.service.*;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final FleetManager fleetManager;
    private final RentalService rentalService;
    private final PricingEngine pricingEngine;
    private final MileageService mileageService;
    private final ReportService reportService;
    private final VehicleRepository vehicleRepository;

    @Value("${app.upload.dir:uploads/vehicles}")
    private String uploadDir;

    public AdminController(AdminService adminService,
                           FleetManager fleetManager,
                           RentalService rentalService,
                           PricingEngine pricingEngine,
                           MileageService mileageService,
                           ReportService reportService,
                           VehicleRepository vehicleRepository) {
        this.adminService = adminService;
        this.fleetManager = fleetManager;
        this.rentalService = rentalService;
        this.pricingEngine = pricingEngine;
        this.mileageService = mileageService;
        this.reportService = reportService;
        this.vehicleRepository = vehicleRepository;
    }

    // --- Dashboard ---

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardStatsResponse> getDashboard() {
        return ResponseEntity.ok(adminService.getDashboardStats());
    }

    // --- Vehicle Management ---

    @GetMapping("/vehicles")
    public ResponseEntity<List<VehicleResponse>> listAllVehiclesAdmin(@RequestParam(required = false) String search) {
        return ResponseEntity.ok(fleetManager.searchVehicles(
                null, null, null, null, null, null, null, null, search, true));
    }

    @PostMapping("/vehicles")
    public ResponseEntity<VehicleResponse> addVehicle(@Valid @RequestBody VehicleRequest request) {
        Vehicle created = fleetManager.addVehicle(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(fleetManager.toResponse(created, true));
    }

    @PutMapping("/vehicles/{id}")
    public ResponseEntity<VehicleResponse> updateVehicle(
            @PathVariable Long id,
            @Valid @RequestBody VehicleRequest request) {
        Vehicle updated = fleetManager.updateVehicle(id, request);
        return ResponseEntity.ok(fleetManager.toResponse(updated, true));
    }

    @DeleteMapping("/vehicles/{id}")
    public ResponseEntity<Map<String, String>> deleteVehicle(@PathVariable Long id) {
        fleetManager.removeVehicle(id);
        return ResponseEntity.ok(Map.of("message", "Vehicle deleted successfully."));
    }

    @PostMapping("/vehicles/{id}/image")
    public ResponseEntity<VehicleResponse> uploadVehicleImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded image file cannot be empty.");
        }
        Vehicle vehicle = fleetManager.getVehicleEntity(id);
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(uploadPath);

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "vehicle.png";
        String ext = originalName.contains(".") ? originalName.substring(originalName.lastIndexOf('.')) : ".png";
        String filename = "vehicle-" + id + "-" + UUID.randomUUID().toString().substring(0, 8) + ext;
        Path target = uploadPath.resolve(filename);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        vehicle.setImageUrl("/uploads/vehicles/" + filename);
        vehicleRepository.save(vehicle);
        return ResponseEntity.ok(fleetManager.toResponse(vehicle, true));
    }

    // --- Customer Management ---

    @GetMapping("/customers")
    public ResponseEntity<List<CustomerResponse>> getCustomers(@RequestParam(required = false) String search) {
        return ResponseEntity.ok(adminService.getCustomers(search));
    }

    @GetMapping("/customers/{id}/bookings")
    public ResponseEntity<List<BookingResponse>> getCustomerBookings(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.getCustomerBookingHistory(id));
    }

    @PutMapping("/customers/{id}")
    public ResponseEntity<CustomerResponse> updateCustomer(
            @PathVariable Long id,
            @Valid @RequestBody AdminCustomerUpdateRequest request) {
        return ResponseEntity.ok(adminService.updateCustomer(id, request));
    }

    @PutMapping("/customers/{id}/status")
    public ResponseEntity<CustomerResponse> toggleCustomerStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body) {
        boolean active = Boolean.TRUE.equals(body.get("active"));
        return ResponseEntity.ok(adminService.toggleCustomerStatus(id, active));
    }

    // --- Booking Management ---

    @GetMapping("/bookings")
    public ResponseEntity<List<BookingResponse>> getAllBookings(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(rentalService.getAllBookings(status, search));
    }

    @PutMapping("/bookings/{id}/confirm")
    public ResponseEntity<BookingResponse> confirmBooking(@PathVariable Long id) {
        return ResponseEntity.ok(rentalService.confirmBooking(id));
    }

    @PutMapping("/bookings/{id}/start")
    public ResponseEntity<BookingResponse> startRental(@PathVariable Long id) {
        return ResponseEntity.ok(rentalService.startRental(id));
    }

    @PutMapping("/bookings/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(@PathVariable Long id) {
        return ResponseEntity.ok(rentalService.cancelBooking(id, "admin", true));
    }

    // --- Mileage, Return & Fleet Maintenance ---

    @PostMapping("/rentals/{id}/return")
    public ResponseEntity<BookingResponse> completeRentalReturn(
            @PathVariable Long id,
            @Valid @RequestBody ReturnRentalRequest request) {
        return ResponseEntity.ok(rentalService.completeRental(id, request));
    }

    @GetMapping("/vehicles/{id}/mileage")
    public ResponseEntity<Map<String, Object>> getVehicleMileage(@PathVariable Long id) {
        return ResponseEntity.ok(mileageService.getVehicleMileageReport(id));
    }

    @PutMapping("/vehicles/{id}/odometer")
    public ResponseEntity<VehicleResponse> updateVehicleOdometer(
            @PathVariable Long id,
            @RequestBody Map<String, Double> body) {
        Double reading = body.get("currentOdometer");
        if (reading == null) {
            throw new IllegalArgumentException("currentOdometer is required.");
        }
        Vehicle updated = mileageService.updateOdometer(id, reading);
        return ResponseEntity.ok(fleetManager.toResponse(updated, true));
    }

    @PutMapping("/vehicles/{id}/maintenance-status")
    public ResponseEntity<VehicleResponse> updateMaintenanceStatus(
            @PathVariable Long id,
            @RequestBody Map<String, MaintenanceStatus> body) {
        MaintenanceStatus status = body.get("maintenanceStatus");
        if (status == null) {
            throw new IllegalArgumentException("maintenanceStatus is required.");
        }
        Vehicle updated = mileageService.updateMaintenanceStatus(id, status);
        return ResponseEntity.ok(fleetManager.toResponse(updated, true));
    }

    @PostMapping("/vehicles/{id}/maintenance")
    public ResponseEntity<MaintenanceRecord> recordMaintenance(
            @PathVariable Long id,
            @Valid @RequestBody MaintenanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mileageService.recordServicing(id, request));
    }

    // --- Pricing Management ---

    @PutMapping("/pricing/{category}")
    public ResponseEntity<Pricing> updatePricing(
            @PathVariable VehicleCategory category,
            @Valid @RequestBody PricingUpdateRequest request) {
        return ResponseEntity.ok(pricingEngine.updateCategoryPricing(category, request));
    }

    // --- Reports ---

    @GetMapping("/reports")
    public ResponseEntity<Map<String, Object>> getReports() {
        return ResponseEntity.ok(reportService.generateSummaryReports());
    }

    @GetMapping("/reports/csv")
    public ResponseEntity<byte[]> downloadCsvReport(@RequestParam(defaultValue = "bookings") String type) {
        String csv = reportService.exportCsv(type);
        byte[] bytes = csv.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=driveon-" + type + "-report.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(bytes);
    }
}
