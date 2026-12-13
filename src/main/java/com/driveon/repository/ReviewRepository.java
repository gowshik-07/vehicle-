package com.driveon.repository;

import com.driveon.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByVehicleVehicleIdOrderByCreatedAtDesc(Long vehicleId);
}
