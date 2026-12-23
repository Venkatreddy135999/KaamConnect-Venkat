package com.kaamconnect.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "worker_profiles", indexes = {
        @Index(name = "idx_worker_location", columnList = "location"),
        @Index(name = "idx_worker_category", columnList = "category_id"),
        @Index(name = "idx_worker_price", columnList = "price"),
        @Index(name = "idx_worker_verified", columnList = "verified")
})
public class WorkerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id", nullable = false)
    private ServiceCategory category;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(nullable = false)
    private int experience;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "billing_note", length = 200)
    private String billingNote;

    @Column(nullable = false, length = 120)
    private String location;

    @Column(name = "profile_image", length = 255)
    private String profileImage;

    @Column(nullable = false)
    private boolean verified = false;

    @Column(nullable = false)
    private boolean available = true;

    @Column(name = "avg_rating", nullable = false)
    private double avgRating = 0.0;

    @Column(name = "review_count", nullable = false)
    private int reviewCount = 0;

    @Column(name = "completed_jobs_count", nullable = false)
    private int completedJobsCount = 0;

    @Column(name = "total_incentives_earned", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalIncentivesEarned = BigDecimal.ZERO;

    @OneToMany(mappedBy = "worker", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<WorkerSkill> skills = new ArrayList<>();

    public WorkerProfile() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public ServiceCategory getCategory() { return category; }
    public void setCategory(ServiceCategory category) { this.category = category; }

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

    public String getProfileImage() { return profileImage; }
    public void setProfileImage(String profileImage) { this.profileImage = profileImage; }

    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public double getAvgRating() { return avgRating; }
    public void setAvgRating(double avgRating) { this.avgRating = avgRating; }

    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }

    public int getCompletedJobsCount() { return completedJobsCount; }
    public void setCompletedJobsCount(int completedJobsCount) { this.completedJobsCount = completedJobsCount; }

    public BigDecimal getTotalIncentivesEarned() { return totalIncentivesEarned; }
    public void setTotalIncentivesEarned(BigDecimal totalIncentivesEarned) { this.totalIncentivesEarned = totalIncentivesEarned; }

    public List<WorkerSkill> getSkills() { return skills; }
    public void setSkills(List<WorkerSkill> skills) { this.skills = skills; }

    public void replaceSkills(List<String> skillNames) {
        this.skills.clear();
        if (skillNames != null) {
            for (String raw : skillNames) {
                String trimmed = raw == null ? "" : raw.trim();
                if (!trimmed.isEmpty()) {
                    this.skills.add(new WorkerSkill(this, trimmed));
                }
            }
        }
    }
}
