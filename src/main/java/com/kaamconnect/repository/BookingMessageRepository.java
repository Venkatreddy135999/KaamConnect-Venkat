package com.kaamconnect.repository;

import com.kaamconnect.entity.BookingMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingMessageRepository extends JpaRepository<BookingMessage, Long> {
    List<BookingMessage> findByBookingIdOrderBySentAtAsc(Long bookingId);
}
