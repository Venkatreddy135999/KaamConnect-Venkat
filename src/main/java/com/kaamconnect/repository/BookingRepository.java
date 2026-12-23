package com.kaamconnect.repository;

import com.kaamconnect.entity.Booking;
import com.kaamconnect.entity.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByBookingCode(String bookingCode);
    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Booking> findByWorkerIdOrderByCreatedAtDesc(Long workerId);
    List<Booking> findByWorkerIdAndServiceDateAndStatusIn(
            Long workerId, LocalDate serviceDate, Collection<BookingStatus> statuses);

    long countByCustomerIdAndStatusNotIn(Long customerId, Collection<BookingStatus> excludedStatuses);
    long countByWorkerIdAndStatus(Long workerId, BookingStatus status);
    long countByStatus(BookingStatus status);
    Page<Booking> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
