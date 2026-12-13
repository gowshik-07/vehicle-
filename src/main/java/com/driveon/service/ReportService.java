package com.driveon.service;

import com.driveon.entity.Booking;
import com.driveon.entity.Customer;
import com.driveon.entity.Payment;
import com.driveon.entity.Vehicle;
import com.driveon.model.BookingStatus;
import com.driveon.model.PaymentStatus;
import com.driveon.model.VehicleCategory;
import com.driveon.repository.BookingRepository;
import com.driveon.repository.CustomerRepository;
import com.driveon.repository.PaymentRepository;
import com.driveon.repository.VehicleRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class ReportService {

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;

    public ReportService(BookingRepository bookingRepository,
                         PaymentRepository paymentRepository,
                         VehicleRepository vehicleRepository,
                         CustomerRepository customerRepository) {
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.vehicleRepository = vehicleRepository;
        this.customerRepository = customerRepository;
    }

    public Map<String, Object> generateSummaryReports() {
        List<Booking> bookings = bookingRepository.findAll();
        List<Payment> payments = paymentRepository.findByPaymentStatus(PaymentStatus.PAID);
        List<Vehicle> vehicles = vehicleRepository.findAll();
        List<Customer> customers = customerRepository.findAll();

        BigDecimal totalRevenue = payments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Monthly rental report
        Map<String, Map<String, Object>> monthlyMap = new LinkedHashMap<>();
        for (Booking b : bookings) {
            String key = b.getCreatedAt().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                    + " " + b.getCreatedAt().getYear();
            monthlyMap.putIfAbsent(key, new LinkedHashMap<>(Map.of(
                    "month", key,
                    "totalBookings", 0L,
                    "revenue", BigDecimal.ZERO
            )));
            Map<String, Object> row = monthlyMap.get(key);
            row.put("totalBookings", ((Long) row.get("totalBookings")) + 1L);
            if (b.getPaymentStatus() == PaymentStatus.PAID) {
                row.put("revenue", ((BigDecimal) row.get("revenue")).add(b.getTotalAmount()));
            }
        }

        // Category-wise rental report
        List<Map<String, Object>> categoryReport = new ArrayList<>();
        for (VehicleCategory cat : VehicleCategory.values()) {
            long count = bookings.stream().filter(b -> b.getVehicle().getCategory() == cat).count();
            BigDecimal rev = bookings.stream()
                    .filter(b -> b.getVehicle().getCategory() == cat && b.getPaymentStatus() == PaymentStatus.PAID)
                    .map(Booking::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            categoryReport.add(Map.of(
                    "category", cat.getDisplayName(),
                    "bookingsCount", count,
                    "revenue", rev
            ));
        }

        // Vehicle utilization report
        List<Map<String, Object>> vehicleReport = new ArrayList<>();
        for (Vehicle v : vehicles) {
            long count = bookings.stream()
                    .filter(b -> b.getVehicle().getVehicleId().equals(v.getVehicleId())
                            && b.getBookingStatus() != BookingStatus.CANCELLED)
                    .count();
            vehicleReport.add(Map.of(
                    "vehicleId", v.getVehicleId(),
                    "vehicle", v.getBrand() + " " + v.getModel(),
                    "registration", v.getRegistrationNumber(),
                    "category", v.getCategoryDisplayName(),
                    "totalBookings", count,
                    "currentOdometer", v.getCurrentOdometer(),
                    "totalDistanceTravelled", v.getTotalDistanceTravelled(),
                    "maintenanceStatus", v.getMaintenanceStatus().name()
            ));
        }

        // Customer booking report
        List<Map<String, Object>> customerReport = new ArrayList<>();
        for (Customer c : customers) {
            long count = bookings.stream()
                    .filter(b -> b.getCustomer().getUserId().equals(c.getUserId()))
                    .count();
            BigDecimal spent = bookings.stream()
                    .filter(b -> b.getCustomer().getUserId().equals(c.getUserId())
                            && b.getPaymentStatus() == PaymentStatus.PAID)
                    .map(Booking::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            customerReport.add(Map.of(
                    "customerId", c.getUserId(),
                    "name", c.getName(),
                    "email", c.getEmail(),
                    "totalBookings", count,
                    "totalSpent", spent
            ));
        }

        Map<String, Object> reports = new LinkedHashMap<>();
        reports.put("totalRevenue", totalRevenue);
        reports.put("totalPaidTransactions", payments.size());
        reports.put("monthlyReport", new ArrayList<>(monthlyMap.values()));
        reports.put("categoryReport", categoryReport);
        reports.put("vehicleUtilizationReport", vehicleReport);
        reports.put("customerBookingReport", customerReport);
        return reports;
    }

    public String exportCsv(String type) {
        StringBuilder sb = new StringBuilder();
        switch (type == null ? "bookings" : type.toLowerCase()) {
            case "vehicles" -> {
                sb.append("Vehicle ID,Category,Brand,Model,Registration,Fuel,Mileage,Hourly Rate,Daily Rate,Current Odometer,Distance Travelled,Maintenance Status,Available\n");
                for (Vehicle v : vehicleRepository.findAll()) {
                    sb.append(v.getVehicleId()).append(",")
                      .append(csv(v.getCategoryDisplayName())).append(",")
                      .append(csv(v.getBrand())).append(",")
                      .append(csv(v.getModel())).append(",")
                      .append(csv(v.getRegistrationNumber())).append(",")
                      .append(v.getFuelType()).append(",")
                      .append(v.getMileage()).append(",")
                      .append(v.getHourlyRate()).append(",")
                      .append(v.getDailyRate()).append(",")
                      .append(v.getCurrentOdometer()).append(",")
                      .append(v.getTotalDistanceTravelled()).append(",")
                      .append(v.getMaintenanceStatus()).append(",")
                      .append(v.isAvailability()).append("\n");
                }
            }
            case "customers" -> {
                sb.append("Customer ID,Name,Email,Phone,Driving License,Address,Active,Total Bookings\n");
                for (Customer c : customerRepository.findAll()) {
                    long count = bookingRepository.findByCustomerUserIdOrderByCreatedAtDesc(c.getUserId()).size();
                    sb.append(c.getUserId()).append(",")
                      .append(csv(c.getName())).append(",")
                      .append(csv(c.getEmail())).append(",")
                      .append(csv(c.getPhone())).append(",")
                      .append(csv(c.getDrivingLicense())).append(",")
                      .append(csv(c.getAddress())).append(",")
                      .append(c.isActive()).append(",")
                      .append(count).append("\n");
                }
            }
            case "revenue" -> {
                sb.append("Transaction ID,Booking Code,Customer,Amount,Payment Method,Status,Paid At\n");
                for (Payment p : paymentRepository.findAll()) {
                    sb.append(csv(p.getTransactionId())).append(",")
                      .append(csv(p.getBooking().getBookingCode())).append(",")
                      .append(csv(p.getCustomer().getName())).append(",")
                      .append(p.getAmount()).append(",")
                      .append(p.getPaymentMethod()).append(",")
                      .append(p.getPaymentStatus()).append(",")
                      .append(p.getPaidAt()).append("\n");
                }
            }
            default -> {
                sb.append("Booking Code,Customer,Vehicle,Category,Rental Type,Duration,Start,End,Total Amount,Booking Status,Payment Status\n");
                for (Booking b : bookingRepository.findAllByOrderByCreatedAtDesc()) {
                    sb.append(csv(b.getBookingCode())).append(",")
                      .append(csv(b.getCustomer().getName())).append(",")
                      .append(csv(b.getVehicle().getBrand() + " " + b.getVehicle().getModel())).append(",")
                      .append(csv(b.getVehicle().getCategoryDisplayName())).append(",")
                      .append(b.getRentalType()).append(",")
                      .append(b.getDurationUnits()).append(",")
                      .append(b.getStartDateTime()).append(",")
                      .append(b.getEndDateTime()).append(",")
                      .append(b.getTotalAmount()).append(",")
                      .append(b.getBookingStatus()).append(",")
                      .append(b.getPaymentStatus()).append("\n");
                }
            }
        }
        return sb.toString();
    }

    private String csv(String value) {
        if (value == null) return "";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
