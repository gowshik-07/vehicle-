package com.driveon.repository;

import com.driveon.entity.RentalHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RentalHistoryRepository extends JpaRepository<RentalHistory, Long> {
    Optional<RentalHistory> findByBookingBookingId(Long bookingId);
    List<RentalHistory> findByVehicleVehicleIdOrderByCompletedAtDesc(Long vehicleId);
    List<RentalHistory> findByCustomerUserIdOrderByCompletedAtDesc(Long customerId);
}
