package com.kaamconnect.service;

import com.kaamconnect.crypto.BookingCryptoService;
import com.kaamconnect.dto.BookingRequest;
import com.kaamconnect.entity.*;
import com.kaamconnect.exception.BusinessRuleException;
import com.kaamconnect.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private BookingMessageRepository messageRepository;
    @Mock private WorkerRepository workerRepository;
    @Mock private WorkerIncentiveRepository incentiveRepository;
    @Mock private UserRepository userRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private PricingService pricingService;
    @Mock private PaymentService paymentService;
    @Mock private NotificationService notificationService;

    private BookingService bookingService;
    private User customer;
    private User workerUser;
    private WorkerProfile worker;

    @BeforeEach
    void setUp() {
        BookingCryptoService crypto = new BookingCryptoService(
                Base64.getEncoder().encodeToString(new byte[32]));
        bookingService = new BookingService(
                bookingRepository, messageRepository, workerRepository, incentiveRepository,
                userRepository, paymentRepository, reviewRepository, pricingService,
                paymentService, notificationService, crypto, 5, new BigDecimal("500.00")
        );

        customer = new User("Priya", "priya@demo.in", "9845011223", "hash", Role.CUSTOMER, "Bengaluru");
        customer.setId(1L);

        workerUser = new User("Ramesh", "ramesh@demo.in", "9845123456", "hash", Role.WORKER, "Bengaluru");
        workerUser.setId(2L);

        worker = new WorkerProfile();
        worker.setId(10L);
        worker.setUser(workerUser);
        worker.setPrice(new BigDecimal("250"));
        worker.setCompletedJobsCount(4);
        worker.setTotalIncentivesEarned(BigDecimal.ZERO);
        worker.setCategory(new ServiceCategory("Plumber", "Pipe", "bi-droplet",
                new BigDecimal("200"), new BigDecimal("400"), "Per visit", 1));
    }

    @Test
    void completingFifthJobUnlocksAutomatic500RupeeIncentive() {
        Booking booking = new Booking();
        booking.setId(99L);
        booking.setBookingCode("KC-FIFTH01");
        booking.setCustomer(customer);
        booking.setWorker(worker);
        booking.setStatus(BookingStatus.IN_PROGRESS);
        booking.setWorkerPayout(new BigDecimal("500.00"));

        when(bookingRepository.findById(99L)).thenReturn(Optional.of(booking));
        when(incentiveRepository.existsByWorkerIdAndMilestoneNumber(10L, 1)).thenReturn(false);

        bookingService.confirmCompletion(99L, 1L, Role.CUSTOMER);

        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
        assertEquals(5, worker.getCompletedJobsCount());
        assertEquals(new BigDecimal("500.00"), worker.getTotalIncentivesEarned());

        ArgumentCaptor<WorkerIncentive> incCaptor = ArgumentCaptor.forClass(WorkerIncentive.class);
        verify(incentiveRepository).save(incCaptor.capture());
        assertEquals(1, incCaptor.getValue().getMilestoneNumber());
        assertEquals(new BigDecimal("500.00"), incCaptor.getValue().getBonusAmount());
        verify(paymentService).markPaid(99L);
    }

    @Test
    void overlappingBookingIsRejected() {
        Booking existing = new Booking();
        existing.setServiceTime(LocalTime.of(10, 0));
        existing.setEstimatedHours(2);

        BookingRequest req = new BookingRequest();
        req.setWorkerId(10L);
        req.setServiceDate(LocalDate.now().plusDays(1));
        req.setServiceTime(LocalTime.of(11, 0));
        req.setEstimatedHours(2);
        req.setServiceAddress("Flat 101, MG Road, Bengaluru");
        req.setWorkDescription("Fix bathroom tap leak quickly");

        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(workerRepository.findById(10L)).thenReturn(Optional.of(worker));
        when(pricingService.calculateEstimate(1L, worker, 2)).thenReturn(
                new com.kaamconnect.dto.PriceEstimateDto(
                        new BigDecimal("250"), 2, 1, new BigDecimal("500"),
                        true, 30, new BigDecimal("150"), new BigDecimal("350"),
                        new BigDecimal("500"), "Per visit"));
        when(bookingRepository.findByWorkerIdAndServiceDateAndStatusIn(eq(10L), any(), anyList()))
                .thenReturn(List.of(existing));

        assertThrows(BusinessRuleException.class, () -> bookingService.createBooking(1L, req));
        verify(bookingRepository, never()).save(any());
    }
}
