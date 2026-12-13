package com.driveon.entity;

import com.driveon.model.UserRole;
import jakarta.persistence.*;

/**
 * Inheritance Pillar: Customer extends User with driving licence and address details.
 */
@Entity
@Table(name = "customers")
@PrimaryKeyJoinColumn(name = "user_id")
public class Customer extends User {

    @Column(name = "driving_license", nullable = false, unique = true, length = 50)
    private String drivingLicense;

    @Column(name = "address", nullable = false, length = 255)
    private String address;

    protected Customer() {
        super();
    }

    public Customer(String name, String email, String phone, String passwordHash,
                    String drivingLicense, String address) {
        super(name, email, phone, passwordHash, UserRole.CUSTOMER);
        setDrivingLicense(drivingLicense);
        setAddress(address);
    }

    @Override
    public String getDisplayRoleLabel() {
        return "Verified Customer";
    }

    public String getDrivingLicense() {
        return drivingLicense;
    }

    public void setDrivingLicense(String drivingLicense) {
        if (drivingLicense == null || drivingLicense.trim().length() < 5) {
            throw new IllegalArgumentException("Driving licence number must be at least 5 characters.");
        }
        this.drivingLicense = drivingLicense.trim().toUpperCase();
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        if (address == null || address.trim().length() < 5) {
            throw new IllegalArgumentException("Address must be at least 5 characters.");
        }
        this.address = address.trim();
    }
}
