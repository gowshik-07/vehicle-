package com.driveon.repository;

import com.driveon.entity.Pricing;
import com.driveon.model.VehicleCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PricingRepository extends JpaRepository<Pricing, Long> {
    Optional<Pricing> findByCategory(VehicleCategory category);
}
