package com.kaamconnect.repository;

import com.kaamconnect.entity.WorkerProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface WorkerRepository extends JpaRepository<WorkerProfile, Long> {

    Optional<WorkerProfile> findByUserId(Long userId);
    Optional<WorkerProfile> findByUserEmailIgnoreCase(String email);
    long countByVerifiedFalse();
    long countByVerifiedTrue();

    List<WorkerProfile> findTop6ByVerifiedTrueAndAvailableTrueOrderByAvgRatingDescCompletedJobsCountDesc();

    List<WorkerProfile> findAllByOrderByVerifiedAscIdDesc();

    @Query("""
            SELECT DISTINCT w FROM WorkerProfile w
            LEFT JOIN w.skills s
            WHERE w.user.active = true
              AND (:categoryId IS NULL OR w.category.id = :categoryId)
              AND (:keyword IS NULL OR :keyword = '' OR
                   LOWER(w.user.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(w.category.categoryName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(w.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(s.skillName) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:location IS NULL OR :location = '' OR
                   LOWER(w.location) LIKE LOWER(CONCAT('%', :location, '%')))
              AND (:minPrice IS NULL OR w.price >= :minPrice)
              AND (:maxPrice IS NULL OR w.price <= :maxPrice)
              AND (:minRating IS NULL OR w.avgRating >= :minRating)
              AND (:minExp IS NULL OR w.experience >= :minExp)
              AND (:onlyAvailable = false OR w.available = true)
            """)
    Page<WorkerProfile> searchWorkers(
            @Param("categoryId") Long categoryId,
            @Param("keyword") String keyword,
            @Param("location") String location,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("minRating") Double minRating,
            @Param("minExp") Integer minExp,
            @Param("onlyAvailable") boolean onlyAvailable,
            Pageable pageable
    );
}
