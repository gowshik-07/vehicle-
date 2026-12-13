package com.driveon.service;

import com.driveon.dto.PaymentRequest;
import com.driveon.dto.PaymentResponse;
import com.driveon.entity.Booking;
import com.driveon.entity.Customer;
import com.driveon.entity.Payment;
import com.driveon.exception.BusinessValidationException;
import com.driveon.exception.ResourceNotFoundException;
import com.driveon.exception.UnauthorizedAccessException;
import com.driveon.model.BookingStatus;
import com.driveon.model.PaymentStatus;
import com.driveon.repository.BookingRepository;
import com.driveon.repository.CustomerRepository;
import com.driveon.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Academic Payment Simulation Service.
 * Never collects or stores real card credentials.
 */
@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;

    public PaymentService(PaymentRepository paymentRepository,
                          BookingRepository bookingRepository,
                          CustomerRepository customerRepository) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
    }

    @Transactional
    public PaymentResponse processSimulatedPayment(String customerEmail, PaymentRequest request) {
        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));

        if (!booking.getCustomer().getEmail().equalsIgnoreCase(customerEmail)) {
            throw new UnauthorizedAccessException("You can only pay for your own bookings.");
        }
        if (booking.getBookingStatus() == BookingStatus.CANCELLED) {
            throw new BusinessValidationException("Cannot pay for a cancelled booking.");
        }
        if (booking.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BusinessValidationException("This booking has already been paid.");
        }

        Payment payment = new Payment();
        payment.setTransactionId("TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase());
        payment.setBooking(booking);
        payment.setCustomer(booking.getCustomer());
        payment.setAmount(booking.getTotalAmount());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setPaymentReference(sanitizeReference(request.getPaymentReference(), request.getPaymentMethod().name()));
        payment.setPaidAt(LocalDateTime.now());

        if (request.isSimulateFailure()) {
            payment.setPaymentStatus(PaymentStatus.FAILED);
            booking.setPaymentStatus(PaymentStatus.FAILED);
        } else {
            payment.setPaymentStatus(PaymentStatus.PAID);
            booking.setPaymentStatus(PaymentStatus.PAID);
            if (booking.getBookingStatus() == BookingStatus.PENDING) {
                booking.setBookingStatus(BookingStatus.CONFIRMED);
            }
        }

        bookingRepository.save(booking);
        Payment saved = paymentRepository.save(payment);
        return toResponse(saved);
    }

    public PaymentResponse getPaymentDetails(Long paymentId, String requesterEmail, boolean isAdmin) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment record not found."));

        if (!isAdmin && !payment.getCustomer().getEmail().equalsIgnoreCase(requesterEmail)) {
            throw new UnauthorizedAccessException("Access denied to this payment record.");
        }
        return toResponse(payment);
    }

    public List<PaymentResponse> getCustomerPayments(String customerEmail) {
        Customer customer = customerRepository.findByEmailIgnoreCase(customerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found."));
        return paymentRepository.findByCustomerUserIdOrderByPaidAtDesc(customer.getUserId())
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private String sanitizeReference(String rawRef, String method) {
        if (rawRef == null || rawRef.isBlank()) {
            return "SIM-" + method + "-DEMO";
        }
        String trimmed = rawRef.trim();
        return trimmed.length() > 40 ? trimmed.substring(0, 40) : trimmed;
    }

    public PaymentResponse toResponse(Payment p) {
        PaymentResponse dto = new PaymentResponse();
        dto.setPaymentId(p.getPaymentId());
        dto.setTransactionId(p.getTransactionId());
        dto.setBookingId(p.getBooking().getBookingId());
        dto.setBookingCode(p.getBooking().getBookingCode());
        dto.setCustomerId(p.getCustomer().getUserId());
        dto.setCustomerName(p.getCustomer().getName());
        dto.setVehicleName(p.getBooking().getVehicle().getBrand() + " " + p.getBooking().getVehicle().getModel());
        dto.setAmount(p.getAmount());
        dto.setPaymentMethod(p.getPaymentMethod());
        dto.setPaymentStatus(p.getPaymentStatus());
        dto.setPaymentReference(p.getPaymentReference());
        dto.setPaidAt(p.getPaidAt());
        return dto;
    }
}
