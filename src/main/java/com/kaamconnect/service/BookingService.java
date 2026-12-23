package com.kaamconnect.service;

import com.kaamconnect.crypto.BookingCryptoService;
import com.kaamconnect.crypto.EncryptedPayload;
import com.kaamconnect.dto.BookingMessageDto;
import com.kaamconnect.dto.BookingRequest;
import com.kaamconnect.dto.BookingViewDto;
import com.kaamconnect.dto.PriceEstimateDto;
import com.kaamconnect.entity.*;
import com.kaamconnect.exception.BusinessRuleException;
import com.kaamconnect.exception.ResourceNotFoundException;
import com.kaamconnect.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/**
 * Orchestrates the complete booking lifecycle:
 * <ul>
 *   <li>Overlap prevention for the same worker</li>
 *   <li>Reasonable pricing & automatic 30% first-time customer discount</li>
 *   <li>AES-256-GCM end-to-end encryption of service address, description, and post-booking messages</li>
 *   <li>Authorized state transitions across customer, worker, and admin</li>
 *   <li>Automatic worker incentive bonus after every 5 completed jobs</li>
 * </ul>
 */
@Service
public class BookingService {

    private static final List<BookingStatus> ACTIVE_SLOT_STATUSES = List.of(
            BookingStatus.PENDING, BookingStatus.ACCEPTED, BookingStatus.CONFIRMED, BookingStatus.IN_PROGRESS
    );

    private final BookingRepository bookingRepository;
    private final BookingMessageRepository messageRepository;
    private final WorkerRepository workerRepository;
    private final WorkerIncentiveRepository incentiveRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final ReviewRepository reviewRepository;
    private final PricingService pricingService;
    private final PaymentService paymentService;
    private final NotificationService notificationService;
    private final BookingCryptoService cryptoService;
    private final int incentiveEveryNJobs;
    private final BigDecimal incentiveBonusAmount;

    public BookingService(BookingRepository bookingRepository,
                          BookingMessageRepository messageRepository,
                          WorkerRepository workerRepository,
                          WorkerIncentiveRepository incentiveRepository,
                          UserRepository userRepository,
                          PaymentRepository paymentRepository,
                          ReviewRepository reviewRepository,
                          PricingService pricingService,
                          PaymentService paymentService,
                          NotificationService notificationService,
                          BookingCryptoService cryptoService,
                          @Value("${kaamconnect.incentive.every-n-jobs:5}") int incentiveEveryNJobs,
                          @Value("${kaamconnect.incentive.bonus-amount:500.00}") BigDecimal incentiveBonusAmount) {
        this.bookingRepository = bookingRepository;
        this.messageRepository = messageRepository;
        this.workerRepository = workerRepository;
        this.incentiveRepository = incentiveRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.reviewRepository = reviewRepository;
        this.pricingService = pricingService;
        this.paymentService = paymentService;
        this.notificationService = notificationService;
        this.cryptoService = cryptoService;
        this.incentiveEveryNJobs = incentiveEveryNJobs;
        this.incentiveBonusAmount = incentiveBonusAmount;
    }

