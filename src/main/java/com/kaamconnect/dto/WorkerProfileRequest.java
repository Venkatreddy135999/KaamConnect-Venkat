package com.kaamconnect.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class WorkerProfileRequest {

    @NotNull(message = "Please select your profession")
    private Long categoryId;

    @NotBlank(message = "About / work summary is required")
    @Size(min = 20, max = 1000, message = "Description must be between 20 and 1000 characters")
    private String description;

    @Min(value = 0, message = "Experience cannot be negative")
    @Max(value = 60, message = "Experience seems too high")
    private int experience;

    @NotNull(message = "Hourly rate is required")
    @DecimalMin(value = "50.00", message = "Minimum rate is ₹50/hr")
    @DecimalMax(value = "5000.00", message = "Please enter a reasonable hourly rate")
    private BigDecimal price;

    @Size(max = 200)
    private String billingNote;

    @NotBlank(message = "Service location is required")
    @Size(max = 120)
    private String location;

    private String skillsCsv;

    private boolean available = true;

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getExperience() { return experience; }
    public void setExperience(int experience) { this.experience = experience; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public String getBillingNote() { return billingNote; }
    public void setBillingNote(String billingNote) { this.billingNote = billingNote; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getSkillsCsv() { return skillsCsv; }
    public void setSkillsCsv(String skillsCsv) { this.skillsCsv = skillsCsv; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}
