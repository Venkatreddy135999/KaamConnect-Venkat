package com.kaamconnect.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "service_categories", indexes = {
        @Index(name = "idx_category_name", columnList = "category_name", unique = true)
})
public class ServiceCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "category_name", nullable = false, unique = true, length = 80)
    private String categoryName;

    @Column(nullable = false, length = 320)
    private String description;

    @Column(length = 255)
    private String image;

    @Column(name = "icon_class", length = 60)
    private String iconClass = "bi-tools";

    @Column(name = "min_hourly_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal minHourlyRate = new BigDecimal("150.00");

    @Column(name = "max_hourly_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal maxHourlyRate = new BigDecimal("400.00");

    @Column(name = "billing_method", nullable = false, length = 240)
    private String billingMethod = "Charged per hour or agreed visit estimate.";

    @Column(name = "min_booking_hours", nullable = false)
    private int minBookingHours = 1;

    public ServiceCategory() {}

    public ServiceCategory(String categoryName, String description, String iconClass,
                           BigDecimal minHourlyRate, BigDecimal maxHourlyRate,
                           String billingMethod, int minBookingHours) {
        this.categoryName = categoryName;
        this.description = description;
        this.iconClass = iconClass;
        this.minHourlyRate = minHourlyRate;
        this.maxHourlyRate = maxHourlyRate;
        this.billingMethod = billingMethod;
        this.minBookingHours = minBookingHours;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }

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
