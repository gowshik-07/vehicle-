package com.driveon.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public class ReturnRentalRequest {
    @NotNull(message = "Return odometer reading is required")
    @PositiveOrZero(message = "Return odometer cannot be negative")
    private Double returnOdometer;

    private String remarks;

    public Double getReturnOdometer() { return returnOdometer; }
    public void setReturnOdometer(Double returnOdometer) { this.returnOdometer = returnOdometer; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
