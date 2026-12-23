package com.kaamconnect.service;

import com.kaamconnect.dto.ReviewRequest;
import com.kaamconnect.entity.Booking;
import com.kaamconnect.entity.BookingStatus;
import com.kaamconnect.entity.Review;
import com.kaamconnect.entity.WorkerProfile;
import com.kaamconnect.exception.BusinessRuleException;
import com.kaamconnect.exception.ResourceNotFoundException;
import com.kaamconnect.repository.BookingRepository;
import com.kaamconnect.repository.ReviewRepository;
import com.kaamconnect.repository.WorkerRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final WorkerRepository workerRepository;
    private final NotificationService notificationService;

    public ReviewService(ReviewRepository reviewRepository,
                         BookingRepository bookingRepository,
                         WorkerRepository workerRepository,
                         NotificationService notificationService) {
        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
        this.workerRepository = workerRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public Review submitReview(Long customerId, ReviewRequest req) {
        Booking booking = bookingRepository.findById(req.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));

        if (!booking.getCustomer().getId().equals(customerId)) {
            throw new AccessDeniedException("Only the customer who booked can review this job.");
        }
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BusinessRuleException("You can submit a review only after the job is completed.");
        }
        if (reviewRepository.existsByBookingId(booking.getId())) {
            throw new BusinessRuleException("You have already reviewed this booking.");
        }

        Review review = new Review(
                booking,
                booking.getCustomer(),
                booking.getWorker(),
                req.getRating(),
                req.getComment() == null ? "" : req.getComment().trim()
        );
        review = reviewRepository.save(review);

        refreshWorkerRating(booking.getWorker());

        notificationService.notify(
                booking.getWorker().getUser(),
                booking.getCustomer().getFullName() + " rated your work " + req.getRating() + "★ on "
                        + booking.getBookingCode() + ".",
                "/worker/reviews"
        );
        return review;
    }

    @Transactional
    public void deleteReview(Long reviewId) {
        reviewRepository.findById(reviewId).ifPresent(review -> {
            WorkerProfile worker = review.getWorker();
            reviewRepository.delete(review);
            reviewRepository.flush();
            refreshWorkerRating(worker);
        });
    }

    @Transactional(readOnly = true)
    public List<Review> getForWorker(Long workerId) {
        return reviewRepository.findByWorkerIdOrderByCreatedAtDesc(workerId);
    }

    @Transactional(readOnly = true)
    public List<Review> getForCustomer(Long customerId) {
        return reviewRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    @Transactional(readOnly = true)
    public List<Review> getAll() {
        return reviewRepository.findAllByOrderByCreatedAtDesc();
    }

    private void refreshWorkerRating(WorkerProfile worker) {
        double avg = reviewRepository.calculateAverageRating(worker.getId());
        long count = reviewRepository.countByWorkerId(worker.getId());
        worker.setAvgRating(Math.round(avg * 10.0) / 10.0);
        worker.setReviewCount((int) count);
        workerRepository.save(worker);
    }
}