    @Transactional
    public Booking createBooking(Long customerId, BookingRequest req) {
        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found."));
        WorkerProfile worker = workerRepository.findById(req.getWorkerId())
                .orElseThrow(() -> new ResourceNotFoundException("Worker not found."));

        if (!worker.getUser().isActive()) {
            throw new BusinessRuleException("This worker is currently unavailable.");
        }
        if (worker.getUser().getId().equals(customer.getId())) {
            throw new BusinessRuleException("You cannot book your own worker profile.");
        }
        if (req.getServiceDate().isBefore(LocalDate.now())) {
            throw new BusinessRuleException("Service date cannot be in the past.");
        }
        if (req.getServiceDate().equals(LocalDate.now())
                && req.getServiceTime().isBefore(LocalTime.now().plusMinutes(15))) {
            throw new BusinessRuleException("Please choose a time at least 15 minutes from now.");
        }

        PriceEstimateDto estimate = pricingService.calculateEstimate(customerId, worker, req.getEstimatedHours());
        ensureNoOverlap(worker.getId(), req.getServiceDate(), req.getServiceTime(), estimate.billableHours());

        String bookingCode = generateBookingCode();
        Long workerUserId = worker.getUser().getId();

        // Real AES-256-GCM end-to-end encryption bound to (bookingCode, customerId, workerUserId)
        EncryptedPayload encAddress = cryptoService.encrypt(
                bookingCode, customer.getId(), workerUserId, "service_address", req.getServiceAddress().trim());
        EncryptedPayload encDescription = cryptoService.encrypt(
                bookingCode, customer.getId(), workerUserId, "work_description", req.getWorkDescription().trim());

        Booking booking = new Booking();
        booking.setBookingCode(bookingCode);
        booking.setCustomer(customer);
        booking.setWorker(worker);
        booking.setServiceDate(req.getServiceDate());
        booking.setServiceTime(req.getServiceTime());
        booking.setEstimatedHours(estimate.billableHours());
        booking.setServiceAddress(encAddress.envelope());
        booking.setWorkDescription(encDescription.envelope());
        booking.setHourlyRate(estimate.hourlyRate());
        booking.setSubtotalAmount(estimate.subtotal());
        booking.setDiscountAmount(estimate.discountAmount());
        booking.setFirstUserDiscountApplied(estimate.firstUserDiscountEligible());
        booking.setTotalAmount(estimate.totalAmount());
        booking.setWorkerPayout(estimate.workerPayout());
        booking.setStatus(BookingStatus.PENDING);
        booking.setEncrypted(true);
        booking.setEncryptionKeyVersion(encAddress.keyVersion());
        booking.setEncryptionFingerprint(encAddress.fingerprint());

        booking = bookingRepository.save(booking);
        paymentService.createForBooking(booking, req.getPaymentMethod());

        // Seed an initial encrypted handshake log inside the booking channel
        String handshake = "Booking created under AES-256-GCM E2EE channel " + booking.getEncryptionFingerprint()
                + ". Job address and messages are visible only to you and the assigned worker.";
        EncryptedPayload encMsg = cryptoService.encrypt(
                bookingCode, customer.getId(), workerUserId, "message", handshake);
        messageRepository.save(new BookingMessage(booking, customer, encMsg.envelope(), encMsg.ivBase64(), encMsg.keyVersion()));

        notificationService.notify(
                worker.getUser(),
                "New encrypted booking request " + bookingCode + " from " + customer.getFullName()
                        + " for " + req.getServiceDate() + " at " + req.getServiceTime() + ".",
                "/bookings/" + booking.getId()
        );

        String customerMsg = estimate.firstUserDiscountEligible()
                ? "Booking " + bookingCode + " submitted with 30% first-user discount (saved ₹"
                    + estimate.discountAmount() + ")! Details are E2EE secured."
                : "Booking " + bookingCode + " submitted and E2EE secured. Waiting for worker confirmation.";
        notificationService.notify(customer, customerMsg, "/bookings/" + booking.getId());

        return booking;
    }

