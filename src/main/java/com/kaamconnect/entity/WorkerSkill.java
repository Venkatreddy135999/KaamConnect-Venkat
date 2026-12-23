package com.kaamconnect.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "worker_skills", indexes = {
        @Index(name = "idx_skill_worker", columnList = "worker_id"),
        @Index(name = "idx_skill_name", columnList = "skill_name")
})
public class WorkerSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "worker_id", nullable = false)
    private WorkerProfile worker;

    @Column(name = "skill_name", nullable = false, length = 80)
    private String skillName;

    public WorkerSkill() {}

    public WorkerSkill(WorkerProfile worker, String skillName) {
        this.worker = worker;
        this.skillName = skillName;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public WorkerProfile getWorker() { return worker; }
    public void setWorker(WorkerProfile worker) { this.worker = worker; }

    public String getSkillName() { return skillName; }
    public void setSkillName(String skillName) { this.skillName = skillName; }
}
