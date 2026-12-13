package com.driveon.repository;

import com.driveon.entity.Booking;
import com.driveon.model.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByBookingCodeIgnoreCase(String bookingCode);

    List<Booking> findByCustomerUserIdOrderByCreatedAtDesc(Long customerId);

    List<Booking> findByVehicleVehicleIdOrderByStartDateTimeAsc(Long vehicleId);

    List<Booking> findAllByOrderByCreatedAtDesc();

    List<Booking> findByBookingStatusOrderByCreatedAtDesc(BookingStatus status);

    long countByBookingStatus(BookingStatus status);

    /**
     * Checks overlapping bookings for a vehicle to enforce double-booking prevention.
     */
    @Query("SELECT b FROM Booking b WHERE b.vehicle.vehicleId = :vehicleId " +
           "AND b.bookingStatus IN :activeStatuses " +
           "AND b.startDateTime < :endTime AND b.endDateTime > :startTime")
    List<Booking> findOverlappingVehicleBookings(
            @Param("vehicleId") Long vehicleId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("activeStatuses") List<BookingStatus> activeStatuses);

    /**
     * Checks overlapping bookings for a customer so a customer cannot book overlapping periods.
     */
    @Query("SELECT b FROM Booking b WHERE b.customer.userId = :customerId " +
           "AND b.bookingStatus IN :activeStatuses " +
           "AND b.startDateTime < :endTime AND b.endDateTime > :startTime")
    List<Booking> findOverlappingCustomerBookings(
            @Param("customerId") Long customerId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("activeStatuses") List<BookingStatus> activeStatuses);

    /**
     * Active/confirmed future bookings for vehicle availability calendar.
     */
    @Query("SELECT b FROM Booking b WHERE b.vehicle.vehicleId = :vehicleId " +
           "AND b.bookingStatus IN :activeStatuses " +
           "AND b.endDateTime >= :fromTime " +
           "ORDER BY b.startDateTime ASC")
    List<Booking> findUpcomingBlockedSlots(
            @Param("vehicleId") Long vehicleId,
            @Param("fromTime") LocalDateTime fromTime,
            @Param("activeStatuses") List<BookingStatus> activeStatuses);

    boolean existsByVehicleVehicleIdAndBookingStatusIn(Long vehicleId, List<BookingStatus> statuses);
}
