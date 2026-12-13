package com.driveon.repository;

import com.driveon.entity.Payment;
import com.driveon.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByTransactionId(String transactionId);
    List<Payment> findByCustomerUserIdOrderByPaidAtDesc(Long customerId);
    List<Payment> findByBookingBookingIdOrderByPaidAtDesc(Long bookingId);
    List<Payment> findByPaymentStatus(PaymentStatus status);
}
