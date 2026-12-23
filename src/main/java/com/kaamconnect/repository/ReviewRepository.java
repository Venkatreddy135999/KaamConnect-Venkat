package com.kaamconnect.repository;

import com.kaamconnect.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    boolean existsByBookingId(Long bookingId);
    Optional<Review> findByBookingId(Long bookingId);
    List<Review> findByWorkerIdOrderByCreatedAtDesc(Long workerId);
    List<Review> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Review> findAllByOrderByCreatedAtDesc();

    @Query("SELECT COALESCE(AVG(r.rating), 0.0) FROM Review r WHERE r.worker.id = :workerId")
    double calculateAverageRating(@Param("workerId") Long workerId);

    long countByWorkerId(Long workerId);
}
