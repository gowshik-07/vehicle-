package com.driveon;

import com.driveon.dto.*;
import com.driveon.entity.Vehicle;
import com.driveon.model.*;
import com.driveon.repository.VehicleRepository;
import com.driveon.service.PricingEngine;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DriveOnIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private PricingEngine pricingEngine;

    @Test
    @Order(1)
    void testVehicleCatalogAndSearchFiltering() throws Exception {
        MvcResult allRes = mockMvc.perform(get("/api/vehicles"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode all = objectMapper.readTree(allRes.getResponse().getContentAsString());
        assertThat(all.size()).isGreaterThanOrEqualTo(12);

        // Filter by category ELECTRIC_VEHICLE and search Tata
        MvcResult evRes = mockMvc.perform(get("/api/vehicles")
                        .param("category", "ELECTRIC_VEHICLE")
                        .param("search", "Tata"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode evs = objectMapper.readTree(evRes.getResponse().getContentAsString());
        assertThat(evs.size()).isGreaterThanOrEqualTo(1);
        assertThat(evs.get(0).get("brand").asText()).isEqualTo("Tata");
        // Verify customer-facing registration number is partially masked
        assertThat(evs.get(0).get("registrationNumber").asText()).contains("****");
    }

    @Test
    @Order(2)
    void testServerSideHourlyAndDailyPricingEngine() {
        Vehicle car = vehicleRepository.findAll().stream()
                .filter(v -> v.getCategory() == VehicleCategory.CAR)
                .findFirst().orElseThrow();

        PriceBreakdown hourly = pricingEngine.calculateFinalAmount(car, RentalType.HOURLY, 3);
        assertThat(hourly.getDurationUnits()).isEqualTo(3);
        assertThat(hourly.getBaseRentalAmount()).isEqualByComparingTo(car.getHourlyRate().multiply(BigDecimal.valueOf(3)));

        PriceBreakdown daily = pricingEngine.calculateFinalAmount(car, RentalType.DAILY, 2);
        assertThat(daily.getDurationUnits()).isEqualTo(2);
        assertThat(daily.getBaseRentalAmount()).isEqualByComparingTo(car.getDailyRate().multiply(BigDecimal.valueOf(2)));
    }

    @Test
    @Order(3)
    void testCustomerRegistrationLoginAndUnauthorizedAdminPrevention() throws Exception {
        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 6);
        RegisterRequest reg = new RegisterRequest();
        reg.setName("Test Rider " + uniqueSuffix);
        reg.setEmail("rider." + uniqueSuffix + "@driveon.com");
        reg.setPhone("9812345678");
        reg.setDrivingLicense("KA09-" + uniqueSuffix.toUpperCase());
        reg.setAddress("12 MG Road, Bengaluru");
        reg.setPassword("Pass@1234");

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andReturn();

        String custToken = objectMapper.readTree(regResult.getResponse().getContentAsString()).get("token").asText();

        // Unauthorized admin access must return 403 Forbidden
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isForbidden());

        // Login with same credentials
        AuthRequest loginReq = new AuthRequest();
        loginReq.setEmail(reg.getEmail());
        loginReq.setPassword("Pass@1234");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(reg.getEmail()));
    }

    @Test
    @Order(4)
    void testFullBookingDoubleBookingCancellationPaymentReturnMileageAndMaintenance() throws Exception {
        // 1. Login as seeded customer
        AuthRequest custLogin = new AuthRequest();
        custLogin.setEmail("aarav@driveon.com");
        custLogin.setPassword("Customer@123");
        String custToken = objectMapper.readTree(
                mockMvc.perform(post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(custLogin)))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString()
        ).get("token").asText();

        // 2. Login as seeded admin
        AuthRequest adminLogin = new AuthRequest();
        adminLogin.setEmail("admin@driveon.com");
        adminLogin.setPassword("Admin@123");
        String adminToken = objectMapper.readTree(
                mockMvc.perform(post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(adminLogin)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.role").value("ADMIN"))
                        .andReturn().getResponse().getContentAsString()
        ).get("token").asText();

        // Pick an available scooter
        Vehicle scooter = vehicleRepository.findAll().stream()
                .filter(v -> v.getCategory() == VehicleCategory.SCOOTER && v.isAvailability())
                .findFirst().orElseThrow();

        LocalDateTime start = LocalDateTime.now().plusHours(2);
        LocalDateTime end = LocalDateTime.now().plusHours(6);

        BookingRequest bReq = new BookingRequest();
        bReq.setVehicleId(scooter.getVehicleId());
        bReq.setRentalType(RentalType.HOURLY);
        bReq.setStartDateTime(start);
        bReq.setEndDateTime(end);
        bReq.setNotes("Integration test booking");

        // 3. Create booking
        MvcResult bookRes = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingStatus").value("PENDING"))
                .andReturn();
        long bookingId = objectMapper.readTree(bookRes.getResponse().getContentAsString()).get("bookingId").asLong();

        // 4. Double booking prevention (409 Conflict)
        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bReq)))
                .andExpect(status().isConflict());

        // 5. Cancel booking and verify vehicle released
        mockMvc.perform(put("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingStatus").value("CANCELLED"));

        Vehicle released = vehicleRepository.findById(scooter.getVehicleId()).orElseThrow();
        assertThat(released.isAvailability()).isTrue();

        // 6. Re-book, simulate payment, start rental, validate odometer lower check, and complete rental
        MvcResult book2Res = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long booking2Id = objectMapper.readTree(book2Res.getResponse().getContentAsString()).get("bookingId").asLong();

        PaymentRequest payReq = new PaymentRequest();
        payReq.setBookingId(booking2Id);
        payReq.setPaymentMethod(PaymentMethod.UPI);
        payReq.setPaymentReference("aarav@upi");
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentStatus").value("PAID"));

        mockMvc.perform(put("/api/admin/bookings/" + booking2Id + "/start")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingStatus").value("ACTIVE"));

        double pickupOdo = released.getCurrentOdometer();

        // Lower odometer must be rejected
        ReturnRentalRequest badReturn = new ReturnRentalRequest();
        badReturn.setReturnOdometer(Math.max(0, pickupOdo - 10));
        mockMvc.perform(post("/api/admin/rentals/" + booking2Id + "/return")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badReturn)))
                .andExpect(status().isBadRequest());

        // Valid return odometer
        ReturnRentalRequest goodReturn = new ReturnRentalRequest();
        goodReturn.setReturnOdometer(pickupOdo + 75.0);
        goodReturn.setRemarks("Smooth return");
        mockMvc.perform(post("/api/admin/rentals/" + booking2Id + "/return")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(goodReturn)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingStatus").value("COMPLETED"));

        // Verify odometer updated
        Vehicle afterTrip = vehicleRepository.findById(scooter.getVehicleId()).orElseThrow();
        assertThat(afterTrip.getCurrentOdometer()).isEqualTo(pickupOdo + 75.0);

        // Record maintenance & check status
        MaintenanceRequest mReq = new MaintenanceRequest();
        mReq.setServiceDate(LocalDate.now());
        mReq.setServiceCost(BigDecimal.valueOf(850));
        mReq.setDescription("Routine 500km inspection");
        mReq.setOdometerAtService(afterTrip.getCurrentOdometer());
        mReq.setNextServiceDueOdometer(afterTrip.getCurrentOdometer() + 3000);

        mockMvc.perform(post("/api/admin/vehicles/" + scooter.getVehicleId() + "/maintenance")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }
}
