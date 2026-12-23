package com.kaamconnect.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class CategoryRequest {

    private Long id;

    @NotBlank(message = "Category name is required")
    @Size(max = 80)
    private String categoryName;

    @NotBlank(message = "Description is required")
    @Size(max = 320)
    private String description;

    @Size(max = 60)
    private String iconClass = "bi-tools";

    @NotNull
    @DecimalMin("50.00")
    private BigDecimal minHourlyRate = new BigDecimal("150.00");

    @NotNull
    @DecimalMin("50.00")
    private BigDecimal maxHourlyRate = new BigDecimal("400.00");

    @NotBlank
    @Size(max = 240)
    private String billingMethod = "Charged per hour or agreed visit estimate.";

    @Min(1)
    @Max(8)
    private int minBookingHours = 1;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getIconClass() { return iconClass; }
    public void setIconClass(String iconClass) { this.iconClass = iconClass; }

    public BigDecimal getMinHourlyRate() { return minHourlyRate; }
    public void setMinHourlyRate(BigDecimal minHourlyRate) { this.minHourlyRate = minHourlyRate; }

    public BigDecimal getMaxHourlyRate() { return maxHourlyRate; }
    public void setMaxHourlyRate(BigDecimal maxHourlyRate) { this.maxHourlyRate = maxHourlyRate; }

    public String getBillingMethod() { return billingMethod; }
    public void setBillingMethod(String billingMethod) { this.billingMethod = billingMethod; }

    public int getMinBookingHours() { return minBookingHours; }
    public void setMinBookingHours(int minBookingHours) { this.minBookingHours = minBookingHours; }
}
