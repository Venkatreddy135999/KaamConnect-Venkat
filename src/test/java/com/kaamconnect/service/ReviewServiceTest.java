package com.kaamconnect.service;

import com.kaamconnect.dto.ReviewRequest;
import com.kaamconnect.entity.Booking;
import com.kaamconnect.entity.BookingStatus;
import com.kaamconnect.entity.User;
import com.kaamconnect.exception.BusinessRuleException;
import com.kaamconnect.repository.BookingRepository;
import com.kaamconnect.repository.ReviewRepository;
import com.kaamconnect.repository.WorkerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock private ReviewRepository reviewRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private WorkerRepository workerRepository;
    @Mock private NotificationService notificationService;

    @Test
    void cannotReviewUncompletedBooking() {
        ReviewService service = new ReviewService(reviewRepository, bookingRepository, workerRepository, notificationService);
        User customer = new User();
        customer.setId(5L);

        Booking booking = new Booking();
        booking.setId(1L);
        booking.setCustomer(customer);
        booking.setStatus(BookingStatus.CONFIRMED);

        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        ReviewRequest req = new ReviewRequest();
        req.setBookingId(1L);
        req.setRating(5);

        assertThrows(BusinessRuleException.class, () -> service.submitReview(5L, req));
    }

    @Test
    void preventsDuplicateReviewForSameBooking() {
        ReviewService service = new ReviewService(reviewRepository, bookingRepository, workerRepository, notificationService);
        User customer = new User();
        customer.setId(5L);

        Booking booking = new Booking();
        booking.setId(2L);
        booking.setCustomer(customer);
        booking.setStatus(BookingStatus.COMPLETED);

        when(bookingRepository.findById(2L)).thenReturn(Optional.of(booking));
        when(reviewRepository.existsByBookingId(2L)).thenReturn(true);

        ReviewRequest req = new ReviewRequest();
        req.setBookingId(2L);
        req.setRating(4);

        assertThrows(BusinessRuleException.class, () -> service.submitReview(5L, req));
    }
}
