package com.kaamconnect.repository;

import com.kaamconnect.entity.WorkerIncentive;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkerIncentiveRepository extends JpaRepository<WorkerIncentive, Long> {
    List<WorkerIncentive> findByWorkerIdOrderByMilestoneNumberDesc(Long workerId);
    boolean existsByWorkerIdAndMilestoneNumber(Long workerId, int milestoneNumber);
}
