package com.driveon.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ProfileUpdateRequest {
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100)
    private String name;

    @NotBlank(message = "Phone number is required")
    @Size(min = 10, max = 20)
    private String phone;

    @NotBlank(message = "Driving licence number is required")
    @Size(min = 5, max = 50)
    private String drivingLicense;

    @NotBlank(message = "Address is required")
    @Size(min = 5, max = 255)
    private String address;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getDrivingLicense() { return drivingLicense; }
    public void setDrivingLicense(String drivingLicense) { this.drivingLicense = drivingLicense; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
}