    @Transactional(readOnly = true)
    public BookingViewDto getAuthorizedBookingView(Long bookingId, Long requesterId, Role requesterRole) {
        Booking booking = findEntity(bookingId);
        ensureAuthorized(booking, requesterId, requesterRole);
        return toViewDto(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingViewDto> getCustomerBookings(Long customerId) {
        return bookingRepository.findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream().map(this::toViewDto).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingViewDto> getWorkerBookings(Long workerId) {
        return bookingRepository.findByWorkerIdOrderByCreatedAtDesc(workerId)
                .stream().map(this::toViewDto).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingMessageDto> getMessages(Long bookingId, Long requesterId, Role requesterRole) {
        Booking booking = findEntity(bookingId);
        ensureAuthorized(booking, requesterId, requesterRole);

        Long custId = booking.getCustomer().getId();
        Long workerUserId = booking.getWorker().getUser().getId();

        return messageRepository.findByBookingIdOrderBySentAtAsc(bookingId).stream().map(msg -> {
            String plaintext = cryptoService.decrypt(
                    booking.getBookingCode(), custId, workerUserId, "message", msg.getEncryptedContent());
            String preview = msg.getEncryptedContent().length() > 36
                    ? msg.getEncryptedContent().substring(0, 36) + "…"
                    : msg.getEncryptedContent();
            return new BookingMessageDto(
                    msg.getId(),
                    msg.getSender().getId(),
                    msg.getSender().getFullName(),
                    msg.getSender().getRole().name(),
                    plaintext,
                    preview,
                    msg.getSentAt()
            );
        }).toList();
    }

    @Transactional
    public void sendEncryptedMessage(Long bookingId, Long senderId, Role senderRole, String plaintext) {
        if (plaintext == null || plaintext.trim().isEmpty()) {
            throw new BusinessRuleException("Message cannot be empty.");
        }
        if (plaintext.length() > 1000) {
            throw new BusinessRuleException("Message must be under 1000 characters.");
        }
        Booking booking = findEntity(bookingId);
        ensureAuthorized(booking, senderId, senderRole);
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new ResourceNotFoundException("Sender not found."));

        EncryptedPayload encrypted = cryptoService.encrypt(
                booking.getBookingCode(),
                booking.getCustomer().getId(),
                booking.getWorker().getUser().getId(),
                "message",
                plaintext.trim()
        );
        messageRepository.save(new BookingMessage(
                booking, sender, encrypted.envelope(), encrypted.ivBase64(), encrypted.keyVersion()));

        // Notify the other participant without leaking plaintext in notifications
        User recipient = senderId.equals(booking.getCustomer().getId())
                ? booking.getWorker().getUser()
                : booking.getCustomer();
        notificationService.notify(
                recipient,
                "New encrypted message on booking " + booking.getBookingCode() + ".",
                "/bookings/" + booking.getId()
        );
    }

    @Transactional
    public void acceptBooking(Long bookingId, Long workerUserId) {
        Booking booking = findEntity(bookingId);
        if (!booking.getWorker().getUser().getId().equals(workerUserId)) {
            throw new AccessDeniedException("Only the assigned worker can accept this booking.");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("Only pending bookings can be accepted.");
        }
        booking.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);
        notificationService.notify(
                booking.getCustomer(),
                booking.getWorker().getUser().getFullName() + " accepted & confirmed booking "
                        + booking.getBookingCode() + "!",
                "/bookings/" + booking.getId()
        );
    }

    @Transactional
    public void rejectBooking(Long bookingId, Long workerUserId, String reason) {
        Booking booking = findEntity(bookingId);
        if (!booking.getWorker().getUser().getId().equals(workerUserId)) {
            throw new AccessDeniedException("Only the assigned worker can reject this booking.");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("Only pending bookings can be rejected.");
        }
        booking.setStatus(BookingStatus.REJECTED);
        booking.setCancellationReason(reason != null && !reason.isBlank() ? reason.trim() : "Worker unavailable at selected slot.");
        bookingRepository.save(booking);
        paymentService.markRefundedIfPaid(booking.getId());
        notificationService.notify(
                booking.getCustomer(),
                "Booking " + booking.getBookingCode() + " was declined by the worker. You can choose another verified worker — your 30% first-user offer remains intact if unused.",
                "/customer/search"
        );
    }

    @Transactional
    public void startWork(Long bookingId, Long workerUserId) {
        Booking booking = findEntity(bookingId);
        if (!booking.getWorker().getUser().getId().equals(workerUserId)) {
            throw new AccessDeniedException("Only the assigned worker can start this job.");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.ACCEPTED) {
            throw new BusinessRuleException("Booking must be confirmed before starting work.");
        }
        booking.setStatus(BookingStatus.IN_PROGRESS);
        bookingRepository.save(booking);
        notificationService.notify(
                booking.getCustomer(),
                "Work has started for booking " + booking.getBookingCode() + ".",
                "/bookings/" + booking.getId()
        );
    }

    @Transactional
    public void confirmCompletion(Long bookingId, Long requesterId, Role requesterRole) {
        Booking booking = findEntity(bookingId);
        boolean isCustomer = booking.getCustomer().getId().equals(requesterId);
        boolean isAdmin = requesterRole == Role.ADMIN;
        if (!isCustomer && !isAdmin) {
            throw new AccessDeniedException("Only the customer (or admin) can confirm job completion.");
        }
        if (booking.getStatus() != BookingStatus.IN_PROGRESS && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException("Booking cannot be marked completed from status " + booking.getStatus() + ".");
        }

        booking.setStatus(BookingStatus.COMPLETED);
        bookingRepository.save(booking);
        paymentService.markPaid(booking.getId());

        // Increment completed count and evaluate 5-job milestone incentive!
        WorkerProfile worker = booking.getWorker();
        int newCompletedCount = worker.getCompletedJobsCount() + 1;
        worker.setCompletedJobsCount(newCompletedCount);
        checkAndAwardMilestoneIncentive(worker, booking.getBookingCode(), newCompletedCount);
        workerRepository.save(worker);

        notificationService.notify(
                worker.getUser(),
                "Booking " + booking.getBookingCode() + " completed! ₹" + booking.getWorkerPayout()
                        + " credited to your earnings.",
                "/worker/earnings"
        );
        notificationService.notify(
                booking.getCustomer(),
                "Thanks for confirming " + booking.getBookingCode() + "! Please leave a star rating and review.",
                "/bookings/" + booking.getId()
        );
    }

    @Transactional
    public void cancelBooking(Long bookingId, Long requesterId, Role requesterRole, String reason) {
        Booking booking = findEntity(bookingId);
        boolean isCustomer = booking.getCustomer().getId().equals(requesterId);
        boolean isAdmin = requesterRole == Role.ADMIN;
        if (!isCustomer && !isAdmin) {
            throw new AccessDeniedException("You cannot cancel someone else's booking.");
        }
        if (booking.getStatus() == BookingStatus.COMPLETED || booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessRuleException("This booking can no longer be cancelled.");
        }
        if (booking.getStatus() == BookingStatus.IN_PROGRESS && !isAdmin) {
            throw new BusinessRuleException("Work is already in progress. Please raise a complaint if you need help.");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancellationReason(reason != null && !reason.isBlank() ? reason.trim() : "Cancelled by customer.");
        bookingRepository.save(booking);
        paymentService.markRefundedIfPaid(booking.getId());
        notificationService.notify(
                booking.getWorker().getUser(),
                "Booking " + booking.getBookingCode() + " was cancelled.",
                "/worker/requests"
        );
    }

    @Transactional(readOnly = true)
    public Booking findEntity(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
    }

    /**
     * Awards an automatic incentive bonus every N (default 5) completed jobs.
     */
    private void checkAndAwardMilestoneIncentive(WorkerProfile worker, String bookingCode, int completedCount) {
        if (incentiveEveryNJobs <= 0 || completedCount <= 0 || completedCount % incentiveEveryNJobs != 0) {
            return;
        }
        int milestoneNumber = completedCount / incentiveEveryNJobs;
        if (incentiveRepository.existsByWorkerIdAndMilestoneNumber(worker.getId(), milestoneNumber)) {
            return;
        }
        WorkerIncentive incentive = new WorkerIncentive(
                worker, milestoneNumber, completedCount, incentiveBonusAmount, bookingCode);
        incentiveRepository.save(incentive);
        worker.setTotalIncentivesEarned(worker.getTotalIncentivesEarned().add(incentiveBonusAmount));

        notificationService.notify(
                worker.getUser(),
                "🎉 Milestone Incentive Unlocked! You completed " + completedCount
                        + " jobs — ₹" + incentiveBonusAmount + " bonus has been credited to your earnings!",
                "/worker/earnings"
        );
    }

    private void ensureNoOverlap(Long workerId, LocalDate date, LocalTime start, int durationHours) {
        LocalTime end = start.plusHours(durationHours);
        List<Booking> existing = bookingRepository.findByWorkerIdAndServiceDateAndStatusIn(
                workerId, date, ACTIVE_SLOT_STATUSES);
        for (Booking b : existing) {
            LocalTime bStart = b.getServiceTime();
            LocalTime bEnd = bStart.plusHours(Math.max(1, b.getEstimatedHours()));
            boolean overlaps = start.isBefore(bEnd) && end.isAfter(bStart);
            if (overlaps) {
                throw new BusinessRuleException("This worker is already booked between "
                        + bStart + " and " + bEnd + " on " + date + ". Please pick another slot.");
            }
        }
    }

    private void ensureAuthorized(Booking booking, Long requesterId, Role requesterRole) {
        if (requesterRole == Role.ADMIN) {
            return;
        }
        boolean isCustomer = booking.getCustomer().getId().equals(requesterId);
        boolean isWorker = booking.getWorker().getUser().getId().equals(requesterId);
        if (!isCustomer && !isWorker) {
            throw new AccessDeniedException("You are not authorized to view this encrypted booking.");
        }
    }

    private BookingViewDto toViewDto(Booking b) {
        Long custId = b.getCustomer().getId();
        Long workerUserId = b.getWorker().getUser().getId();
        String decAddress = cryptoService.decrypt(b.getBookingCode(), custId, workerUserId, "service_address", b.getServiceAddress());
        String decDesc = cryptoService.decrypt(b.getBookingCode(), custId, workerUserId, "work_description", b.getWorkDescription());
        String envelopePreview = b.getServiceAddress().length() > 42
                ? b.getServiceAddress().substring(0, 42) + "…"
                : b.getServiceAddress();

        Payment payment = paymentRepository.findByBookingId(b.getId()).orElse(null);
        boolean hasReview = reviewRepository.existsByBookingId(b.getId());

        return new BookingViewDto(
                b.getId(),
                b.getBookingCode(),
                custId,
                b.getCustomer().getFullName(),
                b.getCustomer().getPhone(),
                b.getWorker().getId(),
                b.getWorker().getUser().getFullName(),
                b.getWorker().getUser().getPhone(),
                b.getWorker().getCategory().getCategoryName(),
                b.getWorker().getLocation(),
                b.getWorker().getProfileImage(),
                b.getServiceDate(),
                b.getServiceTime(),
                b.getEstimatedHours(),
                decAddress,
                decDesc,
                envelopePreview,
                b.getHourlyRate(),
                b.getSubtotalAmount(),
                b.getDiscountAmount(),
                b.isFirstUserDiscountApplied(),
                b.getTotalAmount(),
                b.getWorkerPayout(),
                b.getStatus(),
                b.isEncrypted(),
                b.getEncryptionKeyVersion(),
                b.getEncryptionFingerprint(),
                b.getCancellationReason(),
                payment != null ? payment.getPaymentMethod() : PaymentMethod.CASH_ON_COMPLETION,
                payment != null ? payment.getPaymentStatus() : PaymentStatus.PENDING,
                payment != null ? payment.getTransactionReference() : "—",
                hasReview,
                b.getCreatedAt()
        );
    }

    private String generateBookingCode() {
        return "KC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
