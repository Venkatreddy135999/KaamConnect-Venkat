package com.kaamconnect.dto;

import com.kaamconnect.entity.PaymentMethod;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

public class BookingRequest {

    @NotNull(message = "Worker selection is required")
    private Long workerId;

    @NotNull(message = "Service date is required")
    @FutureOrPresent(message = "Service date cannot be in the past")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate serviceDate;

    @NotNull(message = "Service time is required")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime serviceTime;

    @Min(value = 1, message = "Minimum booking duration is 1 hour")
    @Max(value = 12, message = "Maximum single booking duration is 12 hours")
    private int estimatedHours = 2;

    @NotBlank(message = "Service address is required")
    @Size(min = 10, max = 500, message = "Please provide a complete service address")
    private String serviceAddress;

    @NotBlank(message = "Work description is required")
    @Size(min = 10, max = 1000, message = "Please describe the work needed (at least 10 characters)")
    private String workDescription;

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod = PaymentMethod.UPI;

    public Long getWorkerId() { return workerId; }
    public void setWorkerId(Long workerId) { this.workerId = workerId; }

    public LocalDate getServiceDate() { return serviceDate; }
    public void setServiceDate(LocalDate serviceDate) { this.serviceDate = serviceDate; }

    public LocalTime getServiceTime() { return serviceTime; }
    public void setServiceTime(LocalTime serviceTime) { this.serviceTime = serviceTime; }

    public int getEstimatedHours() { return estimatedHours; }
    public void setEstimatedHours(int estimatedHours) { this.estimatedHours = estimatedHours; }

    public String getServiceAddress() { return serviceAddress; }
    public void setServiceAddress(String serviceAddress) { this.serviceAddress = serviceAddress; }

    public String getWorkDescription() { return workDescription; }
    public void setWorkDescription(String workDescription) { this.workDescription = workDescription; }

    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }
}
