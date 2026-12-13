package com.driveon.repository;

import com.driveon.entity.Vehicle;
import com.driveon.model.FuelType;
import com.driveon.model.MaintenanceStatus;
import com.driveon.model.VehicleCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    Optional<Vehicle> findByRegistrationNumberIgnoreCase(String registrationNumber);

    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);

    List<Vehicle> findByAvailabilityTrue();

    long countByAvailabilityTrue();

    long countByMaintenanceStatus(MaintenanceStatus status);

    @Query("SELECT v FROM Vehicle v WHERE " +
           "(:category IS NULL OR v.category = :category) AND " +
           "(:fuelType IS NULL OR v.fuelType = :fuelType) AND " +
           "(:brand IS NULL OR LOWER(v.brand) LIKE LOWER(CONCAT('%', :brand, '%'))) AND " +
           "(:availability IS NULL OR v.availability = :availability) AND " +
           "(:minPrice IS NULL OR v.dailyRate >= :minPrice) AND " +
           "(:maxPrice IS NULL OR v.dailyRate <= :maxPrice) AND " +
           "(:minHourly IS NULL OR v.hourlyRate >= :minHourly) AND " +
           "(:maxHourly IS NULL OR v.hourlyRate <= :maxHourly) AND " +
           "(:search IS NULL OR LOWER(v.brand) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "   OR LOWER(v.model) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY v.vehicleId ASC")
    List<Vehicle> searchAndFilter(
            @Param("category") VehicleCategory category,
            @Param("fuelType") FuelType fuelType,
            @Param("brand") String brand,
            @Param("availability") Boolean availability,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("minHourly") BigDecimal minHourly,
            @Param("maxHourly") BigDecimal maxHourly,
            @Param("search") String search);
}
