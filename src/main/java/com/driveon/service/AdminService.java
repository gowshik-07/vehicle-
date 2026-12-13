package com.driveon.service;

import com.driveon.dto.AdminCustomerUpdateRequest;
import com.driveon.dto.BookingResponse;
import com.driveon.dto.CustomerResponse;
import com.driveon.dto.DashboardStatsResponse;
import com.driveon.entity.Booking;
import com.driveon.entity.Customer;
import com.driveon.entity.Payment;
import com.driveon.entity.Vehicle;
import com.driveon.exception.ConflictException;
import com.driveon.exception.ResourceNotFoundException;
import com.driveon.model.BookingStatus;
import com.driveon.model.MaintenanceStatus;
import com.driveon.model.PaymentStatus;
import com.driveon.model.VehicleCategory;
import com.driveon.repository.BookingRepository;
import com.driveon.repository.CustomerRepository;
import com.driveon.repository.PaymentRepository;
import com.driveon.repository.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final RentalService rentalService;

    public AdminService(VehicleRepository vehicleRepository,
                        CustomerRepository customerRepository,
                        BookingRepository bookingRepository,
                        PaymentRepository paymentRepository,
                        RentalService rentalService) {
        this.vehicleRepository = vehicleRepository;
        this.customerRepository = customerRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.rentalService = rentalService;
    }

    public DashboardStatsResponse getDashboardStats() {
        DashboardStatsResponse stats = new DashboardStatsResponse();
        List<Vehicle> vehicles = vehicleRepository.findAll();
        List<Booking> bookings = bookingRepository.findAll();
        List<Payment> paidPayments = paymentRepository.findByPaymentStatus(PaymentStatus.PAID);

        long totalVehicles = vehicles.size();
        long availableVehicles = vehicles.stream().filter(Vehicle::isAvailability).count();
        long maintenanceVehicles = vehicles.stream()
                .filter(v -> v.getMaintenanceStatus() == MaintenanceStatus.UNDER_MAINTENANCE).count();
        long activeRentals = bookings.stream()
                .filter(b -> b.getBookingStatus() == BookingStatus.ACTIVE).count();
        long rentedVehicles = bookings.stream()
                .filter(b -> b.getBookingStatus() == BookingStatus.ACTIVE
                        || b.getBookingStatus() == BookingStatus.CONFIRMED)
                .map(b -> b.getVehicle().getVehicleId())
                .distinct()
                .count();

        BigDecimal totalRevenue = paidPayments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        stats.setTotalVehicles(totalVehicles);
        stats.setAvailableVehicles(availableVehicles);
        stats.setRentedVehicles(rentedVehicles);
        stats.setMaintenanceVehicles(maintenanceVehicles);
        stats.setTotalCustomers(customerRepository.count());
        stats.setTotalBookings(bookings.size());
        stats.setActiveRentals(activeRentals);
        stats.setPendingBookings(bookingRepository.countByBookingStatus(BookingStatus.PENDING));
        stats.setTotalRevenue(totalRevenue);

        // Category Distribution
        Map<String, Long> categoryDist = new LinkedHashMap<>();
        for (VehicleCategory cat : VehicleCategory.values()) {
            long count = vehicles.stream().filter(v -> v.getCategory() == cat).count();
            categoryDist.put(cat.getDisplayName(), count);
        }
        stats.setCategoryDistribution(categoryDist);

        // Booking Status Distribution
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (BookingStatus bs : BookingStatus.values()) {
            long count = bookings.stream().filter(b -> b.getBookingStatus() == bs).count();
            statusCounts.put(bs.name(), count);
        }
        stats.setBookingStatusCounts(statusCounts);

        // Monthly Revenue (from paid payments)
        Map<String, BigDecimal> monthlyMap = new LinkedHashMap<>();
        paidPayments.stream()
                .sorted(Comparator.comparing(Payment::getPaidAt))
                .forEach(p -> {
                    String monthKey = p.getPaidAt().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                            + " " + p.getPaidAt().getYear();
                    monthlyMap.merge(monthKey, p.getAmount(), BigDecimal::add);
                });
        List<Map<String, Object>> monthlyList = new ArrayList<>();
        monthlyMap.forEach((m, rev) -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("month", m);
            item.put("revenue", rev);
            monthlyList.add(item);
        });
        stats.setMonthlyRevenue(monthlyList);

        // Vehicle Utilization (bookings & distance per vehicle)
        List<Map<String, Object>> utilization = vehicles.stream().map(v -> {
            long count = bookings.stream()
                    .filter(b -> b.getVehicle().getVehicleId().equals(v.getVehicleId())
                            && b.getBookingStatus() != BookingStatus.CANCELLED)
                    .count();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("vehicleId", v.getVehicleId());
            row.put("name", v.getBrand() + " " + v.getModel());
            row.put("category", v.getCategoryDisplayName());
            row.put("bookingsCount", count);
            row.put("totalDistance", v.getTotalDistanceTravelled());
            row.put("available", v.isAvailability());
            row.put("maintenanceStatus", v.getMaintenanceStatus());
            return row;
        }).collect(Collectors.toList());
        stats.setVehicleUtilization(utilization);

        return stats;
    }

    public List<CustomerResponse> getCustomers(String search) {
        List<Customer> customers = (search != null && !search.isBlank())
                ? customerRepository.searchCustomers(search.trim())
                : customerRepository.findAll();

        return customers.stream().map(this::toCustomerResponse).collect(Collectors.toList());
    }

    public List<BookingResponse> getCustomerBookingHistory(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException("Customer not found.");
        }
        return bookingRepository.findByCustomerUserIdOrderByCreatedAtDesc(customerId)
                .stream()
                .map(b -> rentalService.toResponse(b, true))
                .collect(Collectors.toList());
    }

    @Transactional
    public CustomerResponse updateCustomer(Long customerId, AdminCustomerUpdateRequest req) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found."));

        if (!customer.getDrivingLicense().equalsIgnoreCase(req.getDrivingLicense())
                && customerRepository.existsByDrivingLicenseIgnoreCase(req.getDrivingLicense())) {
            throw new ConflictException("Driving licence is already assigned to another customer.");
        }

        customer.setName(req.getName());
        customer.setEmail(req.getEmail());
        customer.setPhone(req.getPhone());
        customer.setDrivingLicense(req.getDrivingLicense());
        customer.setAddress(req.getAddress());
        if (req.getActive() != null) {
            customer.setActive(req.getActive());
        }
        return toCustomerResponse(customerRepository.save(customer));
    }

    @Transactional
    public CustomerResponse toggleCustomerStatus(Long customerId, boolean active) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found."));
        customer.setActive(active);
        return toCustomerResponse(customerRepository.save(customer));
    }

    private CustomerResponse toCustomerResponse(Customer c) {
        CustomerResponse dto = new CustomerResponse();
        dto.setUserId(c.getUserId());
        dto.setName(c.getName());
        dto.setEmail(c.getEmail());
        dto.setPhone(c.getPhone());
        dto.setDrivingLicense(c.getDrivingLicense());
        dto.setAddress(c.getAddress());
        dto.setActive(c.isActive());
        dto.setTotalBookings(bookingRepository.findByCustomerUserIdOrderByCreatedAtDesc(c.getUserId()).size());
        dto.setCreatedAt(c.getCreatedAt());
        return dto;
    }
}
