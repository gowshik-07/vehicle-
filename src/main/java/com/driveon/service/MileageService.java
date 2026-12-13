package com.driveon.service;

import com.driveon.dto.MaintenanceRequest;
import com.driveon.entity.MaintenanceRecord;
import com.driveon.entity.RentalHistory;
import com.driveon.entity.Vehicle;
import com.driveon.exception.BusinessValidationException;
import com.driveon.model.MaintenanceStatus;
import com.driveon.repository.MaintenanceRecordRepository;
import com.driveon.repository.RentalHistoryRepository;
import com.driveon.repository.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class MileageService {

    private final FleetManager fleetManager;
    private final VehicleRepository vehicleRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final RentalHistoryRepository rentalHistoryRepository;

    public MileageService(FleetManager fleetManager,
                          VehicleRepository vehicleRepository,
                          MaintenanceRecordRepository maintenanceRecordRepository,
                          RentalHistoryRepository rentalHistoryRepository) {
        this.fleetManager = fleetManager;
        this.vehicleRepository = vehicleRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.rentalHistoryRepository = rentalHistoryRepository;
    }

    public Map<String, Object> getVehicleMileageReport(Long vehicleId) {
        Vehicle v = fleetManager.getVehicleEntity(vehicleId);
        List<RentalHistory> history = rentalHistoryRepository.findByVehicleVehicleIdOrderByCompletedAtDesc(vehicleId);
        List<MaintenanceRecord> maintenance = maintenanceRecordRepository.findByVehicleVehicleIdOrderByServiceDateDesc(vehicleId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("vehicleId", v.getVehicleId());
        result.put("vehicleName", v.getBrand() + " " + v.getModel());
        result.put("registrationNumber", v.getRegistrationNumber());
        result.put("currentOdometer", v.getCurrentOdometer());
        result.put("previousOdometer", v.getPreviousOdometer());
        result.put("totalDistanceTravelled", v.getTotalDistanceTravelled());
        result.put("fuelEfficiency", v.getMileage() + " " + v.getMileageUnitLabel());
        result.put("lastServiceDate", v.getLastServiceDate());
        result.put("nextServiceDue", v.getNextServiceDue());
        result.put("maintenanceStatus", v.getMaintenanceStatus());
        result.put("needsServicing", v.needsServicing());
        result.put("tripHistory", history.stream().map(h -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("historyId", h.getHistoryId());
            m.put("bookingCode", h.getBooking().getBookingCode());
            m.put("customerName", h.getCustomer().getName());
            m.put("pickupOdometer", h.getPickupOdometer());
            m.put("returnOdometer", h.getReturnOdometer());
            m.put("distanceTravelled", h.getDistanceTravelled());
            m.put("completedAt", h.getCompletedAt());
            m.put("remarks", h.getRemarks());
            return m;
        }).collect(Collectors.toList()));
        result.put("maintenanceRecords", maintenance.stream().map(mr -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("maintenanceId", mr.getMaintenanceId());
            m.put("serviceDate", mr.getServiceDate());
            m.put("serviceCost", mr.getServiceCost());
            m.put("description", mr.getDescription());
            m.put("odometerAtService", mr.getOdometerAtService());
            m.put("nextServiceDueOdometer", mr.getNextServiceDueOdometer());
            m.put("status", mr.getStatus());
            return m;
        }).collect(Collectors.toList()));
        return result;
    }

    @Transactional
    public Vehicle updateOdometer(Long vehicleId, double newOdometer) {
        Vehicle v = fleetManager.getVehicleEntity(vehicleId);
        if (newOdometer < v.getCurrentOdometer()) {
            throw new BusinessValidationException("Odometer reading cannot be lower than current reading (" + v.getCurrentOdometer() + " km).");
        }
        v.recordTripOdometer(newOdometer);
        return vehicleRepository.save(v);
    }

    @Transactional
    public Vehicle updateMaintenanceStatus(Long vehicleId, MaintenanceStatus status) {
        Vehicle v = fleetManager.getVehicleEntity(vehicleId);
        v.setMaintenanceStatus(status);
        if (status == MaintenanceStatus.UNDER_MAINTENANCE) {
            v.setAvailability(false);
        } else if (status == MaintenanceStatus.OPERATIONAL) {
            v.setAvailability(true);
        }
        return vehicleRepository.save(v);
    }

    @Transactional
    public MaintenanceRecord recordServicing(Long vehicleId, MaintenanceRequest request) {
        Vehicle v = fleetManager.getVehicleEntity(vehicleId);
        double odo = request.getOdometerAtService() != null ? request.getOdometerAtService() : v.getCurrentOdometer();
        if (odo < v.getCurrentOdometer()) {
            throw new BusinessValidationException("Service odometer cannot be lower than current odometer.");
        }

        double nextDue = request.getNextServiceDueOdometer() != null
                ? request.getNextServiceDueOdometer()
                : odo + v.getDefaultServiceIntervalKm();

        MaintenanceRecord record = new MaintenanceRecord();
        record.setVehicle(v);
        record.setServiceDate(request.getServiceDate());
        record.setServiceCost(request.getServiceCost());
        record.setDescription(request.getDescription());
        record.setOdometerAtService(odo);
        record.setNextServiceDueOdometer(nextDue);
        record.setStatus(request.getStatus() != null ? request.getStatus() : "COMPLETED");

        v.setCurrentOdometer(odo);
        v.setLastServiceDate(request.getServiceDate());
        v.setNextServiceDue(nextDue);
        if ("IN_PROGRESS".equalsIgnoreCase(record.getStatus())) {
            v.setMaintenanceStatus(MaintenanceStatus.UNDER_MAINTENANCE);
            v.setAvailability(false);
        } else {
            v.setMaintenanceStatus(MaintenanceStatus.OPERATIONAL);
            v.setAvailability(true);
        }
        vehicleRepository.save(v);
        return maintenanceRecordRepository.save(record);
    }
}
