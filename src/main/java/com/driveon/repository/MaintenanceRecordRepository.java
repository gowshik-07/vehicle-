package com.driveon.repository;

import com.driveon.entity.MaintenanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, Long> {
    List<MaintenanceRecord> findByVehicleVehicleIdOrderByServiceDateDesc(Long vehicleId);
    List<MaintenanceRecord> findAllByOrderByServiceDateDesc();
}
