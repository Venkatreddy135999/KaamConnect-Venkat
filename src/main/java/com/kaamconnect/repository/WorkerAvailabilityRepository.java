package com.kaamconnect.repository;

import com.kaamconnect.entity.WorkerAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface WorkerAvailabilityRepository extends JpaRepository<WorkerAvailability, Long> {
    List<WorkerAvailability> findByWorkerIdAndAvailableDateGreaterThanEqualOrderByAvailableDateAscStartTimeAsc(
            Long workerId, LocalDate fromDate);
    List<WorkerAvailability> findByWorkerIdAndAvailableDate(Long workerId, LocalDate date);
}
