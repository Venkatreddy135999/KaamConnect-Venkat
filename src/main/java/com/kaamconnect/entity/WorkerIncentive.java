package com.kaamconnect.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Automatic milestone bonus credited to a worker after every 5 completed bookings.
 */
@Entity
@Table(name = "worker_incentives",
        uniqueConstraints = @UniqueConstraint(name = "uk_worker_milestone", columnNames = {"worker_id", "milestone_number"}),
        indexes = @Index(name = "idx_incentive_worker", columnList = "worker_id"))
public class WorkerIncentive {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "worker_id", nullable = false)
    private WorkerProfile worker;

    @Column(name = "milestone_number", nullable = false)
    private int milestoneNumber;

    @Column(name = "jobs_completed_at_award", nullable = false)
    private int jobsCompletedAtAward;

    @Column(name = "bonus_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal bonusAmount;

    @Column(name = "trigger_booking_code", length = 32)
    private String triggerBookingCode;

    @Column(nullable = false, length = 24)
    private String status = "CREDITED";

    @Column(name = "awarded_at", nullable = false, updatable = false)
    private LocalDateTime awardedAt;

    @PrePersist
    protected void onAward() {
        if (this.awardedAt == null) this.awardedAt = LocalDateTime.now();
    }

    public WorkerIncentive() {}

    public WorkerIncentive(WorkerProfile worker, int milestoneNumber, int jobsCompletedAtAward,
                           BigDecimal bonusAmount, String triggerBookingCode) {
        this.worker = worker;
        this.milestoneNumber = milestoneNumber;
        this.jobsCompletedAtAward = jobsCompletedAtAward;
        this.bonusAmount = bonusAmount;
        this.triggerBookingCode = triggerBookingCode;
        this.status = "CREDITED";
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public WorkerProfile getWorker() { return worker; }
    public void setWorker(WorkerProfile worker) { this.worker = worker; }

    public int getMilestoneNumber() { return milestoneNumber; }
    public void setMilestoneNumber(int milestoneNumber) { this.milestoneNumber = milestoneNumber; }

    public int getJobsCompletedAtAward() { return jobsCompletedAtAward; }
    public void setJobsCompletedAtAward(int jobsCompletedAtAward) { this.jobsCompletedAtAward = jobsCompletedAtAward; }

    public BigDecimal getBonusAmount() { return bonusAmount; }
    public void setBonusAmount(BigDecimal bonusAmount) { this.bonusAmount = bonusAmount; }

    public String getTriggerBookingCode() { return triggerBookingCode; }
    public void setTriggerBookingCode(String triggerBookingCode) { this.triggerBookingCode = triggerBookingCode; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getAwardedAt() { return awardedAt; }
    public void setAwardedAt(LocalDateTime awardedAt) { this.awardedAt = awardedAt; }
}
